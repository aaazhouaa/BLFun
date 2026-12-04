package app.islet.client.infra.bili

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * UGC 合集订阅状态。
 *
 * 合集订阅不在详情响应里，只能读一次稿件关系；未登录会返回 -101，由上层决定不显示按钮。
 * 字段 `season_fav` 取自 PiliPlus 的 video_relation 模型（seasonFav）。
 */
internal suspend fun BiliApiContext.seasonFavState(bvid: String, aid: Long): Boolean =
    withContext(Dispatchers.IO) {
        val params = buildMap {
            if (bvid.isNotBlank()) put("bvid", bvid)
            if (aid > 0L) put("aid", aid.toString())
        }
        dataRequest("/x/web-interface/archive/relation", params).optBoolean("season_fav", false)
    }

/**
 * 订阅 / 取消订阅 UGC 合集：`/x/v3/fav/season/fav` 与 `/x/v3/fav/season/unfav`。
 *
 * 走 web 表单，csrf 复用登录态里的 token，和收藏夹的写接口同一套约定。
 */
internal suspend fun BiliApiContext.setSeasonFav(seasonId: Long, fav: Boolean): Unit =
    withContext(Dispatchers.IO) {
        if (seasonId <= 0L) throw BiliException(-400, "缺少合集标识")
        postRequest(
            if (fav) "/x/v3/fav/season/fav" else "/x/v3/fav/season/unfav",
            mapOf(
                "platform" to "web",
                "season_id" to seasonId.toString(),
                "csrf" to csrf,
            ),
        )
        Unit
    }
