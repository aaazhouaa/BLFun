package com.blfun.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class InlineVideoHeightTest {
    @Test
    fun landscapeOrUnknownAspectKeepsSixteenByNine() {
        assertEquals(360f * 9f / 16f, resolveInlineVideoHeightDp(360f, 800f, 16f / 9f), 0.001f)
        assertEquals(360f * 9f / 16f, resolveInlineVideoHeightDp(360f, 800f, null), 0.001f)
        assertEquals(360f * 9f / 16f, resolveInlineVideoHeightDp(360f, 800f, 1f), 0.001f)
    }

    @Test
    fun portraitVideoUsesTallerBlock() {
        // 窄屏：竖屏视频取 max(65% 屏高, 宽度) = 650，不低于宽度。
        assertEquals(650f, resolveInlineVideoHeightDp(360f, 1000f, 9f / 16f), 0.001f)
    }

    @Test
    fun portraitVideoIsCappedAtSixtyFivePercentOfWindow() {
        // 小屏：65% 屏高 = 325 高于宽度 270，取 325，避免顶掉整页。
        assertEquals(325f, resolveInlineVideoHeightDp(270f, 500f, 0.5625f), 0.001f)
    }

    @Test
    fun portraitVideoNeverBelowWidth() {
        // 极小屏：65% 屏高低于宽度时保底取宽度。
        assertEquals(400f, resolveInlineVideoHeightDp(400f, 500f, 0.5625f), 0.001f)
    }

    @Test
    fun zeroWindowHeightFallsBackToTheTallBlock() {
        // 无窗口高度时回退到 4:3（宽度 * 4/3）。
        assertEquals(480f, resolveInlineVideoHeightDp(360f, 0f, 0.5625f), 0.001f)
    }
}
