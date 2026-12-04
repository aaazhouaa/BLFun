package app.islet.client.feature.library.application
import app.islet.client.core.common.*
import app.islet.client.core.domain.LibraryRepository
import app.islet.client.core.model.library.*
import app.islet.client.core.model.video.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal data class FavoriteUiState(
    val folders: List<FavoriteFolder> = emptyList(), val index: Int = 0,
    val videos: List<VideoItem> = emptyList(), val page: Int = 1,
    val hasMore: Boolean = false, val loadingMore: Boolean = false, val ready: Boolean = false,
    val revision: Int = 0,
    /** 是否已点进某个收藏夹的二级视频页；false 时 mode 0 显示文件夹列表。 */
    val openFolder: Boolean = false,
    /** 接口参数：排序与内容类型筛选；切夹时回到默认（最近收藏 / 全部）。 */
    val sort: FavoriteSort = FavoriteSort.Recent,
    val contentType: FavoriteContentType = FavoriteContentType.All,
    /** 接口关键词：收藏夹内搜索走服务端 keyword，避免只过滤已加载的前几页。 */
    val keyword: String = "",
    /** 仅翻转已加载列表的展示顺序，不改分页游标。 */
    val descending: Boolean = false,
)

/** 二级页实际展示的视频：倒序只影响显示，不动接口翻页。 */
internal val FavoriteUiState.displayVideos: List<VideoItem>
    get() = if (descending) videos.asReversed() else videos
internal data class HistoryUiState(
    val entries: List<HistoryItem> = emptyList(), val max: Long = 0, val viewAt: Long = 0,
    val business: String = "", val hasMore: Boolean = false, val loadingMore: Boolean = false,
    val revision: Int = 0,
)

/**
 * 同一稿件的多条历史合并为一条：官方接口按分 P 各给一条，列表里应该只看到「那个视频」。
 *
 * 保留最新一条的标题/封面/时间与 cid/进度（续播要落到那一 P），总 P 数取各条最大。
 * 分页追加也要走这里，否则同一稿件跨页出现时后到的那一 P 会被直接丢掉。
 */
internal fun mergeHistoryEntries(incoming: List<HistoryItem>, existing: List<HistoryItem>): List<HistoryItem> {
    if (incoming.isEmpty()) return existing
    val merged = LinkedHashMap<String, HistoryItem>(existing.size + incoming.size)
    existing.forEach { merged[it.bvid] = it }
    incoming.forEach { item ->
        val previous = merged[item.bvid]
        merged[item.bvid] = if (previous == null) item else newerHistory(previous, item)
    }
    return merged.values.toList()
}

private fun newerHistory(a: HistoryItem, b: HistoryItem): HistoryItem {
    val newer = if (b.viewedAt >= a.viewedAt) b else a
    val older = if (b.viewedAt >= a.viewedAt) a else b
    // 后到的分页条目可能比已有记录旧：标题/封面仍用新的，但 cid 与进度不能倒退回旧那一 P。
    // progress 为 -1 是官方「已看完」，不能当缺失值用旧进度盖掉。
    return newer.copy(
        partCount = maxOf(a.partCount, b.partCount),
        progress = if (newer.progress != 0) newer.progress else older.progress,
        cid = if (newer.cid > 0L) newer.cid else older.cid,
        part = if (newer.part > 0) newer.part else older.part,
    )
}
internal data class LibraryUiState(
    val favorites: FavoriteUiState = FavoriteUiState(), val history: HistoryUiState = HistoryUiState(),
    val watchLater: List<HistoryItem> = emptyList(), val loading: Map<Int, Boolean> = emptyMap(),
    val errors: Map<Int, String?> = emptyMap(), val busy: Boolean = false,
    /** 手动删除的 key 与序号：只有这些项消失时才播放粒子，换页/刷新不炸。 */
    val removedKeys: Set<String> = emptySet(), val removalSeq: Int = 0,
)

/** 收藏夹切换使用版本号隔离，分页保留接口的原始游标与去重行为。 */
internal class LibraryStateHolder(
    private val repository: LibraryRepository, private val currentOwner: () -> Boolean = { true },
) {
    private val mutable = MutableStateFlow(LibraryUiState())
    val state = mutable.asStateFlow()
    private var closed = false
    val isActive get() = !closed && currentOwner()
    fun close() {
        if (closed) return
        closed = true
        mutable.update { it.copy(
            busy = false,
            loading = it.loading.mapValues { false },
            favorites = it.favorites.copy(
                loadingMore = false,
            ),
            history = it.history.copy(
                loadingMore = false,
            ),
        ) }
    }
    private suspend fun <T> request(action: suspend () -> Outcome<T>): Outcome<T> {
        if (!isActive) throw CancellationException("媒体库页面已关闭")
        val result = action()
        currentCoroutineContext().ensureActive()
        if (!isActive) throw CancellationException("媒体库页面已关闭")
        return result
    }
    private fun loading(tab: Int, value: Boolean) = mutable.update { if (!isActive) it else it.copy(loading = it.loading + (tab to value)) }
    private fun error(tab: Int, value: String?) = mutable.update { if (!isActive) it else it.copy(errors = it.errors + (tab to value)) }

    suspend fun loadFavorites() {
        if (!isActive || mutable.value.loading[0] == true || mutable.value.busy) return
        loading(0, true); error(0, null)
        try {
            when (val result = request { repository.folders() }) {
                is Outcome.Success -> {
                    mutable.update { it.copy(
                        favorites = it.favorites.copy(
                            folders = result.value,
                            index = 0,
                            openFolder = false,
                            // 回到文件夹列表就是重新开始：查询条件不能跨账号/跨刷新残留。
                            sort = FavoriteSort.Recent,
                            contentType = FavoriteContentType.All,
                            keyword = "",
                            descending = false,
                        ),
                    ) }
                    if (result.value.isEmpty()) error(0, "还没有收藏夹") else loadFolder(0)
                }
                is Outcome.Failure -> error(0, result.error.messageOr("收藏夹加载失败"))
            }
        } finally { loading(0, false) }
        // 封面补齐放在 loading 落下之后：文件夹列表先出，补齐期间不把整页压在加载态。
        hydrateFolderCovers()
    }

    /**
     * 用每个收藏夹「最近收藏的一条视频」封面替换接口自带的封面。
     * 先把文件夹列表显示出来再并发补齐，避免 N 个文件夹串行请求阻塞首屏；
     * 单个失败保留原封面，不把整页拖进错误态。
     */
    private suspend fun hydrateFolderCovers() = coroutineScope {
        val snapshot = mutable.value.favorites
        if (!isActive || snapshot.folders.isEmpty()) return@coroutineScope
        val revision = snapshot.revision
        val limiter = Semaphore(4)
        snapshot.folders.map { folder ->
            launch {
                limiter.withPermit {
                    val cover = if (folder.count <= 0) "" else when (val result = request { repository.latestFolderCover(folder.id) }) {
                        is Outcome.Success -> result.value.ifBlank { folder.cover }
                        is Outcome.Failure -> folder.cover
                    }
                    updateFavorite(revision) { state ->
                        state.copy(folders = state.folders.map { if (it.id == folder.id) it.copy(cover = cover) else it })
                    }
                }
            }
        }
    }

    /** 移动/复制/删除只影响收藏夹数量：只换收藏夹列表，不动当前列表与滚动位置。 */
    suspend fun refreshFolderCounts() {
        if (!isActive) return
        when (val result = request { repository.folders() }) {
            is Outcome.Success -> mutable.update { state ->
                val current = state.favorites
                val currentId = current.folders.getOrNull(current.index)?.id
                val index = result.value.indexOfFirst { it.id == currentId }
                    .takeIf { it >= 0 }
                    ?: current.index.coerceIn(0, (result.value.size - 1).coerceAtLeast(0))
                // 接口的封面是收藏夹自带图，这里保留已补齐的「最新视频封面」，
                // 否则每次移动/删除后文件夹列表会闪回旧封面。
                val covers = current.folders.associate { it.id to it.cover }
                val folders = result.value.map { folder ->
                    covers[folder.id]?.takeIf { it.isNotBlank() }?.let { folder.copy(cover = it) } ?: folder
                }
                state.copy(favorites = current.copy(folders = folders, index = index))
            }
            is Outcome.Failure -> Unit
        }
    }

    suspend fun loadFolder(index: Int) {        if (!isActive || mutable.value.busy) return
        val initial = mutable.value.favorites
        val folder = initial.folders.getOrNull(index) ?: return
        val revision = initial.revision + 1
        mutable.update { it.copy(
            favorites = it.favorites.copy(
                index = index,
                revision = revision,
                loadingMore = false,
            ),
        ) }
        loading(0, true); error(0, null)
        try {
            when (val result = request {
                repository.videos(folder.id, 1, initial.sort, initial.contentType, initial.keyword)
            }) {
                is Outcome.Success -> updateFavorite(revision) { it.copy(videos = result.value.first,
                    page = 1, hasMore = result.value.second, ready = true) }
                is Outcome.Failure -> if (mutable.value.favorites.revision == revision) {
                    error(0, result.error.messageOr("收藏夹加载失败"))
                    updateFavorite(revision) { it.copy(videos = emptyList(), page = 1, hasMore = false, ready = true) }
                }
            }
        } finally { if (mutable.value.favorites.revision == revision) loading(0, false) }
    }

    /** 点开某个收藏夹：进入二级视频页并加载首屏。每次进入都从默认查询开始，避免沿用上个夹的筛选。 */
    suspend fun openFolder(index: Int) {
        if (!isActive) return
        val folder = mutable.value.favorites.folders.getOrNull(index) ?: return
        mutable.update { it.copy(favorites = it.favorites.copy(
            openFolder = true, index = index,
            // 先清空上一个夹的视频：接口返回前网格不能还把旧数据当新夹内容画出来。
            videos = emptyList(), page = 1, hasMore = false, ready = false,
            sort = FavoriteSort.Recent, contentType = FavoriteContentType.All,
            keyword = "", descending = false,
        )) }
        loadFolder(index)
    }

    /** 从二级页返回文件夹列表：只切页，视频数据要等下次进夹重新拉取。 */
    fun closeFolder() {
        if (!isActive) return
        mutable.update { it.copy(favorites = it.favorites.copy(openFolder = false)) }
    }

    /** 切换排序：接口参数变化，必须重拉第一页；本地已加载的旧排序数据不能继续翻页。 */
    suspend fun setFolderSort(sort: FavoriteSort) {
        if (!isActive) return
        val current = mutable.value.favorites
        if (current.sort == sort) return
        mutable.update { it.copy(favorites = it.favorites.copy(sort = sort)) }
        loadFolder(current.index)
    }

    /** 切换内容类型筛选：同样是接口参数，重拉第一页。 */
    suspend fun setFolderContentType(type: FavoriteContentType) {
        if (!isActive) return
        val current = mutable.value.favorites
        if (current.contentType == type) return
        mutable.update { it.copy(favorites = it.favorites.copy(contentType = type)) }
        loadFolder(current.index)
    }

    /** 收藏夹内搜索：关键词交给接口，只过滤本地已加载的几页会漏结果。 */
    suspend fun searchFolder(keyword: String) {
        if (!isActive) return
        val current = mutable.value.favorites
        val word = keyword.trim()
        if (!current.openFolder || current.keyword == word) return
        mutable.update { it.copy(favorites = it.favorites.copy(keyword = word)) }
        loadFolder(current.index)
    }

    /** 退出收藏夹内搜索：清掉关键词并按当前排序重拉，列表恢复完整。 */
    suspend fun clearFolderKeyword() {
        if (!isActive) return
        val current = mutable.value.favorites
        if (current.keyword.isBlank()) return
        mutable.update { it.copy(favorites = it.favorites.copy(keyword = "")) }
        loadFolder(current.index)
    }

    /** 正序/倒序只翻已加载列表的显示顺序，不动接口游标，翻页仍按接口原始顺序追加。 */
    fun toggleFolderDescending() {
        if (!isActive) return
        mutable.update { it.copy(favorites = it.favorites.copy(descending = !it.favorites.descending)) }
    }

    /**
     * 删除收藏夹：成功后从列表移除并选中相邻文件夹；当前正看着它时退回文件夹列表。
     * 返回 null 表示成功，其它为提示文案。
     */
    suspend fun deleteFolder(folderId: Long): String? {
        if (!isActive || mutable.value.busy) return null
        val snapshot = mutable.value.favorites
        val index = snapshot.folders.indexOfFirst { it.id == folderId }
        if (index < 0) return null
        mutable.update { it.copy(busy = true) }
        try {
            when (val result = request { repository.deleteFolder(folderId) }) {
                is Outcome.Success -> {
                    if (!result.value) return "删除收藏夹失败"
                    mutable.update { state ->
                        val current = state.favorites
                        val remaining = current.folders.filterNot { it.id == folderId }
                        val nextIndex = index.coerceIn(0, (remaining.size - 1).coerceAtLeast(0))
                        state.copy(favorites = current.copy(
                            folders = remaining,
                            index = nextIndex,
                            videos = if (current.openFolder) emptyList() else current.videos,
                            openFolder = false,
                        ))
                    }
                    return null.also {
                        // 删完最后一个夹后列表为空：给与首次加载一致的提示，不要落到「这个收藏夹还没有视频」。
                        if (mutable.value.favorites.folders.isEmpty()) error(0, "还没有收藏夹")
                    }
                }
                is Outcome.Failure -> return result.error.messageOr("删除收藏夹失败")
            }
        } finally { mutable.update { it.copy(busy = false) } }
    }

    suspend fun loadMoreFolders() {
        val initial = mutable.value.favorites
        if (!isActive || !initial.hasMore || initial.loadingMore || mutable.value.loading[0] == true || mutable.value.busy) return
        val folder = initial.folders.getOrNull(initial.index) ?: return
        updateFavorite(initial.revision) { it.copy(loadingMore = true) }
        try {
            when (val result = request {
                repository.videos(folder.id, initial.page + 1, initial.sort, initial.contentType, initial.keyword)
            }) {
                is Outcome.Success -> updateFavorite(initial.revision) { it.copy(
                    videos = (it.videos + result.value.first).distinctBy { video -> video.bvid },
                    page = initial.page + 1, hasMore = result.value.second,
                ) }
                is Outcome.Failure -> if (mutable.value.favorites.revision == initial.revision)
                    error(0, result.error.messageOr("收藏夹加载失败"))
            }
        } finally { updateFavorite(initial.revision) { it.copy(loadingMore = false) } }
    }

    suspend fun loadHistory() {
        if (!isActive || mutable.value.loading[1] == true || mutable.value.busy) return
        val revision = mutable.value.history.revision + 1
        mutable.update { it.copy(history = it.history.copy(revision = revision, loadingMore = false)) }
        loading(1, true); error(1, null)
        try {
            when (val result = request { repository.history(0, 0, "") }) {
                is Outcome.Success -> {
                    val page = result.value
                    val entries = mergeHistoryEntries(enrich(page.items), emptyList())
                    updateHistory(revision) { it.copy(entries = entries, max = page.max, viewAt = page.viewAt,
                        business = page.business, hasMore = entries.isNotEmpty()) }
                }
                is Outcome.Failure -> error(1, result.error.messageOr("历史记录加载失败"))
            }
        } finally { if (mutable.value.history.revision == revision) loading(1, false) }
    }

    suspend fun loadMoreHistory() {
        val initial = mutable.value.history
        if (!isActive || !initial.hasMore || initial.loadingMore || mutable.value.loading[1] == true || mutable.value.busy) return
        updateHistory(initial.revision) { it.copy(loadingMore = true) }
        try {
            when (val result = request { repository.history(initial.max, initial.viewAt, initial.business) }) {
                is Outcome.Success -> {
                    val page = result.value
                    val enriched = enrich(page.items)
                    // 游标始终用接口原始返回值：聚合只影响展示列表，不影响分页位置。
                    updateHistory(initial.revision) {
                        // 同一稿件的多个分 P 常常连续出现，整页聚合后没有新卡片是正常的，
                        // 不能因此停止翻页；只有游标真的没前进时才停，否则会无限拉同一页。
                        val cursorMoved = page.max != initial.max || page.viewAt != initial.viewAt ||
                            page.business != initial.business
                        val merged = mergeHistoryEntries(enriched, it.entries)
                        it.copy(entries = merged, max = page.max, viewAt = page.viewAt,
                            business = page.business, hasMore = page.hasMore && cursorMoved)
                    }
                }
                is Outcome.Failure -> if (mutable.value.history.revision == initial.revision)
                    error(1, result.error.messageOr("历史记录加载失败"))
            }
        } finally { updateHistory(initial.revision) { it.copy(loadingMore = false) } }
    }

    suspend fun loadWatchLater() {
        if (!isActive || mutable.value.loading[2] == true || mutable.value.busy) return
        loading(2, true); error(2, null)
        try {
            when (val result = request { repository.watchLater() }) {
                is Outcome.Success -> mutable.update { it.copy(watchLater = result.value) }
                is Outcome.Failure -> error(2, result.error.messageOr("稍后再看加载失败"))
            }
        } finally { loading(2, false) }
    }

    private suspend fun enrich(items: List<HistoryItem>): List<HistoryItem> = if (items.isEmpty()) items else
        when (val result = request { repository.enrich(items) }) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> items
        }

    private fun updateFavorite(revision: Int, transform: (FavoriteUiState) -> FavoriteUiState) = mutable.update {
        if (isActive && it.favorites.revision == revision) it.copy(
            favorites = transform(it.favorites),
        ) else it
    }
    private fun updateHistory(revision: Int, transform: (HistoryUiState) -> HistoryUiState) = mutable.update {
        if (isActive && it.history.revision == revision) it.copy(history = transform(it.history)) else it
    }

    suspend fun deleteSelected(mode: Int, ids: Set<String>): String? {
        if (!isActive || ids.isEmpty() || mutable.value.busy || mutable.value.loading[mode] == true) return null
        mutable.update { it.copy(busy = true) }
        try {
            val snapshot = mutable.value
            val successful = mutableSetOf<String>()
            val targets = when (mode) {
                0 -> snapshot.favorites.videos.filter { it.bvid in ids }.map { it.bvid to it.aid }
                1 -> snapshot.history.entries.filter { it.bvid in ids }.map { it.bvid to it.aid }
                else -> snapshot.watchLater.filter { it.bvid in ids }.map { it.bvid to it.aid }
            }
            val folder = snapshot.favorites.folders.getOrNull(snapshot.favorites.index)
            for ((bvid, aid) in targets) {
                val result = when {
                    aid <= 0 -> null
                    mode == 0 && folder != null -> request { repository.removeFavorite(aid, folder.id) }
                    mode == 1 -> request { repository.deleteHistory(aid) }
                    mode == 2 -> request { repository.deleteWatchLater(aid) }
                    else -> null
                }
                if (result is Outcome.Success && result.value) {
                    successful += bvid
                    remove(mode, setOf(bvid), manualDelete = true)
                }
            }
            return if (successful.size == ids.size) "已删除 ${ids.size} 项" else "部分删除失败，请重试"
        } finally { mutable.update { it.copy(busy = false) } }
    }

    /**
     * 新建收藏夹：成功后把新夹插到列表尾部并选中它（列表来自 list-all 接口，
     * 服务端顺序不保证立刻包含新夹，先本地补齐再由 refreshFolderCounts 校准）。
     * 返回 null 表示成功，其它为提示文案。
     */
    suspend fun createFolder(title: String, privacy: Int): String? {
        val trimmed = title.trim()
        if (!isActive || trimmed.isEmpty() || mutable.value.busy) return "名称不能为空"
        mutable.update { it.copy(busy = true) }
        try {
            when (val result = request { repository.createFolder(trimmed, privacy) }) {
                is Outcome.Success -> {
                    val newId = result.value
                    mutable.update { state ->
                        val current = state.favorites
                        if (current.folders.any { it.id == newId }) state else state.copy(
                            favorites = current.copy(
                                folders = current.folders + FavoriteFolder(newId, trimmed, 0, ""),
                                index = current.folders.size,
                            ),
                        )
                    }
                    refreshFolderCounts()
                    return null
                }
                is Outcome.Failure -> return result.error.messageOr("创建收藏夹失败")
            }
        } finally { mutable.update { it.copy(busy = false) } }
    }

    suspend fun transferSelected(moving: Boolean, target: FavoriteFolder, ids: Set<String>): String? {
        if (!isActive || ids.isEmpty() || mutable.value.busy || mutable.value.loading[0] == true) return null
        val snapshot = mutable.value.favorites
        val source = snapshot.folders.getOrNull(snapshot.index) ?: return null
        // 移动到原收藏夹不应把刚添加成功的视频再删除。
        if (moving && target.id == source.id) return "已在「${target.title}」中"
        mutable.update { it.copy(busy = true) }
        var allOk = true
        try {
            for (video in snapshot.videos.filter { it.bvid in ids }) {
                val added = request { repository.addFavorite(video.aid, target.id) }
                if (added !is Outcome.Success || !added.value) { allOk = false; continue }
                if (moving) {
                    val removed = request { repository.removeFavorite(video.aid, source.id) }
                    if (removed is Outcome.Success && removed.value) remove(0, setOf(video.bvid)) else allOk = false                }
            }
            return if (!allOk) "部分操作失败，请重试" else if (moving) "已移动到「${target.title}」" else "已复制到「${target.title}」"
        } finally { mutable.update { it.copy(busy = false) } }
    }

    /**
     * 从当前列表移除若干项。
     *
     * [manualDelete] 只有用户主动点删除时才为 true：粒子爆炸只认这个来源，
     * 换收藏夹、切历史分类、刷新覆盖等「整批换数据」不会被误判成删除。
     */
    private fun remove(mode: Int, ids: Set<String>, manualDelete: Boolean = false) = mutable.update { state ->
        if (!isActive) return@update state
        val next = when (mode) {
            0 -> state.copy(
                favorites = state.favorites.copy(
                    videos = state.favorites.videos.filterNot { video -> video.bvid in ids },
                ),
            )
            1 -> state.copy(history = state.history.copy(entries = state.history.entries.filterNot { entry -> entry.bvid in ids }))
            else -> state.copy(watchLater = state.watchLater.filterNot { entry -> entry.bvid in ids })
        }
        if (manualDelete) {
            next.copy(removedKeys = ids, removalSeq = state.removalSeq + 1)
        } else {
            next
        }
    }
}
