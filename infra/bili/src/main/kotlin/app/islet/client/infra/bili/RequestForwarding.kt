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

internal suspend fun BiliApiContext.dataRequest(
    path: String,
    params: Map<String, String>,
    signed: Boolean = false,
    base: String = API,
    method: String = "GET",
    referer: String? = null,
    userAgent: String? = null,
    headers: Map<String, String> = emptyMap(),
): JSONObject =
    requests.dataRequest(path, params, signed, base, method, referer, userAgent, headers)

internal suspend fun BiliApiContext.rawRequest(
    path: String,
    params: Map<String, String>,
    signed: Boolean = false,
    base: String = API,
    method: String = "GET",
    referer: String? = null,
    tolerateEmptyBody: Boolean = false,
    userAgent: String? = null,
    headers: Map<String, String> = emptyMap(),
): JSONObject =
    requests.rawRequest(path, params, signed, base, method, referer, tolerateEmptyBody, userAgent, headers)

internal suspend fun BiliApiContext.postRequest(
    path: String,
    params: Map<String, String>,
    tolerateEmptyBody: Boolean = true,
): JSONObject =
    requests.postRequest(path, params, tolerateEmptyBody)

/**
 * 给 app.bilibili.com 的接口补上 App 签名。
 * 规则：params 按 key 排序 → 拼成 a=b&c=d → 末尾接 appsec → MD5。
 * 网页的 WBI 签名在这类接口上无效，会直接返回 -400。
 */

internal fun BiliApiContext.signAppParams(
    params: MutableMap<String, String>,
    appKey: String = APP_KEY,
    appSec: String = APP_SEC,
    includeAccessKey: Boolean = true,
) {
    appSigner.sign(
        params, appKey, appSec,
        if (includeAccessKey) cookieJar.value("access_key") else null,
    )
}
