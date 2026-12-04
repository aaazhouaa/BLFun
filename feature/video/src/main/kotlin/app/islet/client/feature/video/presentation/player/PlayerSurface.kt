package app.islet.client.feature.video.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.viewinterop.AndroidView
import app.islet.client.core.application.PlaybackVideoOutputMode
import app.islet.client.core.model.video.SponsorSegment
import app.islet.client.feature.video.presentation.VideoPlaybackPlatform

@Composable
fun PlayerSurface(
    playback: VideoPlaybackPlatform,
    media: VideoMediaInput,
    presentation: VideoPlayerPresentation,
    ui: VideoPlayerUiStateHolder,
    danmakuVisible: Boolean,
    btLatencyMs: Int,
    sponsor: SponsorSegment?,
    picture: VideoPictureSettings, slots: PlayerSurfaceSlots,
    page: PlayerPageHost,
    onSkip: (SponsorSegment) -> Unit,
) {
    val state = playback.state.collectAsState()
    val playing by remember(playback) { derivedStateOf { state.value.playing } }
    var playerViewRef by ui.playerViewRef
    // 展开补间：小窗退出后先把画面按小窗矩形画一帧，再插值回正常位置。
    // 系统只负责窗口本身的动画，画面内容要自己跟上，否则会看到“窗口已展开、画面还在小窗尺寸”。
    val expandFrom = page.pipExpandFrom
    // 终点必须在动画开始时定下来：graphicsLayer 的变换会反过来影响
    // onGloballyPositioned 量到的矩形，边算边读会一路往缩小方向追。
    var expandTo by remember(expandFrom) { mutableStateOf<List<Int>>(emptyList()) }
    val expandProgress = remember(expandFrom) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(expandFrom) {
        if (expandFrom.isEmpty()) return@LaunchedEffect
        // 退出小窗后还会再量一次正常布局；等它换掉小窗里那组坐标。
        val target = kotlinx.coroutines.withTimeoutOrNull(600L) {
            androidx.compose.runtime.snapshotFlow { ui.playerWindowRect.value }
                .first { it.size == 4 && it != expandFrom }
        }
        // 量不到就只落一帧正常布局，不把画面留在小窗尺寸上。
        if (target == null) return@LaunchedEffect
        expandTo = target
        expandProgress.snapTo(0f)
        expandProgress.animateTo(1f, androidx.compose.animation.core.tween(280))
        expandTo = emptyList()
        // 动画结束后立即清掉起点：这个值在小窗期间就没用了，
        // 留着会让下次重组再从旧位置展开一次。
        page.clearPipExpand()
    }
    val fullscreen = presentation.fullscreen
    val danmaku = media.danmaku
    // 小窗只留纯画面：普通弹幕、高赞弹幕、常显进度条都不进画中画。
    val surfaceOverlaysVisible = danmakuVisible && !presentation.pictureInPicture
    val boosting by ui.boosting
    val boostSpeed by ui.boostSpeed
    val speed by ui.speed
    // 杜比视界只能走直通表面；此时缩放/镜像/色觉辅助都做不到，下面统一关掉。
    val outputTarget by playback.videoOutputTarget.collectAsState()
    val directSurface = outputTarget?.mode == PlaybackVideoOutputMode.DolbyVision
    Box(
        modifier = Modifier.fillMaxSize()
            .then(if (directSurface) Modifier else Modifier.playerPictureGestures(ui))
            .drawColorAssist(ui, enabled = !directSurface),
    ) {
        // 只缩放视频画面本身：弹幕、进度条、赞助提示都不跟着变大变小。
        Box(modifier = Modifier.fillMaxSize()
            .then(if (directSurface) Modifier else Modifier.playerPictureTransform(ui))
            .then(
                // 展开补间只拿画面层做，叠加在原有的缩放/镜像之外。
                // 这里读动画进度而不是提前算好的值：graphicsLayer 在绘制阶段执行，
                // 捕获的快照值会停在第一帧，画面就不会动了。
                if (expandFrom.isEmpty()) Modifier else Modifier.graphicsLayer {
                    val frame = app.islet.client.core.domain.pipExpandTransform(
                        expandFrom, expandTo, expandProgress.value,
                    ) ?: return@graphicsLayer
                    val (x, y, scale) = frame
                    translationX += x
                    translationY += y
                    scaleX *= scale
                    scaleY *= scale
                },
            )) {
            AndroidView(
                factory = { ctx -> PlayerOutputHost(ctx) },
                // 画面未出帧（小窗比例变化重建 SurfaceTexture）时保持黑色，
                // 否则会透出 Activity 窗口背景，表现为切小窗先白一帧。
                modifier = Modifier.fillMaxSize()
                    .background(Color.Black)
                    .onGloballyPositioned { coords ->
                        // 小窗期间量到的是小窗内坐标：上报上去会被当成 sourceRectHint 使用，
                        // 并在参数刷新时反复重设宽高比，表现为切小窗后画面重建一下才正常。
                        if (presentation.pictureInPicture) return@onGloballyPositioned
                        // 小窗转场从画面矩形开始，而不是拿整个窗口缩放。
                        val topLeft = coords.localToWindow(androidx.compose.ui.geometry.Offset.Zero)
                        val rect = listOf(
                            topLeft.x.toInt(), topLeft.y.toInt(),
                            (topLeft.x + coords.size.width).toInt(),
                            (topLeft.y + coords.size.height).toInt(),
                        )
                        if (ui.playerWindowRect.value != rect) ui.playerWindowRect.value = rect
                    },
                update = { host ->
                    host.bind {
                        playback.createOutput(host.context).also { playerViewRef = it }
                    }
                },
                onRelease = { host -> host.dispose() },
            )
        }

        if (surfaceOverlaysVisible) {
            val hot = if (picture.hotDanmakuEnabled && !ui.fsAudioOnly.value) ui.danmakuHit.hotPresentation.value
                else HotDanmakuPresentation()
            slots.danmaku(danmaku, { ui.frameMs.longValue - btLatencyMs }, playing,
                if (boosting) boostSpeed else speed, Modifier.fillMaxSize(), fullscreen, hot, ui.danmakuHit,
                media.danmakuCid)
        }

        PlayerAlwaysProgress(ui, fullscreen, picture.progressBarMode, picture.accentColor)
        PlayerHotDanmakuOverlay(ui, fullscreen, picture, surfaceOverlaysVisible)
        if (sponsor != null) {
            PlayerSponsorOverlay(sponsor, fullscreen, picture.accentColor) { segment ->
                onSkip(segment)
            }
        }

    }

}

private fun Modifier.playerPictureTransform(ui: VideoPlayerUiStateHolder): Modifier {
    val fsMirror by ui.fsMirror
    var videoScale by ui.videoScale
    var videoRotation by ui.videoRotation
    var videoOffset by ui.videoOffset
    return this
        .fillMaxSize()
        .graphicsLayer {
            scaleX = (if (fsMirror) -1f else 1f) * videoScale
            scaleY = videoScale
            rotationZ = videoRotation
            translationX = videoOffset.x
            translationY = videoOffset.y
        }
}

/** 双指缩放/旋转/平移只改视频画面；手势层仍铺满整个播放器，弹幕大小不受影响。 */
private fun Modifier.playerPictureGestures(ui: VideoPlayerUiStateHolder): Modifier {
    var videoScale by ui.videoScale
    var videoRotation by ui.videoRotation
    var videoOffset by ui.videoOffset
    return this
        .fillMaxSize()
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.count { it.pressed } >= 2) {
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        val rotation = event.calculateRotation()
                        videoScale = (videoScale * zoom).coerceIn(0.4f, 3f)
                        videoRotation += rotation
                        videoOffset += pan
                        event.changes.forEach { it.consume() }
                    }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
}

private fun Modifier.drawColorAssist(ui: VideoPlayerUiStateHolder, enabled: Boolean): Modifier {
    val fsColorAssist by ui.fsColorAssist
    return this.drawWithContent {
        drawContent()
        if (!enabled) return@drawWithContent
        when (fsColorAssist) {
            1 -> drawRect(Color.Gray, blendMode = BlendMode.Saturation)
            2 -> drawRect(Color(0x3300A8FF), blendMode = BlendMode.Color)
        }
    }
}
