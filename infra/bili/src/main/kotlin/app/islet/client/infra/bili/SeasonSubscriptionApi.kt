package app.islet.client.infra.bili

import app.islet.client.core.model.video.SubscribedSeason
import app.islet.client.core.model.video.VideoItem
import app.islet.client.infra.bili.mapper.l
import app.islet.client.infra.bili.mapper.objects
import app.islet.client.infra.bili.mapper.s
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 「我的订阅」合集列表。参数与 PiliPlus 的 `UserHttp.userSubFolder` 一致：
 * `up_mid` + `pn` + `ps` + `platform=web`。
 *
 * `has_more` 缺失时按 PiliPlus 的做法用「本页条数是否达到 ps」推断，
 * 老版本接口返回里确实有这个字段，缺省只是容错。
 */
internal suspend fun BiliApiContext.subscribedSeasons(mid: Long, page: Int, pageSize: Int = 20): Pair<List<SubscribedSeason>, Boolean> =
    withContext(Dispatchers.IO) {
        if (mid <= 0L) throw BiliException(-101, "请先登录")
        val data = dataRequest(
            "/x/v3/fav/folder/collected/list",
            mapOf(
                "up_mid" to mid.toString(),
                "pn" to page.coerceAtLeast(1).toString(),
                "ps" to pageSize.toString(),
                "platform" to "web",
            ),
        )
        val raw = data.optJSONArray("list").objects()
        // 接口会把普通收藏夹（type=11）与合集订阅（type=21）混在同一页里，这里只留合集。
        val seasons = raw.filter { (it.optInt("type", 21)) == 21 }.mapNotNull(::mapSubscribedSeason)
        val hasMore = if (data.has("has_more")) {
            data.optBoolean("has_more", false)
        } else {
            raw.size >= pageSize
        }
        seasons to hasMore
    }

/**
 * 订阅合集内的视频分页。PiliPlus 的 `FavHttp.favSeasonList` 只传 `season_id` / `ps` / `pn`；
 * 这里额外带自己的 mid，Web 端要求带 `mid` 才按当前账号的正常状态返回。
 */
internal suspend fun BiliApiContext.subscribedSeasonVideos(seasonId: Long, page: Int, pageSize: Int = 20): List<VideoItem> =
    withContext(Dispatchers.IO) {
        if (seasonId <= 0L) throw BiliException(-400, "缺少合集标识")
        val params = buildMap {
            put("season_id", seasonId.toString())
            put("pn", page.coerceAtLeast(1).toString())
            put("ps", pageSize.toString())
            put("platform", "web")
            mid.takeIf { it > 0L }?.let { put("mid", it.toString()) }
        }
        val data = dataRequest("/x/space/fav/season/list", params)
        data.optJSONArray("medias").objects().mapNotNull(::mapSubscribedSeasonVideo)
    }

/** 合集条目：`id` 就是 season_id，`media_count` 是总集数，`upper` 是合集创建者。 */
private fun mapSubscribedSeason(item: JSONObject): SubscribedSeason? {
    val seasonId = item.l("id")
    if (seasonId <= 0L) return null
    val upper = item.optJSONObject("upper")
    return SubscribedSeason(
        seasonId = seasonId,
        title = item.s("title"),
        cover = biliImage(item.s("cover"), 420),
        count = item.optInt("media_count", 0),
        upperName = upper?.s("name").orEmpty(),
        upperMid = upper?.l("mid") ?: 0L,
    )
}

/** 合集内视频：`id` 是 aid，`bv_id` 才是 bvid；`cnt_info` 里的字段与收藏夹同款。 */
private fun mapSubscribedSeasonVideo(item: JSONObject): VideoItem? {
    val bvid = item.s("bv_id").ifBlank { item.s("bvid") }
    if (bvid.isBlank()) return null
    val cnt = item.optJSONObject("cnt_info")
    return VideoItem(
        bvid = bvid,
        aid = item.l("id"),
        title = item.s("title"),
        cover = biliImage(item.s("cover"), 420),
        ownerName = "",
        ownerFace = "",
        ownerMid = 0L,
        play = cnt?.l("play") ?: 0L,
        danmaku = cnt?.l("danmaku") ?: 0L,
        duration = item.optInt("duration", 0),
        pubdate = item.l("pubtime"),
    )
}
