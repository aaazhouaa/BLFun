package app.islet.client.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRestartPolicyTest {
    @Test fun endedPlaybackRestartsFromStart() {
        assertEquals(0L, playbackRestartPositionMs(ended = true))
    }

    @Test fun playingOrPausedKeepCurrentPosition() {
        assertNull(playbackRestartPositionMs(ended = false))
    }

    @Test fun endedPlaybackIsNotTreatedAsPlaying() {
        // 播完后 playWhenReady 仍是 true，但不能据此判成“正在播”，否则按播放会变成暂停。
        assertFalse(playbackIntentIsPlaying(ended = true, playWhenReady = true))
    }

    @Test fun playingAndPausedFollowPlayWhenReady() {
        assertTrue(playbackIntentIsPlaying(ended = false, playWhenReady = true))
        assertFalse(playbackIntentIsPlaying(ended = false, playWhenReady = false))
    }

    @Test fun pendingResumeIsCancelledAfterPlaybackEnded() {
        // 登记续播后视频在后台播完：回前台执行 play() 会命中「回到起点重看」分支，
        // 从 0 自动重播，所以 Ended 时必须撤销续播。
        assertFalse(shouldExecutePendingResume(ended = true))
    }

    @Test fun pendingResumeSurvivesWhenNotEnded() {
        // 正常退后台（还在播或已暂停）回前台仍要续播。
        assertTrue(shouldExecutePendingResume(ended = false))
    }
}
