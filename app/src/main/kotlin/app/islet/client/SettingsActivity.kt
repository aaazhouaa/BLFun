package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent

class SettingsActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        setContent { SettingsScreenRoute(this) }
    }
}
