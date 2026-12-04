package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.LibraryPageShell

class LibraryActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            com.aritxonly.teak.common.navigation.TeakMorphMenuProvider {
                LibraryPageShell(
                    context = this@LibraryActivity,
                    settings = settings,
                    title = "收藏",
                    fixedMode = 0,
                    onBack = { finish() },
                )
            }
        }
    }
}
