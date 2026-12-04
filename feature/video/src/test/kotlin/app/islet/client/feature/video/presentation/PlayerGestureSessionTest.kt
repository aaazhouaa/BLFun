package app.islet.client.feature.video.presentation

import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class PlayerGestureSessionTest {
    private fun callbacks(log: MutableList<String>) = GestureCallbacks(
        onTap = { log += "tap" }, onMultiTap = { zone, count -> log += "multi:$zone:$count" },
        onLongPressStart = { log += "long" }, onLongPressEnd = { log += "long-end" },
        onDragStart = { left, horizontal, allowed -> log += "start:$left:$horizontal:$allowed" },
        onDrag = { _, dy -> log += "vertical:$dy" }, onHorizontalDrag = { log += "horizontal:$it" },
        onDragEnd = { log += "end" }, ignoreDown = { _, _ -> false },
        swipe = GestureSwipeCallbacks(
            centerSwipeEnabled = true, onCenterSwipe = { log += "center" },
            boostSwipeEnabled = true, onBoostSwipe = { log += "boost:$it" },
        ),
    )

    @Test fun danmakuSingleTapConfirmsInsteadOfTogglingControls() = runBlocking {
        val log = mutableListOf<String>()
        val taps = PlayerTapStateHolder()
        val cb = callbacks(log).copy(captureDanmaku = {
            PlayerDanmakuPress({ log += "danmaku" }, { log += "release" })
        })
        val gesture = PlayerGestureSession(Offset.Zero, { 200f }, { 10f }, false, false, true,
            PlayerTapZone.Center, this, taps, { cb }, { 10000L })
        val job = gesture.startLongPress()
        gesture.released(); job.cancel(); gesture.finish(70f)
        taps.pending!!.join()
        assertEquals(listOf("danmaku"), log)
    }

    @Test fun dragReleasesDanmakuWithoutOpeningMenu() = runBlocking {
        val log = mutableListOf<String>()
        val cb = callbacks(log).copy(captureDanmaku = {
            PlayerDanmakuPress({ log += "danmaku" }, { log += "release" })
        })
        val gesture = PlayerGestureSession(Offset.Zero, { 200f }, { 10f }, false, false, true,
            PlayerTapZone.Center, this, PlayerTapStateHolder(), { cb })
        val job = gesture.startLongPress()
        gesture.move(Offset(20f, 0f)) {}
        gesture.released(); job.cancel(); gesture.finish(70f)
        assertEquals(1, log.count { it == "release" })
        assertFalse(log.contains("danmaku"))
    }

    @Test fun horizontalDragUsesCurrentCallbackAndLiveWidth() = runBlocking {
        val log = mutableListOf<String>()
        var width = 200f
        var current = callbacks(log)
        val gesture = PlayerGestureSession(Offset.Zero, { width }, { 10f }, true, true, false,
            PlayerTapZone.Left, this, PlayerTapStateHolder(), { current })
        val job = gesture.startLongPress()
        var consumed = 0
        gesture.move(Offset(10f, 0f)) { consumed++ }
        assertTrue(log.isEmpty())
        current = current.copy(onHorizontalDrag = { log += "latest:$it" })
        width = 400f
        gesture.move(Offset(20f, 0f)) { consumed++ }
        job.cancel()
        gesture.finish(70f)
        assertEquals(listOf("start:true:true:true", "latest:0.05", "end"), log)
        assertEquals(1, consumed)
    }

    @Test fun centerSwipeRequiresStrictThresholdAndDoesNotBeginVerticalDrag() = runBlocking {
        val log = mutableListOf<String>()
        fun session() = PlayerGestureSession(Offset.Zero, { 200f }, { 10f }, false, false, true,
            PlayerTapZone.Center, this, PlayerTapStateHolder(), { callbacks(log) })
        val first = session()
        val firstJob = first.startLongPress()
        first.move(Offset(0f, 70f)) {}
        firstJob.cancel(); first.finish(70f)
        assertTrue(log.isEmpty())
        val second = session()
        val secondJob = second.startLongPress()
        second.move(Offset(0f, -71f)) {}
        secondJob.cancel(); second.finish(70f)
        assertEquals(listOf("center"), log)
    }

    @Test fun secondShortReleaseCancelsPendingSingleTap() = runBlocking {
        val log = mutableListOf<String>()
        val taps = PlayerTapStateHolder()
        var time = 10000L
        fun session() = PlayerGestureSession(Offset.Zero, { 200f }, { 10f }, false, false, true,
            PlayerTapZone.Center, this, taps, { callbacks(log) }, { time })
        val first = session()
        val firstJob = first.startLongPress()
        time += 50; first.released(); firstJob.cancel(); first.finish(70f)
        time += 50
        val second = session()
        val secondJob = second.startLongPress()
        time += 50; second.released(); secondJob.cancel(); second.finish(70f)
        assertEquals(listOf("multi:Center:2"), log)
        assertNull(taps.pending)
    }
    @Test fun longPressConsumesMovementWithoutEnteringDragAndEndsOnce() = runBlocking {
        val log = mutableListOf<String>()
        val started = CompletableDeferred<Unit>()
        var current = callbacks(log).copy(onLongPressStart = { log += "long"; started.complete(Unit) })
        val gesture = PlayerGestureSession(Offset.Zero, { 200f }, { 10f }, true, true, false,
            PlayerTapZone.Left, this, PlayerTapStateHolder(), { current })
        val job = gesture.startLongPress()
        withTimeout(5000) { started.await() }
        var consumed = 0
        gesture.move(Offset(40f, 50f)) { consumed++ }
        current = current.copy(swipe = current.swipe.copy(boostSwipeEnabled = false))
        gesture.move(Offset(60f, 100f)) { consumed++ }
        gesture.released()
        job.cancel(); gesture.finish(70f)
        assertEquals(listOf("long", "boost:0.2", "long-end"), log)
        assertEquals(2, consumed)
    }

    @Test fun consecutiveSideTapsExtendTheBurst() = runBlocking {
        val log = mutableListOf<String>()
        val taps = PlayerTapStateHolder()
        var time = 10000L
        fun session(zone: PlayerTapZone) = PlayerGestureSession(
            Offset.Zero, { 300f }, { 10f }, zone == PlayerTapZone.Left, false,
            zone == PlayerTapZone.Center, zone, this, taps, { callbacks(log) }, { time },
        )
        fun tap(zone: PlayerTapZone) {
            time += 50
            val gesture = session(zone)
            val job = gesture.startLongPress()
            gesture.released()
            job.cancel()
            gesture.finish(70f)
        }
        tap(PlayerTapZone.Left)
        tap(PlayerTapZone.Left)
        tap(PlayerTapZone.Left)
        assertEquals(listOf("multi:Left:2", "multi:Left:3"), log)
    }

    @Test fun tapZoneIsTheOuterThirtyPercent() {
        assertEquals(PlayerTapZone.Left, playerTapZone(299f, 1000f))
        assertEquals(PlayerTapZone.Center, playerTapZone(300f, 1000f))
        assertEquals(PlayerTapZone.Center, playerTapZone(700f, 1000f))
        assertEquals(PlayerTapZone.Right, playerTapZone(701f, 1000f))
    }

    @Test fun leftZoneRewindsAndRightZoneSeeksForward() {
        assertFalse(PlayerTapZone.Left.seeksForward())
        assertTrue(PlayerTapZone.Right.seeksForward())
    }

    @Test fun tapSeekAccumulatesTenSecondsPerTapAndClamps() {
        assertEquals(20_000L, tapSeekTargetMs(10_000L, 60_000L, true, 2))
        assertEquals(30_000L, tapSeekTargetMs(10_000L, 60_000L, true, 3))
        assertEquals(0L, tapSeekTargetMs(5_000L, 60_000L, false, 2))
        assertEquals(60_000L, tapSeekTargetMs(55_000L, 60_000L, true, 2))
    }

    @Test fun tapSeekStartsFromEndingWhenPositionReadsBackZero() {
        // 刚快进到片尾，播放器把 position 读回 0：下一串连击仍然从片尾算，不能回到片头。
        assertEquals(
            60_000L,
            tapSeekStartMs(0L, 60_000L, ended = false, lastTargetMs = 60_000L,
                nowMs = 10_500L, lastReachedEndAtMs = 10_000L),
        )
        // 播完（ended）和位置就是片尾时也一样。
        assertEquals(60_000L, tapSeekStartMs(59_000L, 60_000L, true, 0L, 10_000L, 0L))
        assertEquals(60_000L, tapSeekStartMs(60_000L, 60_000L, false, 0L, 10_000L, 0L))
    }

    @Test fun tapSeekUsesPlaybackPositionOutsideTheEndingGrace() {
        // 片尾之后过了宽限期（用户可能自己拖回中间）：按真实位置算。
        assertEquals(
            20_000L,
            tapSeekStartMs(20_000L, 60_000L, ended = false, lastTargetMs = 60_000L,
                nowMs = 12_000L, lastReachedEndAtMs = 10_000L),
        )
        // 从没到过片尾：正常累加。
        assertEquals(
            30_000L,
            tapSeekStartMs(30_000L, 60_000L, ended = false, lastTargetMs = 20_000L,
                nowMs = 10_200L, lastReachedEndAtMs = 0L),
        )
    }
}
