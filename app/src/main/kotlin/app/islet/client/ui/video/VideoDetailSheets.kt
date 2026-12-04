package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.islet.client.feature.video.presentation.VideoDetailUiStateHolder
import app.islet.client.feature.video.presentation.VideoDetailViewActions

/** pendingFolderId 只用于显示“正在保存…”；面板内提交时没有具体单夹，用这个占位。 */
private const val pendingFolderMarker = -1L

@Composable
internal fun VideoDetailSheets(
    ui: VideoDetailUiStateHolder,
    interaction: app.islet.client.feature.video.application.VideoInteractionState,
    actions: VideoDetailViewActions,
) {
    // 投币用 PiliPlus 的整页投币界面（硬币箱 / 角色 / 余额 / 同时点赞）。
    val page = LocalVideoPageState.current
    val session = page.dependencies.comments.session
    // 收藏夹 sheet 同样从播放器下方开始，半屏视频不被遮住。
    val sheetMaxHeight = rememberVideoSheetMaxHeight(
        playerBottomPx = if (ui.fullscreen.value) 0f else page.playerBottomPx,
        fullscreen = ui.fullscreen.value,
    )
    CoinPayOverlay(
        visible = ui.coinSheet.value,
        balance = session.value?.coins,
        alreadyCoined = interaction.coined,
        allowTwoCoins = actions.allowTwoCoins,
        onDismiss = { ui.coinSheet.value = false },
        onConfirm = { count, alsoLike -> actions.doCoin(count, alsoLike) },
    )

    // 收藏夹勾选只在面板内暂存：点「完成」才一次提交，取消/关闭不写服务器。
    var stagedFolders by remember { mutableStateOf<Set<Long>>(emptySet()) }
    LaunchedEffect(ui.favSheet.value, interaction.favoritesLoaded) {
        if (ui.favSheet.value) stagedFolders = interaction.folderIds
    }
    // 新建收藏夹：创建成功后勾选新夹，用户直接点「完成」就能收进新夹。
    var createFolderBusy by remember { mutableStateOf(false) }
    app.islet.client.feature.library.presentation.CreateFolderDialog(
        show = ui.favCreateSheet.value,
        busy = createFolderBusy,
        onDismiss = { ui.favCreateSheet.value = false },
        onCreate = { title, _, privacy ->
            createFolderBusy = true
            actions.createAndSelectFolder(title, privacy) { folderId ->
                createFolderBusy = false
                ui.favCreateSheet.value = false
                stagedFolders = stagedFolders + folderId
            }
        },
    )
    app.islet.client.feature.library.presentation.FavoriteFolderSheet(
        show = ui.favSheet.value,
        state = app.islet.client.feature.library.presentation.FavoriteFolderSheetUiState(
            title = "收藏到", description = "勾选收藏夹，点「完成」保存",
            folders = interaction.folders.map { folder ->
                app.islet.client.feature.library.presentation.FavoriteFolderOption(
                    folder.id, folder.title, folder.count, folder.id in stagedFolders,
                )
            },
            loading = interaction.favoritesLoading,
            pendingFolderId = if (interaction.busy && ui.favSheet.value) pendingFolderMarker else null,
        ),
        onDismiss = { if (!interaction.busy) ui.favSheet.value = false },
        onSelect = { id ->
            if (!interaction.busy) {
                stagedFolders = if (id in stagedFolders) stagedFolders - id else stagedFolders + id
            }
        },
        onConfirm = { actions.applyFolders(stagedFolders) },
        confirmEnabled = if (!interaction.favorited) stagedFolders.isNotEmpty() else true,
        confirmText = if (interaction.favorited && stagedFolders.isEmpty()) "取消收藏" else "完成",
        onCreateFolder = { ui.favCreateSheet.value = true },
        maxBodyHeight = sheetMaxHeight,
    )

    // 互动栏「下载」：和播放器里的缓存画质面板共用同一套底部 ActionSheet。
    var cacheAll by remember { mutableStateOf(false) }
    val cacheQualities = actions.cacheQualities
    VideoCacheQualitySheet(
        visible = ui.cacheSheet.value,
        cacheQualities = cacheQualities,
        episodeCount = actions.cacheEpisodeCount,
        cacheAll = cacheAll,
        onToggleAll = { cacheAll = !cacheAll },
        onDismiss = { ui.cacheSheet.value = false; cacheAll = false },
        onPick = { quality, all ->
            if (all) actions.cacheAll(quality) else actions.cacheVideo(quality)
            ui.cacheSheet.value = false
            cacheAll = false
        },
    )
}
