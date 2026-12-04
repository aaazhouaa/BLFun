package app.islet.client.feature.video.presentation

data class VideoDetailControllers(
    val detail: app.islet.client.feature.video.application.VideoDetailStateHolder,
    val interaction: app.islet.client.feature.video.application.VideoInteractionStateHolder,
    val selection: app.islet.client.feature.video.application.VideoPlaybackSelectionStateHolder,
    val readCache: app.islet.client.feature.video.application.VideoReadCacheScope,
)
