package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.ActivityPageOptions
import app.islet.client.ui.TeakActivityScaffold

class UpdateActivity : IsletActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        setContent {
            TeakActivityScaffold(settings = AppGraph.settings, onBack = { onBackPressedDispatcher.onBackPressed() },
                options = ActivityPageOptions(title = "检查更新")) { UpdateScreenRoute() }
        }
    }
}
