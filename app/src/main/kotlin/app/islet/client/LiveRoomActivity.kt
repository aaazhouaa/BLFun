package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent

class LiveRoomActivity : IsletActivity() {
    /** 直播页固定深色主题（见 [LiveRoomTheme]），窗口底与系统栏图标都按深色走。 */
    override fun isDarkFor(resources: android.content.res.Resources): Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val requestedRoomId = intent.getLongExtra(EXTRA_ROOM_ID, 0L)
        setContent { LiveRoomTheme(AppGraph.settings) { LiveRoomRoute(this, requestedRoomId) } }
    }
    companion object { const val EXTRA_ROOM_ID = "room_id" }
}
