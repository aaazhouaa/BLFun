package app.islet.client.ui
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import app.islet.client.feature.video.presentation.VideoDetailEntry
import app.islet.client.feature.video.presentation.VideoScreenEvents
import app.islet.client.feature.video.presentation.VideoScreenPresentation
import app.islet.client.feature.video.presentation.VideoScreenRequest

@Composable
internal fun VideoScreen(
    isLoggedIn: () -> Boolean, request: VideoScreenRequest, presentation: VideoScreenPresentation, events: VideoScreenEvents,
    pager: PagerState = rememberPagerState(pageCount = { 2 }),
) {
    VideoDetailEntry(isLoggedIn, request, presentation, events, pager, videoDetailScreenPorts())
}
