package com.blfun.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FullscreenHeaderActionLayoutTest {
    @Test fun bothSwitchesOnStacksQuickRowUnderInteractionRow() {
        val layout = resolveHeaderActionLayout(showActions = true, showQuickActions = true)
        assertTrue(layout.showInteractionRow)
        assertTrue(layout.showQuickRow)
        // 快捷项逐列落到互动项正下方，因此必须是第二行而不是同一行。
        assertEquals(2, layout.rowCount)
    }

    @Test fun quickRowAloneTakesTheInteractionRow() {
        val layout = resolveHeaderActionLayout(showActions = false, showQuickActions = true)
        assertFalse(layout.showInteractionRow)
        assertTrue(layout.showQuickRow)
        // 只有一行：快捷项占据互动行的位置，顶部高度不增加。
        assertEquals(1, layout.rowCount)
        assertFalse(layout.quickRowIsSeparate)
    }

    @Test fun interactionRowAloneStaysSingleRow() {
        val layout = resolveHeaderActionLayout(showActions = true, showQuickActions = false)
        assertTrue(layout.showInteractionRow)
        assertFalse(layout.showQuickRow)
        assertEquals(1, layout.rowCount)
    }

    @Test fun bothSwitchesOffLeaveOnlyTheMoreButton() {
        val layout = resolveHeaderActionLayout(showActions = false, showQuickActions = false)
        assertFalse(layout.showInteractionRow)
        assertFalse(layout.showQuickRow)
        assertEquals(1, layout.rowCount)
    }

    @Test fun quickActionsFallBackToMorePanelOnlyWhenRowIsHidden() {
        // 顶栏还显示着快捷图标时不再在「更多」面板里重复一份。
        assertFalse(quickActionsNeedMorePanelFallback(showQuickActions = true))
        assertTrue(quickActionsNeedMorePanelFallback(showQuickActions = false))
    }
}
