package app.islet.client.core.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 播放量/粉丝数一类的紧凑数字：1.2万 / 3.4亿（数字与单位之间不加空格）。 */
fun formatCount(value: Long): String = when {
    value >= 100_000_000 -> oneDecimal(value / 100_000_000.0, "亿")
    value >= 10_000 -> oneDecimal(value / 10_000.0, "万")
    else -> value.toString()
}

// 列表滚动时每张卡片都要格式化两次；String.format 会新建 Formatter 并解析格式串，
// 这里用整数运算手写，结果与 "%.1f" 一致（含 92233720368.5 亿这种边界）。
private fun oneDecimal(value: Double, unit: String): String {
    val scaled = kotlin.math.round(value * 10).toLong()
    return "${scaled / 10}.${scaled % 10}$unit"
}

/** 视频时长：mm:ss 或 h:mm:ss。 */
fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "$h:${twoDigits(m)}:${twoDigits(s)}" else "$m:${twoDigits(s)}"
}

private fun twoDigits(value: Int): String = if (value in 0..9) "0$value" else value.toString()

// SimpleDateFormat 不是线程安全的，按线程缓存一份，避免每条记录都新建。
private val dateFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
}
private val dateTimeFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
}

/** 秒级时间戳 → 评论区日期：参考 PiliPlus DateFormatUtils.dateFormat 的相对时间规则。
 *  <1分钟 刚刚；<60分钟 N分钟前；<24小时 N小时前；昨天 昨天 HH:mm；
 *  <4天 N天前；今年 MM-dd；跨年 yyyy-MM-dd。 */
fun formatCommentDate(epochSeconds: Long): String {
    val now = java.util.Calendar.getInstance()
    val date = (java.util.Calendar.getInstance()).apply { timeInMillis = epochSeconds * 1000 }
    val diffMinutes = (now.timeInMillis - date.timeInMillis) / 60_000
    if (diffMinutes < 1) return "刚刚"
    if (diffMinutes < 60) return "${diffMinutes}分钟前"
    val diffHours = (now.timeInMillis - date.timeInMillis) / 3_600_000
    if (diffHours < 24) return "${diffHours}小时前"
    val today = java.util.Calendar.getInstance().apply {
        clear(); set(now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH))
    }
    val dateDay = java.util.Calendar.getInstance().apply {
        clear(); set(date.get(java.util.Calendar.YEAR), date.get(java.util.Calendar.MONTH), date.get(java.util.Calendar.DAY_OF_MONTH))
    }
    val dayDiff = ((today.timeInMillis - dateDay.timeInMillis) / 86_400_000).toInt()
    if (dayDiff == 1) return "昨天 ${twoDigits(date.get(java.util.Calendar.HOUR_OF_DAY))}:${twoDigits(date.get(java.util.Calendar.MINUTE))}"
    if (dayDiff in 2..3) return "${dayDiff}天前"
    val isCurrentYear = date.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)
    val formatter = if (isCurrentYear) {
        SimpleDateFormat("MM-dd", Locale.CHINA)
    } else {
        SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    }
    return formatter.format(date.time)
}

/** 秒级时间戳 → yyyy-MM-dd。 */
fun formatDate(epochSeconds: Long): String =
    dateFormatter.get()!!.format(Date(epochSeconds * 1000))

/** 秒级时间戳 → yyyy-MM-dd HH:mm（详情页显示具体发布时间）。 */
fun formatDateTime(epochSeconds: Long): String =
    dateTimeFormatter.get()!!.format(Date(epochSeconds * 1000))
