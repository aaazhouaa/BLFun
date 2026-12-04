package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.islet.client.feature.video.presentation.VideoMediaInput
import app.islet.client.feature.video.presentation.VideoPlayerActions
import app.islet.client.feature.video.presentation.VideoPlayerEntry
import app.islet.client.feature.video.presentation.VideoPlayerPresentation

@Composable
internal fun VideoPlayer(
    media: VideoMediaInput, presentation: VideoPlayerPresentation,
    actions: VideoPlayerActions, modifier: Modifier = Modifier,
) {
    VideoPlayerEntry(media, presentation, actions, modifier, rememberPlayerEntryPorts())
}
