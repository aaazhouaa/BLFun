package app.islet.client
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** 「我的订阅」页装配：controller 与页面同生命周期，离开即释放。 */
@Composable
internal fun SubscribedSeasonsScreenRoute(onSeasonOpenChanged: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    val mid = AppGraph.session.value?.mid ?: 0L
    val loggedIn = AppGraph.session.value != null
    val controller = remember { AppGraph.subscribedSeasonsStateHolder() }
    DisposableEffect(controller) { onDispose { controller.close() } }
    app.islet.client.ui.SubscribedSeasonsScreen(
        controller = controller,
        mid = mid,
        loggedIn = loggedIn,
        onOpenVideo = { navigateToVideo(context, it) },
        onSeasonOpenChanged = onSeasonOpenChanged,
    )
}
