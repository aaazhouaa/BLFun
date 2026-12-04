package app.islet.client.presentation.login
import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize

/**
 * 极验 v3 人机验证弹窗：WebView 加载自拼 HTML（fullpage.js + gettype 配置），
 * product=bind 模式触发验证，结果经 JS bridge 回传。
 * 对应上游社区客户端的 GeetestWebviewDialog 方案。
 */

data class GeetestResponse(
    val challenge: String,
    val validate: String,
    val seccode: String,
)

private fun buildGeetestHtml(gt: String, challenge: String): String {
    // 用极验 v3 经典 initGeetest（gt.0.4.9.js）：fullpage 的 Geetest() 新 API 在 WebView
    // 里只出白板，bind 模式也不渲染；float + appendTo 才能出验证按钮和弹窗。
    return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">" +
        "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"></head>" +
        "<body style=\"margin:0;min-height:100vh\">" +
        "<div id=\"geetest-box\"></div>" +
        "<script src=\"https://static.geetest.com/static/js/gt.0.4.9.js\"></script>" +
        "<script>" +
        "R=(n,o)=>window.android.onResult(n+':'+JSON.stringify(o));" +
        "window.onerror=(m)=>R('error',String(m));" +
        "initGeetest({gt:'$gt',challenge:'$challenge',offline:false,new_captcha:true," +
        "product:'float',width:'100%',https:true,protocol:'https://'},function(c){" +
        "c.appendTo('#geetest-box');" +
        "c.onReady(()=>{}).onSuccess(()=>R('success',c.getValidate()))" +
        ".onError(o=>R('error',o)).onClose(o=>R('close',o));});" +
        "</script></body></html>"
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun GeetestDialog(
    gt: String,
    challenge: String,
    onSuccess: (GeetestResponse) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        val bridge = Bridge()
                        addJavascriptInterface(bridge, "android")
                        webViewClient = WebViewClient()
                        // origin 为 null 时极验会拒绝；给一个和 B 站一致的来源页。
                        loadDataWithBaseURL(
                            "https://passport.bilibili.com/",
                            buildGeetestHtml(gt, challenge),
                            "text/html", "utf-8", null,
                        )
                    }
                },
            )
        }
    }
}

// JS bridge 回调发生在 WebView 线程，先暂存，主线程在 LaunchedEffect 里轮询消费。
private var pendingResult: String? = null

private class Bridge {
    @JavascriptInterface
    fun onResult(raw: String) { pendingResult = raw }
}

internal fun consumeGeetestResult(): GeetestResponse? {
    val raw = pendingResult ?: return null
    pendingResult = null
    // 格式："<event>:<json>"
    val event = raw.substringBefore(':')
    val payload = raw.substringAfter(':', missingDelimiterValue = "")
    if (event != "success") return null
    return runCatching {
        val json = org.json.JSONObject(payload)
        val validate = json.optString("geetest_validate")
        val seccode = json.optString("geetest_seccode")
        val challenge = json.optString("geetest_challenge")
        if (validate.isBlank() || seccode.isBlank() || challenge.isBlank()) null
        else GeetestResponse(challenge, validate, seccode)
    }.getOrNull()
}
