package app.islet.client.core.domain

/**
 * B 站站内链接 → App 内跳转目标。
 *
 * 只覆盖当前 App 能凭 URL 直接打开的页面：视频（BV/av/短链由既有解析处理）、用户空间、直播间。
 * 动态详情页依赖本地 snapshot，无法只凭链接构造，因此不在此列（仍按站外处理）。
 */
sealed interface BiliInternalLink {
    data class Video(val bvid: String) : BiliInternalLink
    data class Space(val mid: Long) : BiliInternalLink
    data class Live(val roomId: Long) : BiliInternalLink
    /** 番剧/影视：`bangumi/play/ss{seasonId}` 或 `bangumi/play/ep{epId}`；没有季号时 seasonId 为 0。 */
    data class Bangumi(val seasonId: Long, val epId: Long) : BiliInternalLink
}

/** 只在 B 站主域名下识别，避免把 `bilibili.com.evil.com` 之类误判成站内。 */
private val biliHostPattern = Regex(
    "(?i)^(?:https?:)?//(?:(?:www|m|space|live|t)\\.)?bilibili\\.com(?:/|$)",
)

private val spaceMidRegex = Regex("(?i)^https?://space\\.bilibili\\.com/(\\d+)")
private val spaceMidAltRegex = Regex("(?i)^https?://(?:www\\.)?bilibili\\.com/space/(\\d+)")
private val liveRoomRegex = Regex("(?i)^https?://live\\.bilibili\\.com/(?:h5/)?(\\d+)")
private val bangumiSsRegex = Regex("(?i)^https?://(?:www\\.)?bilibili\\.com/bangumi/play/ss(\\d+)")
private val bangumiEpRegex = Regex("(?i)^https?://(?:www\\.)?bilibili\\.com/bangumi/play/ep(\\d+)")

/**
 * 把一条 URL 解析成 App 内跳转目标；不是可打开的站内页面时返回 null（调用方改用外部浏览器）。
 *
 * 视频链接复用既有规则：[directVideoBvid] 识别 BV，`av` 号返回 null（还需一次网络换算，
 * 保留原来的外部打开行为，避免在文本渲染层引入异步请求）。
 */
fun biliInternalLink(url: String): BiliInternalLink? {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return null

    // 视频直链（含短链）先交给既有规则；短链需要网络重定向，仍按外部打开处理。
    directVideoBvid(trimmed)?.let { return BiliInternalLink.Video(it) }

    if (!biliHostPattern.containsMatchIn(normalized(trimmed))) return null

    spaceMidRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
        return BiliInternalLink.Space(it)
    }
    spaceMidAltRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
        return BiliInternalLink.Space(it)
    }
    liveRoomRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
        return BiliInternalLink.Live(it)
    }
    // 番剧：ss 直接带季号；ep 只有集号，季号交给详情页解析（seasonId = 0）。
    bangumiSsRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
        return BiliInternalLink.Bangumi(seasonId = it, epId = 0L)
    }
    bangumiEpRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
        return BiliInternalLink.Bangumi(seasonId = 0L, epId = it)
    }
    return null
}

private fun normalized(url: String): String =
    if (url.startsWith("http", ignoreCase = true)) url else "https://$url"