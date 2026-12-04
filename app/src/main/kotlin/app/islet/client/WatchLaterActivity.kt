package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.LibraryPageShell

class WatchLaterActivity : IsletActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            com.aritxonly.teak.common.navigation.TeakMorphMenuProvider {
                LibraryPageShell(
                    context = this,
                    settings = settings,
                    title = "稍后再看",
                    fixedMode = 2,
                    onBack = { finish() },
                )
            }
        }
    }
}
