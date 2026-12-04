package app.islet.client.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class FormatTest {
    @Test fun countBoundaries() = withDefaults {
        assertEquals("0", formatCount(0))
        assertEquals("-1", formatCount(-1))
        assertEquals("9999", formatCount(9999))
        assertEquals("1.0万", formatCount(10000))
        assertEquals("1.0亿", formatCount(100000000))
        assertEquals("92233720368.5亿", formatCount(Long.MAX_VALUE))
    }

    @Test fun durationBoundaries() = withDefaults {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:-1", formatDuration(-1))
        assertEquals("59:59", formatDuration(3599))
        assertEquals("1:00:00", formatDuration(3600))
        assertEquals("596523:14:07", formatDuration(Int.MAX_VALUE))
    }

    @Test fun datesAcrossYearBoundary() = withDefaults {
        assertEquals("1970-01-01", formatDate(0))
        assertEquals("1969-12-31", formatDate(-1))
        assertEquals("2023-12-31", formatDate(1704067199))
        assertEquals("2024-01-01", formatDate(1704067200))
        assertEquals("1970-01-01 00:00", formatDateTime(0))
        assertEquals("1969-12-31 23:59", formatDateTime(-1))
        assertEquals("2023-12-31 23:59", formatDateTime(1704067199))
        assertEquals("2024-01-01 00:00", formatDateTime(1704067200))
        assertEquals("2100-01-01", formatDate(4102444800))
        assertEquals("2100-01-01 00:00", formatDateTime(4102444800))
    }

    @Test fun commentDateRelativeRules() = withDefaults {
        val nowSec = System.currentTimeMillis() / 1000
        // 刚刚 / 分钟 / 小时：避开分钟刻度舍入导致的偏差
        assertEquals("刚刚", formatCommentDate(nowSec))
        assertEquals("30分钟前", formatCommentDate(nowSec - 30 * 60))
        assertEquals("3小时前", formatCommentDate(nowSec - 3 * 3600))
        // 昨天：取本地昨天正午，不可能落到“N天前”或小时分支
        val yesterdayNoon = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_MONTH, -1)
            set(java.util.Calendar.HOUR_OF_DAY, 12)
            clear(java.util.Calendar.MINUTE); clear(java.util.Calendar.SECOND); clear(java.util.Calendar.MILLISECOND)
        }.timeInMillis / 1000
        assertTrue(formatCommentDate(yesterdayNoon).startsWith("昨天"))
        // 3天前：取今天 00:00 往推 3 天
        val threeDaysAgoMidnight = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            clear(java.util.Calendar.MINUTE); clear(java.util.Calendar.SECOND); clear(java.util.Calendar.MILLISECOND)
            add(java.util.Calendar.DAY_OF_MONTH, -3)
        }.timeInMillis / 1000
        assertEquals("3天前", formatCommentDate(threeDaysAgoMidnight))
        // 跨年：固定时间戳
        assertEquals("2023-12-31", formatCommentDate(1704067199))
        // 今年但超过 3 天：无法用固定时间戳（依赖当前日期），只验证不抛异常且非相对时间格式
        val thisYearOld = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_MONTH, -30)
        }.timeInMillis / 1000
        val old = formatCommentDate(thisYearOld)
        assertTrue(old.matches(Regex("\\d{2}-\\d{2}")))
        // 过期时间戳不应误报相对时间
        assertEquals("1970-01-01", formatCommentDate(0))
    }

    private fun withDefaults(block: () -> Unit) {
        val locale = Locale.getDefault()
        val zone = TimeZone.getDefault()
        try {
            Locale.setDefault(Locale.CHINA)
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            block()
        } finally {
            Locale.setDefault(locale)
            TimeZone.setDefault(zone)
        }
    }
}
