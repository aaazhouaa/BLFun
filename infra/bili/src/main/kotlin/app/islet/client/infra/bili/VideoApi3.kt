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

/** 给 CDN 设置测速用一个固定公开视频流。 */

internal suspend fun BiliApiContext.cdnSampleUrl(): String? = withContext(Dispatchers.IO) {
    val data = cancellableCatching {
        dataRequest(
            "/x/player/playurl",
            mapOf(
                "bvid" to "BV1fK4y1t7hj",
                "cid" to "196018899",
                "qn" to "80",
                "fnval" to "4048",
                "fnver" to "0",
                "fourk" to "1",
            ),
        )
    }.getOrNull() ?: return@withContext null
    mapCdnSampleUrl(data, ::isMcdnResource)
}

internal fun BiliApiContext.decodeDanmakuBytes(bytes: ByteArray): String {
    if (bytes.isEmpty()) return ""
    val decompressed = cancellableCatching {
        when {
            bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte() -> {
                GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
            }
            bytes.size > 2 && bytes[0] == 0x78.toByte() -> {
                InflaterInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
            }
            bytes[0] == '<'.code.toByte() -> bytes
            else -> {
                java.util.zip.InflaterInputStream(
                    ByteArrayInputStream(bytes),
                    java.util.zip.Inflater(true),
                ).use { it.readBytes() }
            }
        }
    }.getOrNull()
    return String(decompressed ?: bytes, Charsets.UTF_8)
}
