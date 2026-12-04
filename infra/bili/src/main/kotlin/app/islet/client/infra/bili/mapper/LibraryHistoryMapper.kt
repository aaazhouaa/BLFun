package app.islet.client.infra.bili.mapper

import app.islet.client.core.model.video.*
import app.islet.client.core.model.library.*
import app.islet.client.core.model.user.*
import app.islet.client.core.domain.relationNextPage
import app.islet.client.core.domain.resolveCloudResumePositionMs
import app.islet.client.infra.bili.biliImage as image
import app.islet.client.infra.bili.biliAvatar as avatar
import app.islet.client.infra.bili.parseBiliDurationText as parseDurationText
import org.json.JSONObject

internal fun mapHistoryPage(data: JSONObject): HistoryPage {
    val items = data.optJSONArray("list").objects().mapNotNull { item ->
        val history = item.optJSONObject("history") ?: return@mapNotNull null
        val bvid = history.s("bvid")
        if (bvid.isBlank()) return@mapNotNull null
        // 历史条目里 videos 有两种形态：整数（总 P 数）与含 view/danmaku 的对象，两种都要兼容。
        val stat = item.optJSONObject("stat") ?: item.optJSONObject("videos")
        HistoryItem(
            bvid = bvid,
            title = item.s("title"),
            cover = image(item.s("cover"), 420),
            author = item.s("author_name"),
            viewedAt = item.l("view_at"),
            progress = item.optInt("progress", 0),
            duration = item.optInt("duration", 0),
            play = stat?.optInt("view", 0) ?: 0,
            danmaku = stat?.optInt("danmaku", 0) ?: 0,
            aid = history.l("oid"),
            cid = history.l("cid").coerceAtLeast(0L),
            business = history.s("business"),
            part = history.optInt("page", 0).coerceAtLeast(0),
            // 整数形态的 videos 才是总 P 数；对象形态此处取不到整数，交给 enrichHistoryStats 的 /view 兜底。
            partCount = item.optInt("videos", 0).coerceAtLeast(0),
        )
    }
    val cursor = data.optJSONObject("cursor")
    val cursorHasMore = cursor?.optBoolean("has_more", false) == true ||
        cursor?.optInt("has_more", 0) == 1 ||
        data.optBoolean("has_more", false)
    return HistoryPage(
        items = items,
        max = cursor?.l("max") ?: 0L,
        viewAt = cursor?.l("view_at") ?: items.lastOrNull()?.viewedAt ?: 0L,
        business = cursor?.s("business").orEmpty(),
        hasMore = cursorHasMore || items.size >= 30,
    )
}

internal fun describeHistoryCursor(data: JSONObject): String {
    val cursor = data.optJSONObject("cursor")
    return "cursorMax=${cursor?.l("max")} cursorViewAt=${cursor?.l("view_at")} " +
        "cursorHasMore=${cursor?.opt("has_more")}"
}

internal fun mapLibraryVideoStats(root: JSONObject): Pair<Long, Long>? {
    val stat = root.optJSONObject("data")?.optJSONObject("stat") ?: return null
    return stat.l("view") to stat.l("danmaku")
}

/** 稿件分 P 总数：/x/web-interface/view 的 data.videos。 */
internal fun mapLibraryVideoPartCount(root: JSONObject): Int =
    root.optJSONObject("data")?.optInt("videos", 0)?.coerceAtLeast(0) ?: 0

internal fun mapWatchLater(data: JSONObject): List<HistoryItem> =
    data.optJSONArray("list").objects().mapNotNull { item ->
        val bvid = item.s("bvid")
        if (bvid.isBlank()) return@mapNotNull null
        val stat = item.optJSONObject("stat")
        HistoryItem(
            bvid = bvid,
            title = item.s("title"),
            cover = image(item.s("pic"), 420),
            author = item.optJSONObject("owner")?.s("name").orEmpty(),
            viewedAt = item.l("add_at"),
            progress = item.optInt("progress", 0),
            duration = item.optInt("duration", 0),
            play = stat?.optInt("view", 0) ?: 0,
            danmaku = stat?.optInt("danmaku", 0) ?: 0,
            aid = item.l("aid"),
            cid = item.l("cid").coerceAtLeast(0L),
        )
    }

internal fun mapCloudResumePositionMs(data: JSONObject, cid: Long, durationSec: Int): Long =
    resolveCloudResumePositionMs(data.l("last_play_cid"), cid, data.l("last_play_time"), durationSec)
