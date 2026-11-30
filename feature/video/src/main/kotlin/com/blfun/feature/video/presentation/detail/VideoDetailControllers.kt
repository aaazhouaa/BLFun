package com.blfun.ui

data class VideoDetailControllers(
    val detail: com.blfun.feature.video.application.VideoDetailStateHolder,
    val interaction: com.blfun.feature.video.application.VideoInteractionStateHolder,
    val selection: com.blfun.feature.video.application.VideoPlaybackSelectionStateHolder,
    val readCache: com.blfun.feature.video.application.VideoReadCacheScope,
)
