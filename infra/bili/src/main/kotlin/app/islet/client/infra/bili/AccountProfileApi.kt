package app.islet.client.infra.bili

import app.islet.client.core.model.user.AccountMyInfo
import app.islet.client.core.model.user.ProfileField
import app.islet.client.infra.bili.mapper.s
import app.islet.client.infra.bili.mapper.l
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import app.islet.client.infra.bili.BILI_API as API
import app.islet.client.infra.bili.BILI_APP_API as APP_API
import app.islet.client.infra.bili.BILI_APP_HEADERS as APP_HEADERS
import app.islet.client.infra.bili.BILI_UA as UA

/**
 * 「编辑资料」相关的账号读写接口，全部取自 PiliPlus 的 HD 端实现。
 *
 * 读取：`GET /x/v2/account/myinfo`；
 * 修改：`POST /x/member/app/{uname|sign|sex|birthday}/update`（先按 App 规则 appkey 签名）；
 * 头像：`POST /x/member/web/face/update`（multipart + csrf）。
 */

private const val ACCOUNT_STATISTICS =
    "{\"appId\":5,\"platform\":3,\"version\":\"2.0.1\",\"abtest\":\"\"}"

private fun BiliApiContext.accountBaseParams(): MutableMap<String, String> = mutableMapOf(
    // 与 PiliPlus 的 HD 端一致：android_hd + build 2001100；之前写成 8430300（普通端），
    // 与 mobi_app=android_hd 不自洽，服务端会当作不同客户端。
    "build" to "2001100",
    "c_locale" to "zh_CN",
    "channel" to "master",
    "mobi_app" to "android_hd",
    "platform" to "android",
    "s_locale" to "zh_CN",
    "statistics" to ACCOUNT_STATISTICS,
)

internal suspend fun BiliApiContext.myInfo(): AccountMyInfo = withContext(Dispatchers.IO) {
    // app.bilibili.com 的接口必须按 App 规则签名（appkey/ts/sign），与 PiliPlus 的
    // AccountManager 对 appBaseUrl 路径自动签名一致；之前漏了这一步，服务端返回参数错误。
    val params = accountBaseParams()
    signAppParams(params)
    val data = dataRequest(
        "/x/v2/account/myinfo", params, base = APP_API,
        userAgent = HdClientIdentity.userAgent,
        headers = APP_HEADERS,
    )
    mapAccountMyInfo(data)
}

internal suspend fun BiliApiContext.updateProfile(field: ProfileField, value: String): AccountMyInfo =
    withContext(Dispatchers.IO) {
        val params = accountBaseParams()
        when (field) {
            ProfileField.Uname -> params["uname"] = value
            ProfileField.Sign -> params["user_sign"] = value
            ProfileField.Sex -> params["sex"] = value
            ProfileField.Birthday -> params["birthday"] = value
        }
        signAppParams(params)
        val path = "/x/member/app/${field.name.lowercase()}/update"
        dataRequest(
            path, params, base = API, method = "POST",
            userAgent = HdClientIdentity.userAgent,
            headers = APP_HEADERS,
        )
        // 修改成功后重新拉一次最新资料，保证 coins 等派生字段是最新的。
        myInfo()
    }

/** 上传并替换头像；返回新头像地址。在调用方线程外做 IO，gif 由上层拦截。 */
internal suspend fun BiliApiContext.updateAvatar(uri: android.net.Uri): String = withContext(Dispatchers.IO) {
    val resolver = appContext.contentResolver
    val bytes = checkNotNull(resolver.openInputStream(uri)) { "无法读取图片" }.use { it.readBytes() }
    val mime = resolver.getType(uri) ?: "image/jpeg"
    val body = MultipartBody.Builder().setType(MultipartBody.FORM)
        .addFormDataPart("dopost", "save")
        .addFormDataPart("DisplayRank", "10000")
        .addFormDataPart("face", "image.${mime.substringAfter('/')}", bytes.toRequestBody(mime.toMediaTypeOrNull()))
        .addFormDataPart("csrf", csrf)
        .build()
    val request = Request.Builder()
        .url("$API/x/member/web/face/update")
        .header("User-Agent", UA)
        .header("Referer", "https://www.bilibili.com/")
        .header("Origin", "https://www.bilibili.com")
        .post(body)
        .build()
    http.await(request).use { response ->
        check(response.isSuccessful) { "头像上传失败 (${response.code})" }
        val root = JSONObject(checkNotNull(response.body).string())
        check(root.optInt("code") == 0) { root.optString("message", "头像上传失败") }
        root.optJSONObject("data")?.s("face").orEmpty()
    }
}

internal fun mapAccountMyInfo(data: JSONObject): AccountMyInfo = AccountMyInfo(
    mid = data.l("mid"),
    name = data.s("name"),
    sign = data.s("sign"),
    face = data.s("face"),
    coins = data.optDouble("coins", 0.0),
    birthday = data.s("birthday"),
    sex = data.optInt("sex", 0),
)
