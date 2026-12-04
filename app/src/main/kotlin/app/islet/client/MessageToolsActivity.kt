package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.core.navigation.Route
import app.islet.client.navigation.readRouteIntent
import app.islet.client.navigation.finishForMissingRoute

class MessageToolsActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val route = readRouteIntent(intent) as? Route.MessageTools
        if (route == null) { finishForMissingRoute("消息页面参数"); return }
        setContent { app.islet.client.ui.MessageToolsScreen(route) { finish() } }
    }
}
