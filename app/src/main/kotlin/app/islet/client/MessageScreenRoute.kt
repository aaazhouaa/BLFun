package app.islet.client
import app.islet.client.navigateToMessageFeed
import app.islet.client.navigateToLogin
import android.content.Context
import androidx.compose.runtime.Composable
import app.islet.client.ui.MessageScreen

@Composable
internal fun MessageScreenRoute(context: Context) {
    val navigation = app.islet.client.ui.LocalMessageNavigation.current
    MessageScreen(
        loggedIn = AppGraph.session.value != null,
        onNeedLogin = { navigateToLogin(context) },
        onBack = { navigation?.back?.invoke() ?: (context as? android.app.Activity)?.finish() },
        onOpenReplies = { navigation?.feed?.invoke(app.islet.client.ui.MessageFeedKind.Reply, 0) ?: navigateToMessageFeed(context, "reply") },
        onOpenLikes = { navigation?.feed?.invoke(app.islet.client.ui.MessageFeedKind.Like, 0) ?: navigateToMessageFeed(context, "like") },
        onOpenFans = { navigation?.feed?.invoke(app.islet.client.ui.MessageFeedKind.Fans, 0) ?: navigateToMessageFeed(context, "fans") },
    )
}
