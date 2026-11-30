package com.blfun.infra.bili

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
import com.blfun.core.domain.*
import com.blfun.core.model.video.*
import com.blfun.core.model.comment.*
import com.blfun.core.model.user.*
import com.blfun.core.model.feed.*
import com.blfun.core.model.message.*
import com.blfun.core.model.library.*
import com.blfun.infra.bili.mapper.*
import com.blfun.infra.bili.BILI_API as API
import com.blfun.infra.bili.BILI_APP_API as APP_API
import com.blfun.infra.bili.BILI_APP_UA as APP_UA
import com.blfun.infra.bili.BILI_APP as APP
import com.blfun.infra.bili.BILI_APP_KEY as APP_KEY
import com.blfun.infra.bili.BILI_APP_SEC as APP_SEC
import com.blfun.infra.bili.BILI_TV_APP_KEY as TV_APP_KEY
import com.blfun.infra.bili.BILI_TV_APP_SEC as TV_APP_SEC
import com.blfun.infra.bili.BILI_APP_HEADERS as APP_HEADERS
import com.blfun.infra.bili.BILI_PASSPORT as PASSPORT
import com.blfun.infra.bili.BILI_VC as VC
import com.blfun.infra.bili.BILI_UA as UA
import com.blfun.infra.bili.encodeBiliParameter as encode
import com.blfun.infra.bili.biliMd5 as md5
import com.blfun.infra.bili.biliImage as image
import com.blfun.infra.bili.biliAvatar as avatar
import com.blfun.infra.bili.cleanBiliHtml as cleanHtml
import com.blfun.infra.bili.biliAidToBvid as aidToBvid
import com.blfun.infra.bili.parseBiliCountText as parseCountText
import com.blfun.infra.bili.parseBiliDurationText as parseDurationText
import com.blfun.infra.bili.biliQualityLabel as qualityLabel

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
