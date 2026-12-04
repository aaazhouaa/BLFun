package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.LibraryPageShell

class HistoryActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            com.aritxonly.teak.common.navigation.TeakMorphMenuProvider {
                LibraryPageShell(
                    context = this,
                    settings = settings,
                    title = "历史",
                    fixedMode = 1,
                    onBack = { finish() },
                )
            }
        }
    }
}
