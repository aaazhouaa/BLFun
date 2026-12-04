package app.islet.client.feature.video.presentation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeekCancelPolicyTest {
    private val enter = 150f
    private val exit = 126f

    @Test fun belowThresholdKeepsSeek() {
        assertFalse(seekCancelArmed(upDyPx = 0f, enterPx = enter, exitPx = exit, wasArmed = false))
        assertFalse(seekCancelArmed(upDyPx = 149f, enterPx = enter, exitPx = exit, wasArmed = false))
    }

    @Test fun crossingThresholdArmsCancel() {
        assertTrue(seekCancelArmed(upDyPx = 150f, enterPx = enter, exitPx = exit, wasArmed = false))
        assertTrue(seekCancelArmed(upDyPx = 400f, enterPx = enter, exitPx = exit, wasArmed = false))
    }

    /** 回差区间内保持取消：挡住手指停在阈值线上的抖动。 */
    @Test fun hysteresisKeepsArmedInsideBand() {
        assertTrue(seekCancelArmed(upDyPx = 140f, enterPx = enter, exitPx = exit, wasArmed = true))
        assertTrue(seekCancelArmed(upDyPx = 127f, enterPx = enter, exitPx = exit, wasArmed = true))
    }

    @Test fun fallingBackReleasesCancel() {
        assertFalse(seekCancelArmed(upDyPx = 126f, enterPx = enter, exitPx = exit, wasArmed = true))
        assertFalse(seekCancelArmed(upDyPx = 0f, enterPx = enter, exitPx = exit, wasArmed = true))
        assertFalse(seekCancelArmed(upDyPx = -40f, enterPx = enter, exitPx = exit, wasArmed = true))
    }

    /** 下滑（值为负）永远不算上滑取消。 */
    @Test fun downwardDragNeverCancels() {
        assertFalse(seekCancelArmed(upDyPx = -300f, enterPx = enter, exitPx = exit, wasArmed = false))
    }

    /** 解除后重新越线要再次进入取消态，以便重复触发触感。 */
    @Test fun reCrossingAfterReleaseArmsAgain() {
        var armed = seekCancelArmed(upDyPx = 200f, enterPx = enter, exitPx = exit, wasArmed = false)
        assertTrue(armed)
        armed = seekCancelArmed(upDyPx = 100f, enterPx = enter, exitPx = exit, wasArmed = armed)
        assertFalse(armed)
        armed = seekCancelArmed(upDyPx = 200f, enterPx = enter, exitPx = exit, wasArmed = armed)
        assertTrue(armed)
    }
}
