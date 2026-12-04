package app.islet.client.feature.video.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun FullscreenSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long = 0L,
    onInteract: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    externalPressed: Boolean = false,
    externalLook: Float = 0f,
    onScrubStart: () -> Unit = {},
    onScrubEnd: () -> Unit = {},
    onLookChanged: (Float) -> Unit = {},
    onScrubPreview: (Long) -> Unit = {},
    onScrubCancelChanged: (Boolean) -> Unit = {},
) {

    val ui = remember { FullscreenSeekBarUiStateHolder() }
    val pressed by ui.pressed
    val dragRatio by ui.dragRatio
    val dragLook by ui.dragLook
    val ratio = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shown = if (dragRatio >= 0f) dragRatio else ratio
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    // 阈值由 dp 换算：50px 在 3x 屏上只有 16dp，一碰就会误判成取消。
    val enterPx = with(density) { SEEK_CANCEL_ENTER_DP.dp.toPx() }
    val exitPx = with(density) { (SEEK_CANCEL_ENTER_DP - SEEK_CANCEL_EXIT_HYSTERESIS_DP).dp.toPx() }
    // 触感实例不进 pointerInput 的 key：万一它被重组替换，会让进行中的手势被重启。
    val currentHaptics by rememberUpdatedState(haptics)
    BoxWithConstraints(
        modifier = modifier
            .height(24.dp)
            .fullscreenSeekGestures(
                durationMs, ui, onInteract, onSeek, onScrubStart, onScrubEnd,
                onLookChanged, onScrubPreview, onScrubCancelChanged,
                { currentHaptics }, enterPx, exitPx,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        FullscreenSeekTrack(maxWidth, shown, durationMs, bufferedMs, pressed || externalPressed, dragLook, externalLook)
    }
}

private fun Modifier.fullscreenSeekGestures(
    durationMs: Long, ui: FullscreenSeekBarUiStateHolder,
    onInteract: () -> Unit, onSeek: (Long) -> Unit,
    onScrubStart: () -> Unit, onScrubEnd: () -> Unit,
    onLookChanged: (Float) -> Unit, onScrubPreview: (Long) -> Unit,
    onScrubCancelChanged: (Boolean) -> Unit,
    haptics: () -> androidx.compose.ui.hapticfeedback.HapticFeedback,
    enterPx: Float, exitPx: Float,
): Modifier {
    var pressed by ui.pressed
    var dragRatio by ui.dragRatio
    var dragLook by ui.dragLook
    return pointerInput(durationMs, enterPx, exitPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            pressed = true
            dragLook = 0f
            onScrubStart()
            onLookChanged(0f)
            var lastX = down.position.x
            var cancelArmed = false
            onInteract()
            if (durationMs > 0) {
                dragRatio = (down.position.x / size.width).coerceIn(0f, 1f)
                onScrubPreview((dragRatio * durationMs).toLong())
            }
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dx = change.position.x - lastX
                if (kotlin.math.abs(dx) > 0.5f) {
                    dragLook = (dragLook + dx / (size.width * 0.08f))
                        .coerceIn(-1f, 1f)
                    onLookChanged(dragLook)
                }
                lastX = change.position.x
                if (durationMs > 0) {
                    dragRatio = (change.position.x / size.width).coerceIn(0f, 1f)
                    onScrubPreview((dragRatio * durationMs).toLong())
                }
                // 上滑越过阈值即标记「松手取消」。只在状态翻转时震一下：
                // 停在阈值线上会来回抖，每帧都震会变成震动风暴。
                val upDy = down.position.y - change.position.y
                val armed = seekCancelArmed(upDy, enterPx, exitPx, cancelArmed)
                if (armed != cancelArmed) {
                    cancelArmed = armed
                    ui.cancelArmed.value = armed
                    onScrubCancelChanged(armed)
                    if (armed) haptics().performHapticFeedback(HapticFeedbackType.KeyboardTap)
                }
                change.consume()
            }
            // 已经上滑取消：不 seek，进度条随着状态复位回到真实播放位置。
            if (durationMs > 0 && dragRatio >= 0f && !cancelArmed) {
                onSeek((dragRatio * durationMs).toLong())
            }
            dragRatio = -1f
            dragLook = 0f
            pressed = false
            ui.cancelArmed.value = false
            onScrubCancelChanged(false)
            onScrubEnd()
            onLookChanged(0f)
            onScrubPreview(-1L)
        }
    }
}

@Composable
private fun FullscreenSeekTrack(
    w: androidx.compose.ui.unit.Dp, shown: Float, durationMs: Long, bufferedMs: Long,
    thick: Boolean, dragLook: Float, externalLook: Float,
) {
    val thickness = if (thick) 4.dp else 2.5.dp
    val seekAccent = MiuixTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(thickness)
            .clip(Capsule())
            .background(Color.White.copy(alpha = 0.3f)),
    )
    val bufferedRatio = if (durationMs > 0) {
        (bufferedMs.toFloat() / durationMs).coerceIn(shown, 1f)
    } else {
        0f
    }
    Box(
        modifier = Modifier
            .width(w * bufferedRatio)
            .height(thickness)
            .clip(Capsule())
            .background(Color.White.copy(alpha = 0.52f)),
    )
    Box(
        modifier = Modifier
            .width(w * shown)
            .height(thickness)
            .clip(Capsule())
            .background(seekAccent),
    )
    val thumbSize = 17.6.dp
    val activeLook = if (kotlin.math.abs(dragLook) > 0.01f) dragLook else externalLook
    val thumbX = (w * shown - thumbSize / 2f)
        .coerceIn(0.dp, (w - thumbSize).coerceAtLeast(0.dp))
    TvSeekThumb(
        look = activeLook,
        modifier = Modifier
            .padding(start = thumbX)
            .offset(y = (-1).dp)
            .size(thumbSize),
    )
}
