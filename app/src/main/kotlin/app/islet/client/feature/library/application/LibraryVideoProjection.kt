package app.islet.client.feature.library.application
import app.islet.client.core.common.formatDuration
import app.islet.client.core.model.library.HistoryItem
import app.islet.client.core.model.video.VideoItem
import app.islet.client.core.model.video.VideoItemExtras
import app.islet.client.core.domain.historyResumePositionMs

/** 历史页分类胶囊：按接口 history.business 归组，未知来源仍按普通视频展示。 */
internal enum class HistoryCategory(val label: String) {
    All("全部"), Video("视频"), Article("专栏"), Live("直播"), Bangumi("番剧"), Cinema("影视"),
}

internal fun HistoryItem.historyCategory(): HistoryCategory = when (business.lowercase()) {
    "article", "opus" -> HistoryCategory.Article
    "live" -> HistoryCategory.Live
    "pgc", "bangumi" -> HistoryCategory.Bangumi
    "cinema", "movie", "film", "tv" -> HistoryCategory.Cinema
    else -> HistoryCategory.Video
}

internal fun HistoryItem.toVideoItem(): VideoItem = VideoItem(
    bvid = bvid, aid = aid, title = title, cover = cover, ownerName = author,
    ownerFace = "", ownerMid = 0, play = play.toLong(), danmaku = danmaku.toLong(),
    duration = duration, pubdate = viewedAt,
    extras = VideoItemExtras(
        cid = cid,
        partLabel = historyPartLabel(),
        historyProgressMs = historyResumePositionMs(progress, duration),
        historyCoverBadge = historyCoverBadge(),
    ),
)

/**
 * 封面角标「P3 · 12:34/45:00」：第几P + 已看到哪里 / 总时长。
 *
 * 直接用接口的 progress / duration：historyResumePositionMs 在起点与「已看完」（progress = -1）
 * 都返回 0，拿它算进度会把看完的记录显示成没看过。
 * 尚未开始看或总时长未知时不给进度段，封面继续显示原来的纯总时长。
 *
 * 历史、稍后再看、收藏、搜索的列表行共用同一套渲染规则：有角标就显示，没有就继续显示纯总时长。
 * 各接口能给的字段不同（收藏与搜索不带进度与分P），这里只负责把拿得到的数据拼好。
 */
internal fun HistoryItem.historyCoverBadge(): String {
    if (duration <= 0) return ""
    // 官方 progress = -1 是「已看完」，按满进度显示，与其它条目保持同一种「进度/总时长」格式。
    val watched = when {
        progress < 0 -> duration
        progress == 0 -> return ""
        // 理论上不会超过总时长，超过时取满，避免出现 45:10/45:00。
        else -> progress.coerceAtMost(duration)
    }
    val progressText = "${formatDuration(watched)}/${formatDuration(duration)}"
    // 只有真的是多 P 才带序号：partCount > 1（已知多 P，含在 P1 时）或 part > 1（当前已是第二 P 及以后）。
    // 单 P（partCount == 1）不再显示别扭的「P1 ·」。
    val multiPart = partCount > 1 || part > 1
    return if (part > 0 && multiPart) "P$part · $progressText" else progressText
}

/**
 * 「P3 · 共 12P」：只显示已知且真的多 P 的稿件；单 P 或字段缺失时不占位置。
 *
 * 接口的 history.page 是 1 起的序号，未知给 0；总 P 数取详情接口的 videos。
 */
internal fun HistoryItem.historyPartLabel(): String = when {
    part <= 0 -> ""
    partCount > 1 -> "P$part · 共 ${partCount}P"
    // 单 P 稿件不必在卡片上多一段「P1」；只有总 P 数未知时才当作多 P 候选显示序号。
    partCount == 1 -> ""
    else -> "P$part"
}
