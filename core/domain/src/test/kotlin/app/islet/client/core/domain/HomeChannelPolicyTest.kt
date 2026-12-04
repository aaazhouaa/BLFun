package app.islet.client.core.domain

import org.junit.Assert.*
import org.junit.Test

class HomeChannelPolicyTest {
    @Test fun recommendedCannotBeDisabledAndUnknownKeysAreIgnored() {
        assertEquals(setOf("recommend"), HomeChannelPolicy.normalize(emptySet()))
        assertEquals(setOf("recommend"), HomeChannelPolicy.normalize(setOf("unknown")))
    }
    @Test fun filteringKeepsStableIdentityAndOrder() {
        val visible = HomeChannelPolicy.visible(setOf("cinema", "live"))
        assertEquals(listOf("recommend", "live", "cinema"), visible.map { it.key })
        assertEquals(listOf(0, 1, 4), visible.map { it.ordinal })
    }
    /** 默认顺序里直播在推荐之前，而 ordinal（页面身份）不变。 */
    @Test fun defaultOrderPutsLiveBeforeRecommendWithoutTouchingOrdinals() {
        assertEquals(listOf("live", "recommend", "popular", "bangumi", "cinema"),
            HomeChannelPolicy.defaultOrder)
        // 可见列表仍按枚举序（身份序）输出，不受展示顺序影响。
        assertEquals(listOf("recommend", "live"), HomeChannelPolicy.visible(setOf("recommend", "live")).map { it.key })
        assertEquals(listOf("live", "recommend"),
            HomeChannelPolicy.ordered(setOf("recommend", "live"), HomeChannelPolicy.defaultOrder).map { it.key })
    }
    @Test fun removingCurrentChannelFallsBackToRecommend() {
        assertEquals(0, HomeChannelPolicy.selected(4, setOf("live")))
        assertEquals(4, HomeChannelPolicy.selected(4, setOf("cinema")))
        assertEquals(0, HomeChannelPolicy.selected(99, HomeChannelPolicy.defaults))
    }
}
