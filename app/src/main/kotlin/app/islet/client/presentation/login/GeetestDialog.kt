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
    val js = "var C,S,T,t;" +
        "T=()=>{if(C&&S&&!t){t=Geetest(C)" +
        ".onSuccess(()=>R('success',t.getValidate()))" +
        ".onError(o=>R('error',o))" +
        ".onClose(o=>R('close',o));" +
        "t.onReady(()=>t.verify())}};" +
        "geetest_cb=(d)=>{if(!d||d.status!=='success'){R('error',JSON.stringify(d));return};" +
        "C=Object.assign({gt:'$gt',challenge:'$challenge',offline:false,new_captcha:true," +
        "product:'bind',width:'100%',https:true,protocol:'https://'},d.data);T()};" +
        "G=()=>{S=1;T()};" +
        "E=()=>{document.getElementById('E').textContent='验证码加载失败';R('error','geetest script load failed')}"
    return "<!DOCTYPE html><html><head><meta name=\"viewport\" content=\"width=device-width\"></head>" +
        "<body><div id=\"E\"></div>" +
        "<script>R=(n,o)=>window.android.onResult(n+':'+JSON.stringify(o));$js</script>" +
        "<script src=\"https://static.geetest.com/static/js/fullpage.0.0.0.js\" onload=\"G()\" onerror=\"E()\"></script>" +
        "<script src=\"https://api.geetest.com/gettype.php?gt=$gt&callback=geetest_cb\" onerror=\"E()\"></script>" +
        "</body></html>"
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
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(320.dp),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        val bridge = Bridge()
                        addJavascriptInterface(bridge, "android")
                        webViewClient = WebViewClient()
                        loadDataWithBaseURL(null, buildGeetestHtml(gt, challenge), "text/html", "utf-8", null)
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
