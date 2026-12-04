package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.core.navigation.Route
import app.islet.client.navigation.readRouteIntent
import app.islet.client.navigation.finishForMissingRoute
import app.islet.client.ui.*
class MessageInboxActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val route = readRouteIntent(intent) as? Route.MessageInbox
        if (route == null) { finishForMissingRoute("收件箱参数"); return }
        setContent {
            TeakActivityScaffold(settings = AppGraph.settings, onBack = { finish() },
                options = ActivityPageOptions(title = route.title)) {
                MessageScreen(AppGraph.session.value != null, {}, { finish() }, pageType = route.pageType, title = route.title)
            }
        }
    }
}
