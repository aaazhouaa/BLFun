package app.islet.client.ui
import androidx.compose.runtime.Composable
import app.islet.client.feature.video.presentation.VideoDetailLoadPorts
import app.islet.client.feature.video.presentation.VideoDetailStatePorts

@Composable
internal fun rememberVideoDetailStatePorts(): VideoDetailStatePorts {
    val page = LocalVideoPageState.current
    return VideoDetailStatePorts(page.dependencies.controllers, page.readCache,
        page.dependencies.progress, page.settings,
        initialFullscreen = { page.playerUi.fullscreen })
}

@Composable
internal fun rememberVideoDetailLoadPorts(): VideoDetailLoadPorts {
    val page = LocalVideoPageState.current
    return VideoDetailLoadPorts({ page.dependencies.downloads }, page.settings, page.dependencies.log)
}
