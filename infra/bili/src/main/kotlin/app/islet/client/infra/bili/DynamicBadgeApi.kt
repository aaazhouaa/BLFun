package app.islet.client.infra.bili

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Web 端的动态更新基线；无 App 凭证时也能建立。 */
internal suspend fun BiliApiContext.dynamicUpdateBaseline(): String = withContext(Dispatchers.IO) {
    val data = dataRequest("/x/polymer/web-dynamic/v1/feed/all", mapOf("type" to "all", "offset" to "", "web_location" to "333.1365"))
    data.optString("update_baseline").takeUnless { it == "null" }.orEmpty()
}

internal suspend fun BiliApiContext.dynamicUpdateCount(baseline: String): Int = withContext(Dispatchers.IO) {
    require(baseline.isNotBlank())
    val data = dataRequest("/x/polymer/web-dynamic/v1/feed/all/update", mapOf(
        "type" to "all", "update_baseline" to baseline, "web_location" to "333.1365"))
    check(data.has("update_num"))
    data.optInt("update_num").coerceAtLeast(0)
}