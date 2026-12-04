package app.islet.client.core.application

import app.islet.client.core.model.video.VideoItem
import kotlinx.coroutines.flow.StateFlow

/** 唱片只观察当前会话和转发控制，不拥有原生播放器。 */
interface BackgroundDiscPlayback : BackgroundPlaybackPort {
    val state: StateFlow<PlaybackSessionState>
    val video: VideoItem?
    fun boostStart()
    fun boostEnd()
}
