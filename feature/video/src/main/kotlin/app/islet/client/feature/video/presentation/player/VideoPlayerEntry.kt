package app.islet.client.feature.video.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.islet.client.core.application.PlaybackVideoOutputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun VideoPlayerEntry(
    media: VideoMediaInput, presentation: VideoPlayerPresentation,
    actions: VideoPlayerActions, modifier: Modifier = Modifier, ports: PlayerEntryPorts,
) {
    val ui = remember {
        VideoPlayerUiStateHolder(
            ports.defaultSpeed(), ports.autoPlayNext(), ports.loopMode(), presentation.fullscreen,
        )
    }
    val playback = remember {
        ports.createPlayback()
    }
    // 评论区时间点需要页面级的 seek 端口；播放器组合/释放时同步登记与清理。
    val latestPresentation by androidx.compose.runtime.rememberUpdatedState(presentation)
    androidx.compose.runtime.DisposableEffect(playback, ports.engine.page) {
        ports.engine.page.seekAction = { positionMs ->
            // 画中画里看不到评论面板，任何触发都只跳进度，避免视频在后台被评论误拉起播。
            if (latestPresentation.pictureInPicture) playback.seekTo(positionMs)
            else playback.seekToAndPlay(positionMs)
        }
        onDispose { ports.engine.page.seekAction = null }
    }
    val observed = rememberPlayerObservedState(playback)
    val portraitVideo by observed.portraitVideo
    // 姿态监听在 Activity 里，看不到播放器宽高比：把当前是否为竖屏视频发布到页面状态。
    androidx.compose.runtime.SideEffect { ports.engine.page.portraitVideo = portraitVideo }
    BindPlayerInitialEffects(playback, media, ui, ports.engine)
    val tracking = remember { ports.tracking() }
    val sponsor = rememberPlayerSponsor(media.bvid, tracking, observed, ports.sponsorSkipMode)
    BindPlayerPresentationSetup(media, presentation, ui, ports.engine, portraitVideo)
    val latencyMs = ports.bluetoothLatency()
    BindPlayerContinuation(playback, presentation.fullscreenInfo, actions.transport.onPageSelected, ui,
        ports.engine.page, ports.hasNext, ports.engine.diagnostics.toast)
    BindPlayerEngineEffects(playback, observed, media, presentation, actions, ui, tracking, ports.engine)
    val audioOnly by ui.fsAudioOnly
    // 小窗里弹幕层已被关掉，弹幕时钟也不该再转，否则每帧都写 ui.frameMs 却没东西消费。
    val danmakuVisible = !audioOnly && !presentation.pictureInPicture &&
        ports.danmakuOn() && media.danmaku.isNotEmpty()
    val playing by observed.playing
    BindPlayerHotDanmaku(playback, danmakuVisible, ui)
    BindPlayerDanmakuClock(playback, playing, danmakuVisible, ui, media.danmakuCid)
    BindPlayerSystemBars(presentation.fullscreen, presentation.immersiveStatusBar, ui, portraitVideo)
    val outputTarget by playback.videoOutputTarget.collectAsState()
    BindPlayerWindowBrightness()
    BindPlayerHdrWindow(outputTarget?.mode ?: PlaybackVideoOutputMode.Standard)
    val visibleQualityId = outputTarget?.qualityId
    val visiblePresentation = if (media.autoQuality || visibleQualityId == media.quality?.id) presentation else {
        presentation.withQualityLabel(media.info?.qualities?.firstOrNull { it.id == visibleQualityId }?.label)
    }
    VideoPlayerLayout(playback, observed, media, visiblePresentation, actions, ui, danmakuVisible, latencyMs, sponsor, modifier,
        ports.render(playback, media, visiblePresentation, actions, ui))
}

private fun VideoPlayerPresentation.withQualityLabel(label: String?): VideoPlayerPresentation {
    if (label == null || label == fullscreenInfo.qualityLabel) return this
    return copy(fullscreenInfo = fullscreenInfo.copy(media = fullscreenInfo.media.copy(qualityLabel = label)))
}
