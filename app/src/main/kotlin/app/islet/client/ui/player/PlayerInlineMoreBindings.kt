package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.islet.client.core.application.PlaybackController
import com.aritxonly.teak.common.modal.TeakActionSheet
import app.islet.client.feature.video.presentation.HalfMoreSettingsActions
import app.islet.client.feature.video.presentation.HalfMoreState
import app.islet.client.feature.video.presentation.HalfScreenMoreSheet
import app.islet.client.feature.video.presentation.VideoMediaInput
import app.islet.client.feature.video.presentation.VideoPlayerPresentation
import app.islet.client.feature.video.presentation.VideoPlayerUiStateHolder
import app.islet.client.feature.video.presentation.qualityMenuLabel

@Composable
internal fun PlayerInlineMore(
    playback: PlaybackController, media: VideoMediaInput, presentation: VideoPlayerPresentation,
    ui: VideoPlayerUiStateHolder,
    /** CDN 选择器由 app 装配层持有，展示层不直接查全局容器。 */
    cdnSettings: app.islet.client.feature.settings.application.CdnSettingsStateHolder,
    /** 与全屏同一条切换路径：只改本次播放的档位，不碰画质偏好。 */
    onQualitySelected: (Int) -> Unit,
) {
    val settings = LocalVideoPageState.current.settings
    val page = LocalVideoPageState.current
    val fullscreen = presentation.fullscreen
    var halfMoreOpen by ui.halfMoreOpen
    var speed by ui.speed
    var fsAutoPlayNext by ui.fsAutoPlayNext
    var fsLoopMode by ui.fsLoopMode
    var fsMirror by ui.fsMirror
    var fsSubtitlesOn by ui.fsSubtitlesOn
    var fsSleepAt by ui.fsSleepAt
    // 弹幕设置的二级 sheet：从「更多」里打开，跟「更多」是两个独立面板。
    var danmakuSheetOpen by remember { mutableStateOf(false) }
    var cdnSheetOpen by remember { mutableStateOf(false) }
    var qualitySheetOpen by remember { mutableStateOf(false) }
    // 「更多」不能高过播放器底部：和收藏/投屏共用同一条高度上限。
    val sheetMaxHeight = rememberVideoSheetMaxHeight(
        playerBottomPx = page.playerBottomPx,
        fullscreen = false,
    )
    LaunchedEffect(fullscreen) {
        if (fullscreen) { danmakuSheetOpen = false; cdnSheetOpen = false; qualitySheetOpen = false }
    }
    // 半屏「更多」：与全屏 MorePanel 同一套设置项，复用评论区同款底部弹簧面板。
    // 缓存/稍后再看/小窗/投屏四个快捷项已搬走，见 InlinePlayerMoreSheet 的注释。
    if (!fullscreen) {
        HalfScreenMoreSheet(
            visible = halfMoreOpen,
            accentColor = app.islet.client.BrandPink,
            onDismiss = { halfMoreOpen = false },
            maxBodyHeight = sheetMaxHeight,
            state = HalfMoreState(
                speed = speed,
                autoPlayNext = fsAutoPlayNext,
                loopMode = fsLoopMode,
                mirror = fsMirror,
                backgroundPlay = settings.backgroundPlay,
                subtitlesOn = fsSubtitlesOn,
                sleepAtMs = fsSleepAt,
                qualityLabel = if (media.autoQuality) "自动"
                    else media.quality?.let { qualityMenuLabel(it.label) }.orEmpty(),
            ),
            settings = inlineMoreSettingsActions(playback, ui, settings, {
                danmakuSheetOpen = true
            }, {
                cdnSheetOpen = true
            }, {
                qualitySheetOpen = true
            }),
        )
        // 弹幕设置 / CDN / 画质三个二级面板挂在一起，主函数只负责状态。
        PlayerMoreSecondarySheets(
            media = media,
            sheets = PlayerMoreSubSheets(
                danmakuOpen = danmakuSheetOpen, onDanmakuDismiss = { danmakuSheetOpen = false },
                cdnOpen = cdnSheetOpen, onCdnDismiss = { cdnSheetOpen = false },
                cdn = cdnSettings,
                qualityOpen = qualitySheetOpen, onQualityDismiss = { qualitySheetOpen = false },
                onQualitySelected = { id ->
                    qualitySheetOpen = false
                    onQualitySelected(id)
                },
            ),
            maxBodyHeight = sheetMaxHeight,
        )
    }
}

/** 二级面板的开关；打包后主函数不用再铺一长串布尔。 */
private class PlayerMoreSubSheets(
    val danmakuOpen: Boolean, val onDanmakuDismiss: () -> Unit,
    val cdnOpen: Boolean, val onCdnDismiss: () -> Unit,
    val cdn: app.islet.client.feature.settings.application.CdnSettingsStateHolder,
    val qualityOpen: Boolean, val onQualityDismiss: () -> Unit,
    val onQualitySelected: (Int) -> Unit,
)

@Composable
private fun PlayerMoreSecondarySheets(
    media: VideoMediaInput,
    sheets: PlayerMoreSubSheets,
    maxBodyHeight: androidx.compose.ui.unit.Dp,
) {
    // 面板用的是主题化表面，弹幕设置这套原本的白色配色要换成主题色，否则浅色下看不见。
    TeakActionSheet(
        visible = sheets.danmakuOpen,
        onDismiss = sheets.onDanmakuDismiss,
        title = "弹幕设置",
    ) {
        CompositionLocalProvider(LocalDanmakuPanelPalette provides themedDanmakuPanelPalette()) {
            DanmakuSettingsContent(
                fullscreen = false,
                onInteract = {},
                danmakuItems = media.danmaku,
            ) { DanmakuCloudRulesEntry({}) }
        }
    }
    // CDN 设置：打开才创建选择器并测速，关掉「更多」时不会有任何网络请求。
    PlayerCdnSheet(
        visible = sheets.cdnOpen,
        onDismiss = sheets.onCdnDismiss,
        cdn = sheets.cdn,
    )
    PlayerQualitySheet(
        visible = sheets.qualityOpen,
        qualities = media.info?.qualities.orEmpty(),
        currentQualityId = media.quality?.id ?: 0,
        autoQuality = media.autoQuality,
        onDismiss = sheets.onQualityDismiss,
        onPick = sheets.onQualitySelected,
        maxBodyHeight = maxBodyHeight,
    )
}

/**
 * 半屏「修改当前画质」。只列具体档位，不列「自动」：
 * 「自动」是按当前网速重新选档，和这里「指定一档、只对本次播放生效」是两回事。
 */
@Composable
private fun PlayerQualitySheet(
    visible: Boolean,
    qualities: List<app.islet.client.core.model.video.Quality>,
    currentQualityId: Int,
    autoQuality: Boolean,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
    maxBodyHeight: androidx.compose.ui.unit.Dp,
) {
    TeakActionSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = "修改当前画质",
        maxBodyHeight = maxBodyHeight,
    ) {
        // 与全屏画质面板一致：不列 720P 以下档位，最高不足 720P 时退回完整列表。
        val menu = qualities.filter { it.id >= 64 }.ifEmpty { qualities }
        if (menu.isEmpty()) {
            ActionSheetRow(label = "暂无可用画质", enabled = false) {}
        }
        menu.forEach { item ->
            val current = !autoQuality && item.id == currentQualityId
            ActionSheetRow(label = qualityMenuLabel(item.label) + if (current) "  · 当前" else "") {
                onPick(item.id)
            }
        }
    }
}


private fun inlineMoreSettingsActions(
    playback: PlaybackController, ui: VideoPlayerUiStateHolder,
    settings: app.islet.client.core.domain.SettingsRepository,
    onOpenDanmakuSettings: () -> Unit,
    onOpenCdnSettings: () -> Unit,
    onOpenQualitySettings: () -> Unit,
): HalfMoreSettingsActions {
    var speed by ui.speed
    var fsAutoPlayNext by ui.fsAutoPlayNext
    var fsLoopMode by ui.fsLoopMode
    var fsMirror by ui.fsMirror
    var fsSubtitlesOn by ui.fsSubtitlesOn
    var fsSleepAt by ui.fsSleepAt
    return HalfMoreSettingsActions(
        onSpeed = {
            speed = it
            playback.setSpeed(it)
        },
        onAutoPlayNext = { fsAutoPlayNext = !fsAutoPlayNext },
        onLoopMode = { fsLoopMode = it },
        onMirror = { fsMirror = !fsMirror },
        onBackgroundPlay = {
            settings.backgroundPlay = !settings.backgroundPlay
        },
        onSubtitlesToggle = { fsSubtitlesOn = !fsSubtitlesOn },
        onDanmakuSettings = onOpenDanmakuSettings,
        onCdnSettings = onOpenCdnSettings,
        onQualitySettings = onOpenQualitySettings,
        onSleepAt = { target ->
            fsSleepAt = target
        },
    )
}
