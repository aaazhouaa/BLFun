package app.islet.client.feature.library.application
import app.islet.client.core.model.library.HistoryItem
import org.junit.Assert.*
import org.junit.Test

class LibraryPresentationPoliciesTest {
    @Test fun searchDraftDoesNotCommitUntilSubmitAndSubmitReturnsUntrimmedText() {
        val h=LibrarySearchStateHolder(); h.changeDraft("  CAT  ")
        assertFalse(h.state.value.committed); assertEquals("  CAT  ",h.submit()); assertTrue(h.state.value.committed)
        h.changeDraft("dog"); assertFalse(h.state.value.submitted)
        h.clearInput(); assertEquals(LibrarySearchState(),h.state.value)
    }
    @Test fun historySelectionAndClearKeepOriginalSubmittedFlagRules() {
        val h=LibrarySearchStateHolder(); assertEquals("cat",h.chooseHistory("cat"))
        assertTrue(h.state.value.committed); h.clearHistoryDraft()
        assertTrue(h.state.value.submitted); assertFalse(h.state.value.committed)
        h.chooseHistory(" "); assertFalse(h.state.value.committed); assertNull(h.submit())
    }
    @Test fun historyProjectionRetainsOriginalQueueDefaultsAndCounts() {
        val history=HistoryItem(bvid="BV1",title="title",cover="cover",author="UP",viewedAt=456,progress=9,duration=100,play=42,danmaku=7,aid=123,cid=345)
        val video=history.toVideoItem()
        assertEquals("BV1",video.bvid); assertEquals(123L,video.aid); assertEquals("UP",video.ownerName)
        assertEquals("",video.ownerFace); assertEquals(0L,video.ownerMid)
        assertEquals(42L,video.play); assertEquals(7L,video.danmaku); assertEquals(100,video.duration); assertEquals(456L,video.pubdate)
        assertEquals(345L, video.cid)
        // 单 P / 未知分 P 不带标签，避免每张历史卡片都多一段无用文字。
        assertEquals("", video.partLabel)
    }
    @Test fun multipartHistoryShowsWhichPartAndTheTotal() {
        val single = HistoryItem("BV1", "t", "", "UP", 1, 0, 100, aid = 1, cid = 11, part = 1, partCount = 1)
        // 单 P 稿件不显示「P1」，避免每张卡片多一段无意义文字。
        assertEquals("", single.historyPartLabel())
        val third = single.copy(part = 3, partCount = 12)
        assertEquals("P3 · 共 12P", third.historyPartLabel())
        assertEquals("P3 · 共 12P", third.toVideoItem().partLabel)
        // 总 P 数取不到时仍能告诉用户是哪一 P。
        assertEquals("P3", third.copy(partCount = 0).historyPartLabel())
        assertEquals("", single.copy(part = 0, partCount = 12).historyPartLabel())
    }
}
