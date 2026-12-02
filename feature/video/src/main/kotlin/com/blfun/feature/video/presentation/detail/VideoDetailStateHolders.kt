package com.blfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.blfun.feature.video.application.VideoMetadataStateHolder
import com.blfun.feature.video.application.VideoPlaybackSelectionStateHolder

class VideoScreenStateHolders(
    val controllers: VideoDetailControllers,
    val metadata: VideoMetadataStateHolder,
    val ui: VideoDetailUiStateHolder,
    val description: VideoDescriptionStateHolder,
)

@Composable
fun rememberVideoScreenStateHolders(
    request: VideoScreenRequest,
    ports: VideoDetailStatePorts,
    initialFullscreen: Boolean = false,
): VideoScreenStateHolders {
    val settings = ports.settings
    val readCache = ports.readCache
    val video = request.video
    val detail = remember(video.bvid) { ports.controllers.detail(readCache.related(video.bvid).orEmpty()) }
    val selection = remember(video.bvid) {
        val explicit = when {
            request.initialSeekMs > 0L -> request.initialSeekMs
            settings.resumePlayback -> video.startPositionMs
            else -> 0L
        }
        val local = if (explicit <= 0L && settings.resumePlayback) {
            ports.progress.resumeFor(video.bvid, video.cid)
        } else {
            0L
        }
        VideoPlaybackSelectionStateHolder(video.bvid, video.cid, request.defaultQuality,
            if (explicit > 0L) explicit else local)
    }
    // 滚动位置挂在这里：小窗会卸载 pager，rememberLazyListState 必须比 pager 活得久。
    val introScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    val commentScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    val ui = remember(introScroll, commentScroll) {
        VideoDetailUiStateHolder(introScroll, commentScroll, initialFullscreen)
    }
    val interaction = remember(video.bvid) { ports.controllers.interaction() }
    val metadata = remember(video.bvid) { ports.controllers.metadata() }
    val description = remember { VideoDescriptionStateHolder() }
    return remember(detail, interaction, selection, metadata, ui, description) {
        VideoScreenStateHolders(VideoDetailControllers(detail, interaction, selection, readCache), metadata, ui, description)
    }
}
