package com.blfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.blfun.core.application.PlaybackController
import com.aritxonly.teak.common.modal.TeakActionSheet

@Composable
internal fun PlayerInlineMore(
    playback: PlaybackController, media: VideoMediaInput, presentation: VideoPlayerPresentation,
    ui: VideoPlayerUiStateHolder,
    /** CDN 选择器由 app 装配层持有，展示层不直接查全局容器。 */
    cdnSettings: com.blfun.feature.settings.application.CdnSettingsStateHolder,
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
    // 「更多」不能高过播放器底部：和收藏/投屏共用同一条高度上限。
    val sheetMaxHeight = rememberVideoSheetMaxHeight(
        playerBottomPx = page.playerBottomPx,
        fullscreen = false,
    )
    LaunchedEffect(fullscreen) { if (fullscreen) { danmakuSheetOpen = false; cdnSheetOpen = false } }
    // 半屏「更多」：与全屏 MorePanel 同一套设置项，复用评论区同款底部弹簧面板。
    // 缓存/稍后再看/小窗/投屏四个快捷项已搬走，见 InlinePlayerMoreSheet 的注释。
    if (!fullscreen) {
        HalfScreenMoreSheet(
            visible = halfMoreOpen,
            accentColor = com.blfun.BrandPink,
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
            ),
            settings = inlineMoreSettingsActions(playback, ui, settings, {
                danmakuSheetOpen = true
            }, {
                cdnSheetOpen = true
            }),
        )
        // 弹幕设置 / CDN 两个二级面板挂在一起，主函数只负责状态。
        PlayerMoreSecondarySheets(
            media = media,
            sheets = PlayerMoreSubSheets(
                danmakuOpen = danmakuSheetOpen, onDanmakuDismiss = { danmakuSheetOpen = false },
                cdnOpen = cdnSheetOpen, onCdnDismiss = { cdnSheetOpen = false },
                cdn = cdnSettings,
            ),
        )
    }
}

/** 二级面板的开关；打包后主函数不用再铺一长串布尔。 */
private class PlayerMoreSubSheets(
    val danmakuOpen: Boolean, val onDanmakuDismiss: () -> Unit,
    val cdnOpen: Boolean, val onCdnDismiss: () -> Unit,
    val cdn: com.blfun.feature.settings.application.CdnSettingsStateHolder,
)

@Composable
private fun PlayerMoreSecondarySheets(
    media: VideoMediaInput,
    sheets: PlayerMoreSubSheets,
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
}


private fun inlineMoreSettingsActions(
    playback: PlaybackController, ui: VideoPlayerUiStateHolder,
    settings: com.blfun.core.domain.SettingsRepository,
    onOpenDanmakuSettings: () -> Unit,
    onOpenCdnSettings: () -> Unit,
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
        onSleepAt = { target ->
            fsSleepAt = target
        },
    )
}
