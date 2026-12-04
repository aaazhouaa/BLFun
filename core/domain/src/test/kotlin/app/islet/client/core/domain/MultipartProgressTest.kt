package app.islet.client.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultipartProgressTest {
    @Test fun partsHaveIndependentKeys() {
        assertNotEquals(playbackProgressKey("BV1", 11), playbackProgressKey("BV1", 12))
        assertEquals("BV1", playbackProgressKey("BV1", 0))
        assertEquals("", playbackProgressKey("", 11))
    }
    @Test fun unknownPartIsNeverWrittenSoItCannotShadowPartProgress() {
        assertEquals("BV1_11", playbackProgressSaveKey("BV1", 11))
        assertEquals(null, playbackProgressSaveKey("BV1", 0))
        assertEquals(null, playbackProgressSaveKey("", 11))
        // 读仍然兼容旧版本写下的 bvid 键。
        assertEquals("BV1", playbackProgressKey("BV1", 0))
    }
    @Test fun resumeStillHonorsEndGuard() {
        assertEquals(12000L, resumePlaybackProgress("12000,60000,1"))
        assertEquals(0L, resumePlaybackProgress("59000,60000,1"))
    }
    @Test fun lastCidKeyDoesNotCollideWithProgressKeys() {
        assertEquals("l_BV1", playbackLastCidKey("BV1"))
        assertNotEquals(playbackProgressKey("BV1", 11), playbackLastCidKey("BV1"))
        assertTrue(playbackLastCidKey("BV1").startsWith("l_"))
    }
    @Test fun lastCidParsingIgnoresMalformedRecords() {
        assertEquals(11L, resumeLastCid("11,1700000000000"))
        assertEquals(0L, resumeLastCid("0,1700000000000"))
        assertEquals(0L, resumeLastCid("broken"))
        assertEquals(0L, resumeLastCid(null))
    }
    @Test fun lastCidEntriesAreTrimmedByTheirOwnTimestamp() {
        val entries = (1..500).associate { "l_BV$it" to "1,$it" }
        assertTrue(playbackLastCidEvictions(entries).isEmpty())
        val keys = playbackLastCidEvictions(entries + ("l_BV501" to "1,501"))
        assertEquals(101, keys.size)
        assertEquals("l_BV1", keys.first())
    }
    @Test fun entryPrefersExplicitCidThenLastCidAndIgnoresThemWhenResumeIsOff() {
        assertEquals(12L, entryPartCid(12L, 11L, resumeEnabled = true))
        assertEquals(11L, entryPartCid(0L, 11L, resumeEnabled = true))
        assertEquals(0L, entryPartCid(0L, 11L, resumeEnabled = false))
        assertEquals(0L, entryPartCid(0L, 0L, resumeEnabled = true))
    }
    @Test fun resumePartKeepsExplicitCidAndFallsBackToDefaultPart() {
        val parts = listOf(11L, 12L)
        assertEquals(12L, validatedPartCid(12L, parts))
        // 显式分 P 已失效（被删/不属于本稿件）时回默认 P，不静默换成别的集数。
        assertEquals(0L, validatedPartCid(99L, parts))
        assertEquals(0L, validatedPartCid(0L, parts))
    }
    @Test fun historySecondsBecomeResumeMsAndHonorTheEndGuard() {
        assertEquals(13_000L, historyResumePositionMs(13, 91))
        // 看完（结尾 5 秒内）从 0 开始；-1 表示官方「已看完」。
        assertEquals(0L, historyResumePositionMs(90, 91))
        assertEquals(0L, historyResumePositionMs(-1, 91))
        assertEquals(0L, historyResumePositionMs(0, 91))
        // 不足 3 秒不值得续播。
        assertEquals(0L, historyResumePositionMs(2, 91))
    }
}
