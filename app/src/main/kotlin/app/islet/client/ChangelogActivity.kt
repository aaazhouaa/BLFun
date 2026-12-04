package app.islet.client
import app.islet.client.ui.ActivityPageOptions

import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.ChangelogScreen
import app.islet.client.ui.TeakActivityScaffold

class ChangelogActivity : IsletActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    title = "更新日志",
                ),
            ) {
                ChangelogScreen(onBack = { finish() })
            }
        }
    }
}
