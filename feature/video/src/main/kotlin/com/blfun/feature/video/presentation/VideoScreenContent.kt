package com.blfun.ui

import com.blfun.core.model.video.VideoItem
import com.blfun.core.model.video.Quality
import com.blfun.feature.video.application.*

data class VideoScreenContent(
    val video: VideoItem,
    val read: VideoDetailReadState,
    val selection: VideoPlaybackSelection,
    val interaction: VideoInteractionState,
    val metadata: VideoMetadataState,
    val quality: Quality?,
    val loggedIn: Boolean,
)
