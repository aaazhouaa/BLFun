package com.blfun.feature.library.application

import com.blfun.core.model.library.HistoryItem
import com.blfun.core.model.video.VideoItem
import com.blfun.core.model.video.VideoItemExtras
import com.blfun.core.domain.historyResumePositionMs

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
    ),
)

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
