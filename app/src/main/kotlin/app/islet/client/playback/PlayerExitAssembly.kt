package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.islet.client.feature.video.presentation.PlayerExitHooks

@Composable
internal fun rememberPlayerExitHooks(): PlayerExitHooks {
    val context = LocalContext.current
    val page = LocalVideoPageState.current
    val settings = page.settings
    val background = page.dependencies.background
    return remember(context, page) {
        PlayerExitHooks({ settings.resumePlayback }, { settings.continueAfterVideoExit },
            background::shouldHandOff,
            { background.adopt(it, context) }, background::cancelHandOff)
    }
}
