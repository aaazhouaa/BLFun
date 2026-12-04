package app.islet.client.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BiliInternalLinkTest {
    @Test
    fun videoLinksMapToVideo() {
        assertEquals(
            BiliInternalLink.Video("BV1orW46aEba"),
            biliInternalLink("https://www.bilibili.com/video/BV1orW46aEba?p=2"),
        )
        assertEquals(
            BiliInternalLink.Video("BV1orW46aEba"),
            biliInternalLink("BV1orW46aEba"),
        )
    }

    @Test
    fun spaceLinksMapToSpace() {
        assertEquals(BiliInternalLink.Space(123456L), biliInternalLink("https://space.bilibili.com/123456"))
        assertEquals(BiliInternalLink.Space(123456L), biliInternalLink("https://space.bilibili.com/123456?tab=video"))
        assertEquals(BiliInternalLink.Space(123456L), biliInternalLink("https://www.bilibili.com/space/123456"))
    }

    @Test
    fun liveLinksMapToLive() {
        assertEquals(BiliInternalLink.Live(7777L), biliInternalLink("https://live.bilibili.com/7777"))
        assertEquals(BiliInternalLink.Live(7777L), biliInternalLink("https://live.bilibili.com/h5/7777?broadcast_type=0"))
    }

    @Test
    fun bangumiLinksMapToBangumi() {
        assertEquals(
            BiliInternalLink.Bangumi(seasonId = 6262L, epId = 0L),
            biliInternalLink("https://www.bilibili.com/bangumi/play/ss6262?comment_type=auto"),
        )
        assertEquals(
            BiliInternalLink.Bangumi(seasonId = 0L, epId = 12345L),
            biliInternalLink("https://www.bilibili.com/bangumi/play/ep12345"),
        )
    }

    @Test
    fun externalLinksStayExternal() {
        assertNull(biliInternalLink("https://example.com/whatever"))
        assertNull(biliInternalLink("https://github.com/bggRGjQaUbCoE/PiliPlus"))
        // 仿冒域名不能因为包含 bilibili 就被当成站内。
        assertNull(biliInternalLink("https://bilibili.com.evil.com/123"))
    }
}