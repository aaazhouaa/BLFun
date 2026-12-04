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

internal class BiliApiContext(
    context: Context,
    internal val debug: Boolean,
    internal val log: (String, String) -> Unit,
    internal val cdnResolver: (String) -> CdnService,
) {
    internal val appContext: Context = context.applicationContext
    val cookieJar = BiliCookieJar(context)

    internal val client = HttpClients.base.newBuilder()
        .cookieJar(cookieJar)
        .build()

    val webSocketClient = HttpClients.base.newBuilder().cookieJar(cookieJar).build()

    internal val http = app.islet.client.infra.bili.BiliHttpClient(
        client = client,
        debug = debug,
        log = log,
    )

    internal val imHttp = BiliHttpClient(
        client = app.islet.client.infra.bili.message.imTransportClient(client),
        debug = debug,
        log = log,
    )

    internal val buvidMutex = Mutex()
    internal val wbiSigner = app.islet.client.infra.bili.WbiSigner(
        loadKeys = {
            val root = rawRequest("/x/web-interface/nav", emptyMap())
            root.optJSONObject("data")?.optJSONObject("wbi_img")?.let { wbi ->
                wbi.s("img_url").substringAfterLast('/').substringBefore('.') to
                    wbi.s("sub_url").substringAfterLast('/').substringBefore('.')
            }
        },
        encode = ::encode,
    )
    internal val appSigner = app.islet.client.infra.bili.AppRequestSigner(::encode)

    internal val requests by lazy {
        app.islet.client.infra.bili.BiliRequestGateway(
            http = http,
            beforeRequest = { ensureBuvid() },
            signQuery = wbiSigner::signQuery,
            refreshSigningKeys = { wbiSigner.forceRefresh() },
            encode = ::encode,
            debug = debug,
            apiBase = API,
            passportBase = PASSPORT,
            defaultUserAgent = UA,
        )
    }

    /** 消息会话昵称/头像后台补全：不阻塞首屏列表。 */
    internal val backgroundScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + Dispatchers.IO,
    )
    /** 历史记录补播放量/弹幕数的缓存：bvid -> (play, danmaku)，最多 300 条。 */
    internal val videoStatCache = object : LinkedHashMap<String, Pair<Long, Long>>(300, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, Pair<Long, Long>>?,
        ): Boolean = size > 300
    }

    /** 历史记录聚合要显示「共几 P」：bvid -> videos 总数，与上面同一份缓存生命周期。 */
    internal val videoPartCountCache = object : LinkedHashMap<String, Int>(300, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, Int>?,
        ): Boolean = size > 300
    }

    internal fun cachedVideoPartCount(bvid: String): Int =
        synchronized(videoPartCountCache) { videoPartCountCache[bvid] ?: 0 }

    internal fun putVideoPartCount(bvid: String, count: Int) {
        synchronized(videoPartCountCache) { videoPartCountCache[bvid] = count }
    }

    internal fun cachedVideoStat(bvid: String): Pair<Long, Long>? =
        synchronized(videoStatCache) { videoStatCache[bvid] }

    internal fun putVideoStat(bvid: String, stat: Pair<Long, Long>) {
        synchronized(videoStatCache) { videoStatCache[bvid] = stat }
    }

    /** 消息卡片补封面 / UP 主用的小缓存：bvid -> (封面, UP 主 mid)。 */

    internal val messageVideoCache =
        object : LinkedHashMap<String, MessageVideoBrief>(64, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, MessageVideoBrief>?,
            ): Boolean = size > 64
        }

    /** buvid 获取失败后的冷却时间，避免每个请求都重新卡在一次失败请求上。 */
    @Volatile
    internal var buvidRetryAt = 0L

    val isLoggedIn: Boolean get() = cookieJar.hasSession
    val mid: Long get() = cookieJar.mid
    val csrf: String get() = cookieJar.csrf

    internal fun cdnServiceById(id: String) = cdnResolver(id)
    internal val messageUsers = MessageUserCache()
    internal val sponsorSegments = SponsorSegmentCache()

    /**
     * 分段弹幕缓存：cid + 段号 -> 该段已解析的弹幕。
     *
     * 只保留最近 12 段（约一支两小时视频的大半），和 BiliPai 的缓存策略一致；
     * 来回拖动进度条时不会重复下载同一段。
     */
    internal val danmakuSegmentCache = DanmakuSegmentCache()
}

/** cid+段号 的分段弹幕 LRU。 */
internal class DanmakuSegmentCache : LinkedHashMap<Pair<Long, Int>, List<DanmakuItem>>(16, 0.75f, true) {
    override fun removeEldestEntry(
        eldest: MutableMap.MutableEntry<Pair<Long, Int>, List<DanmakuItem>>?,
    ): Boolean = size > 12

    @Synchronized
    fun get(cid: Long, index: Int): List<DanmakuItem>? = this[cid to index]

    @Synchronized
    fun put(cid: Long, index: Int, items: List<DanmakuItem>) {
        this[cid to index] = items
    }
}

internal data class MessageVideoBrief(val cover: String, val ownerMid: Long, val bvid: String = "")
