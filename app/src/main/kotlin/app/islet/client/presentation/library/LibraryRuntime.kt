package app.islet.client.ui
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import app.islet.client.core.model.library.FavoriteFolder
import app.islet.client.core.model.video.VideoItem
import app.islet.client.feature.library.application.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

internal class LibraryRuntime(
    val data: LibraryStateHolder, val interaction: LibraryInteractionStateHolder,
    val pager: androidx.compose.foundation.pager.PagerState,
    val chrome: PageChromePresentationState, val presentation: LibraryPresentationStateHolder,
    val scope: kotlinx.coroutines.CoroutineScope, val context: android.content.Context,
    val dependencies: LibraryDependencies, val navigation: LibraryNavigation, val request: LibraryScreenRequest,
) {
    val currentMode get() = request.fixedMode ?: pager.currentPage
    suspend fun loadWatchLater() { data.loadWatchLater(); interaction.resetWatchLaterCount() }
    fun loadMore(mode: Int) {
        when(mode) {
            0 -> scope.launch { data.loadMoreFolders() }
            1 -> scope.launch { data.loadMoreHistory() }
            2 -> interaction.showMoreWatchLater(data.state.value.watchLater.size)
        }
    }
    fun selectMode(target: Int) {
        interaction.pageChanged()
        scope.launch {
            pager.animateScrollToPage(
                target,
                animationSpec = com.aritxonly.teak.common.navigation.TeakPageSwitchSpec(),
            )
        }
    }
    fun selectFolder(index: Int) { interaction.selectFolder(); scope.launch { data.loadFolder(index) } }
    /** 文件夹列表点进二级页：进入后自动加载该夹视频首屏。 */
    fun openFolder(index: Int) { interaction.selectFolder(); scope.launch { data.openFolder(index) } }
    /** 二级页返回文件夹列表。 */
    fun closeFolder() { interaction.pageChanged(); data.closeFolder() }
    /** 返回键在批量态下只退出批量：不回到文件夹列表，也不清搜索关键词。 */
    fun exitBatchMode() { interaction.exitBatch() }
    /** 删除收藏夹：成功后回到文件夹列表，当前选中改为相邻夹。 */
    fun deleteFolder(folder: FavoriteFolder) {
        scope.launch {
            val message = data.deleteFolder(folder.id)
            if (message != null) {
                context.showToast(message)
            } else {
                context.showToast("已删除「${folder.title}」")
                // 列表已本地移除；再向服务端校准一次，数量与顺序以接口为准。
                data.refreshFolderCounts()
            }
        }
    }
    /** 关闭搜索层；收藏夹内搜索还需要把接口关键词清掉，否则退出后列表仍是搜索结果。 */
    fun closeSearch() {
        interaction.closeSearch()
        if (data.state.value.favorites.openFolder) scope.launch { data.clearFolderKeyword() }
    }
    fun batchAction(key: String) {
        // 删除先登记待确认目标：真正调用接口等弹窗确认后再走 [confirmDeleteVideos]。
        if (key == "delete") {
            val ids = interaction.state.value.selected
            if (ids.isEmpty()) return
            presentation.pendingDeleteVideos = LibraryDeleteSelection(currentMode, ids)
            return
        }
        val selected = interaction.batchAction(key, currentMode, data.state.value) ?: return
        scope.launch {
            data.deleteSelected(selected.mode, selected.ids)?.let { context.showToast(it) }
            // 删除会改变当前收藏夹的数量，顶部的收藏夹栏要跟着更新。
            data.refreshFolderCounts()
        }
    }
    /** 删除确认弹窗点「删除」：先退出批量并清空选择，再按登记时的快照删除。 */
    fun confirmDeleteVideos() {
        val pending = presentation.pendingDeleteVideos ?: return
        presentation.pendingDeleteVideos = null
        // 复用交互层的 delete 分支退出批量态；返回值不用，目标已经存在 pending 里。
        interaction.batchAction("delete", pending.mode, data.state.value)
        scope.launch {
            data.deleteSelected(pending.mode, pending.ids)?.let { context.showToast(it) }
            data.refreshFolderCounts()
        }
    }
    fun dismissDeleteVideos() { presentation.pendingDeleteVideos = null }
    /** 长按/省略号：打开和首页同款的锚定下拉菜单。 */
    fun openSheet(video: VideoItem, anchor: androidx.compose.ui.geometry.Rect) {
        presentation.sheetAnchor = anchor
        presentation.sheetVideo = video
    }
    fun dismissSheet() { presentation.sheetVideo = null }
    /** 面板里的选项直接复用批量管理：只选中这一条再走原来的删除/移动/复制流程。 */
    fun sheetAction(kind: String, video: VideoItem) {
        presentation.sheetVideo = null
        interaction.selectOnly(video.bvid)
        batchAction(kind)
    }
    fun transfer(kind: Int, target: FavoriteFolder) {
        val selected = interaction.beginTransfer(kind) ?: return
        scope.launch {
            data.transferSelected(selected.moving, target, selected.ids)?.let { context.showToast(it) }
            // 移动/复制后来源和目标收藏夹的数量都会变，刷新顶部收藏夹栏。
            data.refreshFolderCounts()
        }
    }
}

@Composable
internal fun rememberLibraryRuntime(
    request: LibraryScreenRequest, navigation: LibraryNavigation, dependencies: LibraryDependencies,
): LibraryRuntime {
    val chrome = LocalPageChromeState.current
    val parent = rememberCoroutineScope()
    val data = remember(dependencies, request.owner, request.loggedIn, request.sessionRevision) { dependencies.createData() }
    val scope = remember(data) { kotlinx.coroutines.CoroutineScope(parent.coroutineContext +
        kotlinx.coroutines.SupervisorJob(parent.coroutineContext[kotlinx.coroutines.Job])) }
    val interaction = remember(data) {
        dependencies.createInteraction(scope, "library_${request.fixedMode ?: 0}")
    }
    DisposableEffect(data, interaction) { onDispose { data.close(); interaction.close(); scope.cancel() } }
    val presentation = remember(chrome) { LibraryPresentationStateHolder(chrome) }
    val count = if (request.fixedMode == null) MODES.size else 1
    val pager = rememberPagerState(pageCount = { count })
    return LibraryRuntime(data, interaction, pager, chrome, presentation, scope, LocalContext.current, dependencies, navigation, request)
}
