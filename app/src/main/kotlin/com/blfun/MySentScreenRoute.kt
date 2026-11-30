package com.blfun

import com.blfun.navigateToVideo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal fun MySentScreenRoute() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember { com.blfun.feature.sent.application.SentHistoryStateHolder(AppGraph.sentHistory.all()) }
    com.blfun.ui.MySentScreen(controller) { navigateToVideo(context, it) }
}
