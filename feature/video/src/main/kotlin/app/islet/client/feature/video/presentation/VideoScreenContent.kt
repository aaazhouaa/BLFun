package app.islet.client.feature.video.presentation

import app.islet.client.core.model.video.VideoItem
import app.islet.client.core.model.video.Quality
import app.islet.client.feature.video.application.*

data class VideoScreenContent(
    val video: VideoItem,
    val read: VideoDetailReadState,
    val selection: VideoPlaybackSelection,
    val interaction: VideoInteractionState,
    val metadata: VideoMetadataState,
    val quality: Quality?,
    val loggedIn: Boolean,
)
