package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.islet.client.feature.video.presentation.VideoCollapseHost

@Composable
internal fun rememberVideoCollapseHost(): VideoCollapseHost {
    val page = LocalVideoPageState.current
    return remember(page) {
        VideoCollapseHost({ page.commentThreadVisible }, { page.pauseAll() },
            page.dependencies.background::togglePlayPause, { page.playerCollapseScroll = it })
    }
}
