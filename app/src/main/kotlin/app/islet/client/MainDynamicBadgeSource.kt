package app.islet.client
import android.content.Context
import app.islet.client.infra.storage.AndroidDynamicBadgeBaseline

/** 主壳只消费动态角标来源，存储和 API 在应用组装层连接。 */
internal class MainDynamicBadgeSource(context: Context) {
    private val store = AndroidDynamicBadgeBaseline(context)
    fun read(mid: Long) = store.read(mid)
    fun write(mid: Long, value: String) = store.write(mid, value)
    suspend fun baseline() = AppGraph.api.dynamicUpdateBaseline()
    suspend fun updateCount(baseline: String) = AppGraph.api.dynamicUpdateCount(baseline)
}