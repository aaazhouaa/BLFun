package app.islet.client.feature.video.presentation

import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 连续手势之间共用单/双击窗口，单次手势状态不跨按下保留。 */
internal class PlayerTapStateHolder {
    var atMs = 0L
    var pending: Job? = null
    var burstZone: PlayerTapZone? = null
    var burstCount = 0
}

/** 左 30% 点击区用于快退，右 30% 用于快进，中间 40% 保留双击播放/暂停。 */
internal enum class PlayerTapZone { Left, Center, Right }

internal fun playerTapZone(x: Float, width: Float): PlayerTapZone = when {
    x < width * 0.30f -> PlayerTapZone.Left
    x > width * 0.70f -> PlayerTapZone.Right
    else -> PlayerTapZone.Center
}

internal const val TAP_SEEK_STEP_MS = 10_000L

/** 到达片尾后多久内仍认为位置停在片尾：播放器在结束瞬间会把 position 读回 0。 */
internal const val TAP_SEEK_END_GRACE_MS = 1_500L

internal fun PlayerTapZone.seeksForward(): Boolean = this == PlayerTapZone.Right

/** [taps] 是这一串连击里的总点击次数，第一次双击对应 10 秒，之后每多一次再加 10 秒。 */
internal fun tapSeekTargetMs(positionMs: Long, durationMs: Long, forward: Boolean, taps: Int): Long {
    val delta = TAP_SEEK_STEP_MS * (taps - 1).coerceAtLeast(1)
    val target = if (forward) positionMs + delta else positionMs - delta
    return target.coerceIn(0L, durationMs.coerceAtLeast(0L))
}

/**
 * 连击快进的起点。
 *
 * 播到片尾后播放器会把 position 读回 0，这时再双击快进就会从片头重新累加，
 * 看起来像「快进到结尾后进度倒回去了」。所以上一串连击刚推到片尾的一小段时间内，
 * 位置即使读回 0 也仍然从片尾起算。
 */
internal fun tapSeekStartMs(
    positionMs: Long, durationMs: Long, ended: Boolean,
    lastTargetMs: Long, nowMs: Long, lastReachedEndAtMs: Long,
): Long {
    if (durationMs <= 0L) return 0L
    if (ended || positionMs >= durationMs) return durationMs
    val justReachedEnd = lastReachedEndAtMs > 0L &&
        nowMs - lastReachedEndAtMs in 0..TAP_SEEK_END_GRACE_MS
    return if (justReachedEnd && positionMs < lastTargetMs) durationMs else positionMs
}

internal class PlayerGestureSession(
    initial: Offset,
    private val width: () -> Float,
    private val touchSlop: () -> Float,
    private val leftSide: Boolean,
    private val verticalAllowed: Boolean,
    private val centerZone: Boolean,
    private val tapZone: PlayerTapZone,
    private val scope: CoroutineScope,
    private val taps: PlayerTapStateHolder,
    private val callbacks: () -> GestureCallbacks,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private var press = callbacks().captureDanmaku(initial)
    private var handedOff = false
    private var dragged = false
    private var horizontal = false
    private var dragVertical = false
    private var centerSwipe = false
    private var centerSwipeDy = 0f
    private var totalDy = 0f
    private var totalDx = 0f
    private var previous = initial
    private var longPressed = false
    private val downTime = now()
    private lateinit var longPressJob: Job

    fun startLongPress(): Job {
        longPressJob = scope.launch {
            delay(380)
            if (!dragged) {
                press?.cancel()
                press = null
                longPressed = true
                taps.atMs = 0
                taps.pending?.cancel()
                callbacks().onLongPressStart()
            }
        }
        return longPressJob
    }

    fun released() {
        if (dragged || longPressed) return
        val held = now() - downTime
        if (held >= 300) return
        val time = now()
        if (time - taps.atMs < 260) {
            taps.pending?.cancel()
            taps.pending = null
            press?.cancel()
            press = null
            val count = if (tapZone == taps.burstZone) taps.burstCount + 1 else 2
            taps.burstZone = tapZone
            taps.burstCount = count
            // 侧边连击要在同一串里继续累加，保留 atMs 让下一次短按仍算连击；
            // 中间区域维持原来的双击语义，下一击重新按单击处理。
            taps.atMs = if (tapZone == PlayerTapZone.Center) 0L else time
            callbacks().onMultiTap(tapZone, count)
        } else {
            taps.atMs = time
            taps.burstZone = null
            taps.burstCount = 0
            taps.pending?.cancel()
            val captured = press
            handedOff = true
            var confirmed = false
            taps.pending = scope.launch {
                delay(260)
                if (taps.atMs != 0L) {
                    if (captured != null) { captured.confirm(); confirmed = true }
                    else callbacks().onTap()
                }
            }.also { job -> job.invokeOnCompletion { if (!confirmed) captured?.cancel() } }
        }
    }

    fun move(position: Offset, consume: () -> Unit) {
        totalDx += position.x - previous.x
        totalDy += position.y - previous.y
        previous = position
        if (longPressed) {
            // 长按加速中只处理水平滑动倍速。
            if (callbacks().swipe.boostSwipeEnabled) callbacks().swipe.onBoostSwipe(totalDx / width())
            consume()
            return
        }
        if (!dragged && (abs(totalDy) > touchSlop() || abs(totalDx) > touchSlop())) {
            press?.cancel()
            press = null
            dragged = true
            horizontal = abs(totalDx) > abs(totalDy)
            dragVertical = !horizontal && verticalAllowed
            centerSwipe = !horizontal && centerZone && callbacks().swipe.centerSwipeEnabled
            longPressJob.cancel()
            if (!centerSwipe) callbacks().onDragStart(leftSide, horizontal, verticalAllowed)
        }
        if (dragged) {
            if (centerSwipe) {
                centerSwipeDy = totalDy
                consume()
            } else if (horizontal) {
                callbacks().onHorizontalDrag(totalDx / width())
            } else if (dragVertical) {
                callbacks().onDrag(leftSide, totalDy)
            }
            if (!centerSwipe && (horizontal || dragVertical)) consume()
        }
    }

    fun finish(centerThreshold: Float) {
        if (!handedOff) { press?.cancel(); press = null }
        if (dragged && (horizontal || dragVertical)) callbacks().onDragEnd()
        if (centerSwipe && abs(centerSwipeDy) > centerThreshold) callbacks().swipe.onCenterSwipe()
        if (longPressed) callbacks().onLongPressEnd()
    }
}
