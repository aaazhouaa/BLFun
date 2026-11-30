package com.blfun

import com.blfun.navigateToMessageFeed
import com.blfun.navigateToLogin
import android.content.Context
import androidx.compose.runtime.Composable
import com.blfun.ui.MessageScreen

@Composable
internal fun MessageScreenRoute(context: Context) {
    val navigation = com.blfun.ui.LocalMessageNavigation.current
    MessageScreen(
        loggedIn = AppGraph.session.value != null,
        onNeedLogin = { navigateToLogin(context) },
        onBack = { navigation?.back?.invoke() ?: (context as? android.app.Activity)?.finish() },
        onOpenReplies = { navigation?.feed?.invoke(com.blfun.ui.MessageFeedKind.Reply, 0) ?: navigateToMessageFeed(context, "reply") },
        onOpenLikes = { navigation?.feed?.invoke(com.blfun.ui.MessageFeedKind.Like, 0) ?: navigateToMessageFeed(context, "like") },
        onOpenFans = { navigation?.feed?.invoke(com.blfun.ui.MessageFeedKind.Fans, 0) ?: navigateToMessageFeed(context, "fans") },
    )
}
