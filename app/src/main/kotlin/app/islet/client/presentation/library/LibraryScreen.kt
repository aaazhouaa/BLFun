package app.islet.client.ui
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import app.islet.client.core.model.library.FavoriteFolder
import app.islet.client.feature.library.application.*
import kotlinx.coroutines.launch
import android.content.Context
import app.islet.client.ui.showToast

@Composable
internal fun LibraryScreen(
    request: LibraryScreenRequest, navigation: LibraryNavigation, dependencies: LibraryDependencies,
    searchOverlayHost: LibrarySearchOverlayHost? = null,
) {
    val runtime = rememberLibraryRuntime(request, navigation, dependencies)
    LibraryEffects(runtime)
    if (!request.loggedIn) { LibraryGuest(navigation.onNeedLogin); return }
    LibraryContent(runtime, searchOverlayHost)
}

@Composable
private fun LibraryContent(runtime: LibraryRuntime, searchOverlayHost: LibrarySearchOverlayHost? = null) {
    val data by androidx.compose.runtime.key(runtime.data) { runtime.data.state.collectAsState() }
    val interaction by androidx.compose.runtime.key(runtime.interaction) { runtime.interaction.state.collectAsState() }
    val pagerState = runtime.pager
    val progress = remember { derivedStateOf { pagerState.currentPage + pagerState.currentPageOffsetFraction } }
    if (searchOverlayHost != null) {
        // 搜索页挂在 Activity 的 overlay 槽里：这里只交付运行时和展开状态，
        // 数据由搜索页自己 collect，避免闭包残留。
        val folder = data.favorites.folders.getOrNull(data.favorites.index)
        androidx.compose.runtime.SideEffect {
            searchOverlayHost.runtime = runtime
            searchOverlayHost.searching = interaction.searching
            searchOverlayHost.folderOpen = data.favorites.openFolder
            searchOverlayHost.descending = data.favorites.descending
            searchOverlayHost.folderSort = data.favorites.sort
            searchOverlayHost.folderContentType = data.favorites.contentType
            searchOverlayHost.canDeleteFolder = folder?.deletable == true
            searchOverlayHost.currentFolder = folder
        }
        androidx.compose.runtime.DisposableEffect(searchOverlayHost) {
            onDispose {
                searchOverlayHost.searching = false
                searchOverlayHost.runtime = null
                searchOverlayHost.folderOpen = false
                searchOverlayHost.currentFolder = null
                searchOverlayHost.pendingDeleteFolder = null
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalViewConfiguration provides rememberStricterSwipeConfiguration()) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 0, overscrollEffect = null, pageSpacing = 12.dp) { page ->
                LibraryPagerPage(runtime, data, interaction, progress, runtime.request.fixedMode ?: page)
            }
        }

        LibraryTransferSheet(runtime, data, interaction)
        // 删除选中内容前先确认：收藏 tab 的「删除」语义就是取消收藏，和文件夹删除一样不能一点就没。
        runtime.presentation.pendingDeleteVideos?.let { pending ->
            app.islet.client.feature.library.presentation.DeleteVideosDialog(
                count = pending.ids.size,
                cancelFavorite = pending.mode == 0,
                onDismiss = runtime::dismissDeleteVideos,
                onConfirm = runtime::confirmDeleteVideos,
            )
        }
        // 删除收藏夹的二次确认：确认后才走仓储删除，避免误触直接干掉整个文件夹。
        searchOverlayHost?.pendingDeleteFolder?.let { folder ->
            app.islet.client.feature.library.presentation.DeleteFolderDialog(
                folder = folder,
                onDismiss = { searchOverlayHost.pendingDeleteFolder = null },
                onConfirm = {
                    searchOverlayHost.pendingDeleteFolder = null
                    runtime.deleteFolder(folder)
                },
            )
        }
    }
}

@Composable
internal fun LibraryPagerPage(
    runtime: LibraryRuntime, data: LibraryUiState, interaction: LibraryInteractionState, progress: State<Float>, mode: Int,
) {
    val allowTransfer = mode == 0
    val morphMenu = rememberVideoCardMorphMenuHandler { video ->
        buildList {
            add(com.aritxonly.teak.common.navigation.TeakMorphMenuItem("删除", danger = true) {
                runtime.sheetAction("delete", video)
            })
            if (allowTransfer) {
                add(com.aritxonly.teak.common.navigation.TeakMorphMenuItem("移动到收藏夹") {
                    runtime.sheetAction("move", video)
                })
                add(com.aritxonly.teak.common.navigation.TeakMorphMenuItem("复制到收藏夹") {
                    runtime.sheetAction("copy", video)
                })
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalVideoCardMorphMenu provides morphMenu) {
    var showCreateFolder by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var createBusy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    LibraryModePage(
        content = libraryModeContent(runtime.interaction, data, interaction, mode),
        // 进入收藏夹后大标题直接换成文件夹名 + 内容数，不再重复一行信息条。
        layout = LibraryModeLayout(mode, libraryFolderTitle(data, mode), runtime.request.fixedMode == null,
            mode == runtime.currentMode, progress, runtime.presentation.scrollTopTick,
            removal = data.removalSeq.takeIf { it > 0 }?.let { LibraryRemoval(it, data.removedKeys) },
            titleSubtitle = libraryFolderSubtitle(data, mode)),
        actions = LibraryModeActions(runtime.data, runtime::selectMode, runtime.interaction::toggleSelected,
            runtime::selectFolder, runtime.navigation.onOpenVideo, { runtime.loadMore(mode) },
            runtime.dependencies.playbackQueue::set,
            onPrepareCollection = { items, bvid, title ->
                runtime.dependencies.playbackQueue.set(items, bvid, title)
                runtime.dependencies.localCollection.set(bvid, items, title)
            },
            onCreateFolder = if (mode == 0) {{ showCreateFolder = true }} else null,
            onOpenFolder = runtime::openFolder,
            onCloseFolder = runtime::closeFolder,
            onSearchFolder = {
                // 搜索走 interaction.searching 这条既有路径。先打开搜索层再清旧关键词：
                // 倒过来会等上一个收藏夹的结果回来才弹出搜索页。
                runtime.interaction.toggleSearch()
                runtime.scope.launch { runtime.data.clearFolderKeyword() }
            },
            onSortFolder = { sort -> runtime.scope.launch { runtime.data.setFolderSort(sort) } },
            onToggleFolderDescending = runtime.data::toggleFolderDescending,
            onFilterFolder = { type -> runtime.scope.launch { runtime.data.setFolderContentType(type) } },
        ),
    )
    app.islet.client.feature.library.presentation.CreateFolderDialog(
        show = showCreateFolder,
        busy = createBusy,
        onDismiss = { showCreateFolder = false },
        onCreate = { title, _, privacy ->
            createBusy = true
            runtime.scope.launch {
                val message = runtime.data.createFolder(title, privacy)
                createBusy = false
                showCreateFolder = false
                runtime.context.showToast(message ?: "已创建「${title.trim()}」")
            }
        },
    )
    }
}

/** 收藏夹二级页的大标题：直接显示当前文件夹名；未进入文件夹时用当前 mode 的标题。 */
internal fun libraryFolderTitle(data: LibraryUiState, mode: Int): String {
    val favorites = data.favorites
    val folder = favorites.folders.getOrNull(favorites.index)
    // 之前固定返回 MODES[0]，历史（mode=1）与稍后再看（mode=2）也显示成「收藏」。
    return if (mode == 0 && favorites.openFolder && folder != null) folder.title else MODES[mode.coerceIn(0, MODES.lastIndex)]
}

/** 收藏夹二级页大标题的副标题：夹内内容数。 */
internal fun libraryFolderSubtitle(data: LibraryUiState, mode: Int): String? {
    val favorites = data.favorites
    val folder = favorites.folders.getOrNull(favorites.index)
    return if (mode == 0 && favorites.openFolder && folder != null) "${folder.count} 个内容" else null
}

internal fun libraryModeContent(
    interaction: LibraryInteractionStateHolder, data: LibraryUiState, ui: LibraryInteractionState, mode: Int,
): LibraryModeContent {
    val favorites = data.favorites
    // 二级页搜索走接口 keyword，结果已经是服务端过滤过的；再按本地关键词过一遍会把
    // 命中简介/标签的内容滤掉。文件夹列表页没有接口级搜索，仍用本地过滤。
    val folderVideos = if (favorites.openFolder) favorites.displayVideos
        else interaction.visibleVideos(favorites.displayVideos)
    return LibraryModeContent(
        favorites.folders, favorites.ready, favorites.index,
        folderVideos, interaction.visibleEntries(data.history.entries),
        interaction.visibleEntries(data.watchLater).take(ui.watchLaterVisibleCount), data.loading[mode] == true,
        data.errors[mode], ui.batchMode, ui.selected,
        when(mode) { 0 -> favorites.hasMore; 1 -> data.history.hasMore; else -> ui.watchLaterVisibleCount < data.watchLater.size },
        allWatchLater = data.watchLater.map { it.toVideoItem() },
        folderOpen = favorites.openFolder,
        folderSort = favorites.sort,
        folderContentType = favorites.contentType,
        folderDescending = favorites.descending,
    )
}

@Composable
internal fun LibrarySearchOverlay(
    runtime: LibraryRuntime, data: LibraryUiState, ui: LibraryInteractionState,
    windowAlpha: Float, maskAlpha: Float, contentAlpha: Float, rise: Float,
) {
    val interaction = runtime.interaction
    val mode = runtime.currentMode
    // 搜索页在动画期间每帧都会重组：按数据/关键词缓存过滤结果，
    // 避免每帧对整页收藏/历史做一遍 filter + map。
    val results = remember(
        mode, ui.query, ui.watchLaterVisibleCount,
        data.favorites.videos, data.favorites.descending, data.favorites.openFolder,
        data.history.entries, data.watchLater,
    ) {
        when (mode) {
            // 收藏夹内搜索走接口 keyword，结果已经是服务端过滤过的，再按标题过滤一次会漏掉匹配简介的内容。
            0 -> if (data.favorites.openFolder) {
                data.favorites.displayVideos
            } else {
                interaction.visibleVideos(data.favorites.displayVideos)
            }
            1 -> interaction.visibleEntries(data.history.entries).map { it.toVideoItem() }
            else -> interaction.visibleEntries(data.watchLater).take(ui.watchLaterVisibleCount).map { it.toVideoItem() }
        }
    }
    LibrarySearchPage(
        LibrarySearchContent(runtime.request.title, ui.searchHistory, results, data.loading[mode] == true, data.errors[mode]),
        // 搜索结果里点开的视频同样先准备队列，否则播完没有下一集可连。
        LibrarySearchActions(
            onClearHistory = interaction::clearSearchHistory,
            onSubmit = { word ->
                interaction.submitQuery(word)
                // 收藏夹内搜索交给接口：只过滤本地已加载的几页会漏结果。
                if (mode == 0 && data.favorites.openFolder) runtime.scope.launch { runtime.data.searchFolder(word) }
            },
            onBack = runtime::closeSearch,
            onOpenVideo = { video ->
                runtime.dependencies.playbackQueue.set(results, video.bvid)
                runtime.navigation.onOpenVideo(video)
            },
        ),
        windowAlpha = windowAlpha,
        maskAlpha = maskAlpha,
        contentAlpha = contentAlpha,
        rise = rise,
    )
}

@Composable
internal fun LibraryTransferSheet(runtime: LibraryRuntime, data: LibraryUiState, ui: LibraryInteractionState) {
    val folders = data.favorites.folders
    val folderIndex = data.favorites.index
    // 移动 / 复制：与视频页点「收藏」后弹出的收藏夹菜单同一套底部面板。
    val activeTransfer = ui.transferMode
    val sourceId = folders.getOrNull(folderIndex)?.id
    val targets = folders.filter { it.id != sourceId }
    app.islet.client.feature.library.presentation.FavoriteFolderSheet(
        show = activeTransfer != null,
        state = app.islet.client.feature.library.presentation.FavoriteFolderSheetUiState(
            title = if (activeTransfer == 1) "移动到收藏夹" else "复制到收藏夹",
            description = "选择目标收藏夹 · 已选择 ${ui.selected.size} 个视频",
            folders = targets.map { folder ->
                app.islet.client.feature.library.presentation.FavoriteFolderOption(
                    folder.id, folder.title, folder.count,
                )
            },
            emptyMessage = "没有其他可用的收藏夹",
        ),
        onDismiss = runtime.interaction::dismissTransfer,
        onSelect = { id -> targets.firstOrNull { it.id == id }?.let { runtime.transfer(activeTransfer ?: 2, it) } },
    )
}
