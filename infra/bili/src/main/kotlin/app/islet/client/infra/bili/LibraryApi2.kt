package app.islet.client.infra.bili

import android.content.Context
import android.net.Uri
import android.text.Html
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream
import kotlin.math.roundToInt
import app.islet.client.core.domain.*
import app.islet.client.core.model.video.*
import app.islet.client.core.model.comment.*
import app.islet.client.core.model.user.*
import app.islet.client.core.model.feed.*
import app.islet.client.core.model.message.*
import app.islet.client.core.model.library.*
import app.islet.client.infra.bili.mapper.*
import app.islet.client.infra.bili.BILI_API as API
import app.islet.client.infra.bili.BILI_APP_API as APP_API
import app.islet.client.infra.bili.BILI_APP_UA as APP_UA
import app.islet.client.infra.bili.BILI_APP as APP
import app.islet.client.infra.bili.BILI_APP_KEY as APP_KEY
import app.islet.client.infra.bili.BILI_APP_SEC as APP_SEC
import app.islet.client.infra.bili.BILI_TV_APP_KEY as TV_APP_KEY
import app.islet.client.infra.bili.BILI_TV_APP_SEC as TV_APP_SEC
import app.islet.client.infra.bili.BILI_APP_HEADERS as APP_HEADERS
import app.islet.client.infra.bili.BILI_PASSPORT as PASSPORT
import app.islet.client.infra.bili.BILI_VC as VC
import app.islet.client.infra.bili.BILI_UA as UA
import app.islet.client.infra.bili.encodeBiliParameter as encode
import app.islet.client.infra.bili.biliMd5 as md5
import app.islet.client.infra.bili.biliImage as image
import app.islet.client.infra.bili.biliAvatar as avatar
import app.islet.client.infra.bili.cleanBiliHtml as cleanHtml
import app.islet.client.infra.bili.biliAidToBvid as aidToBvid
import app.islet.client.infra.bili.parseBiliCountText as parseCountText
import app.islet.client.infra.bili.parseBiliDurationText as parseDurationText
import app.islet.client.infra.bili.biliQualityLabel as qualityLabel

internal suspend fun BiliApiContext.enrichHistoryStats(items: List<HistoryItem>): List<HistoryItem> {
    if (items.isEmpty()) return items
    // 历史条目自身带 videos（总 P 数）时不必再查；只有播放量或总数缺了才补。
    val missing = items.map { it.bvid }.distinct().filter { bvid ->
        cachedVideoStat(bvid) == null ||
            (cachedVideoPartCount(bvid) == 0 && items.none { it.bvid == bvid && it.partCount > 0 })
    }
    if (missing.isNotEmpty()) {
        val limiter = Semaphore(6)
        kotlinx.coroutines.coroutineScope {
            missing.forEach { bvid ->
                launch {
                    limiter.withPermit {
                        cancellableCatching {
                            val root = rawRequest(
                                "/x/web-interface/view",
                                mapOf("bvid" to bvid),
                            )
                            mapLibraryVideoStats(root)?.let { putVideoStat(bvid, it) }
                            mapLibraryVideoPartCount(root).takeIf { it > 0 }?.let { putVideoPartCount(bvid, it) }
                        }
                    }
                }
            }
        }
    }
    return items.map { item ->
        val cached = cachedVideoStat(item.bvid)
        val partCount = maxOf(item.partCount, cachedVideoPartCount(item.bvid))
        when {
            cached == null && partCount <= 0 -> item
            cached == null -> item.copy(partCount = partCount)
            else -> item.copy(
                play = cached.first.toInt(), danmaku = cached.second.toInt(),
                partCount = if (partCount > 0) partCount else item.partCount,
            )
        }
    }
}

/** 稍后再看：/x/v2/history/toview，字段结构与历史记录接近。 */

internal suspend fun BiliApiContext.watchLater(): List<HistoryItem> = withContext(Dispatchers.IO) {
    val data = dataRequest("/x/v2/history/toview", emptyMap())
    mapWatchLater(data)
}

internal suspend fun BiliApiContext.favoriteFolders(): List<FavoriteFolder> = withContext(Dispatchers.IO) {
    val data = dataRequest(
        "/x/v3/fav/folder/created/list-all",
        mapOf("up_mid" to mid.toString()),
    )
    mapFavoriteFolders(data)
}

internal suspend fun BiliApiContext.favoriteVideos(folderId: Long): List<VideoItem> =
    favoriteVideosPage(folderId, 1).first

/**
 * 收藏夹内容分页。
 *
 * `order` 取 mtime / view / pubtime，`type` 取 0 / 2 / 12 / 21，`tid` 恒为 0；
 * 参数含义来自 PiliPlus 的 `userFavFolderDetail`，不要凭字段名猜。
 */
internal suspend fun BiliApiContext.favoriteVideosPage(
    folderId: Long,
    page: Int,
    order: FavoriteSort = FavoriteSort.Recent,
    type: FavoriteContentType = FavoriteContentType.All,
    keyword: String = "",
): Pair<List<VideoItem>, Boolean> =
    withContext(Dispatchers.IO) {
        val data = dataRequest(
            "/x/v3/fav/resource/list",
            buildMap {
                put("media_id", folderId.toString())
                put("pn", page.toString())
                put("ps", "20")
                put("order", order.value)
                put("type", type.value.toString())
                put("tid", "0")
                put("platform", "web")
                // 空关键词不发：保持无搜索时请求与旧版完全一致。
                if (keyword.isNotBlank()) put("keyword", keyword)
            },
        )
        mapFavoriteVideos(data)
    }

/** 收藏夹封面取「最近收藏的第一条」：ps=1 只拉一条，失败或空夹返回空串，由上层保留原封面。 */
internal suspend fun BiliApiContext.latestFolderCover(folderId: Long): String = withContext(Dispatchers.IO) {
    cancellableCatching {
        val data = dataRequest(
            "/x/v3/fav/resource/list",
            mapOf(
                "media_id" to folderId.toString(),
                "pn" to "1",
                "ps" to "1",
                "order" to FavoriteSort.Recent.value,
                "type" to FavoriteContentType.All.value.toString(),
                "tid" to "0",
                "platform" to "web",
            ),
        )
        data.optJSONArray("medias").objects().firstOrNull()?.let { media -> image(media.s("cover"), 420) }
            .orEmpty()
    }.getOrDefault("")
}

internal suspend fun BiliApiContext.relationStat(mid: Long): Pair<Long, Long> = withContext(Dispatchers.IO) {
    val data = dataRequest("/x/relation/stat", mapOf("vmid" to mid.toString()))
    mapRelationStat(data)
}

/** 用户获赞总数（官方空间统计）。 */

internal suspend fun BiliApiContext.followings(): List<FollowedUser> = withContext(Dispatchers.IO) {
    val data = dataRequest(
        "/x/relation/followings",
        mapOf(
            "vmid" to mid.toString(),
            "pn" to "1",
            "ps" to "50",
            "order" to "desc",
            "order_type" to "attention",
        ),
    )
    mapFollowings(data)
}

/** 视频字幕列表：`/x/player/v2` 的 `subtitle.subtitles`（含 AI 字幕）。 */
