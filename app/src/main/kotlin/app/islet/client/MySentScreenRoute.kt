package app.islet.client
import app.islet.client.navigateToVideo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal fun MySentScreenRoute() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember { app.islet.client.feature.sent.application.SentHistoryStateHolder(AppGraph.sentHistory.all()) }
    app.islet.client.ui.MySentScreen(controller) { navigateToVideo(context, it) }
}
