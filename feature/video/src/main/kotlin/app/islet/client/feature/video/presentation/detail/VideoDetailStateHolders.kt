package app.islet.client.feature.video.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.islet.client.core.domain.entryPartCid
import app.islet.client.feature.video.application.VideoMetadataStateHolder
import app.islet.client.feature.video.application.VideoPlaybackSelectionStateHolder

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
        // 历史/搜索等入口常常只有 bvid 没有 cid，此时要靠本地记录的「上次看到的分 P」才回得到那一集。
        val entryCid = entryPartCid(video.cid, ports.progress.lastCidFor(video.bvid), settings.resumePlayback)
        val explicit = when {
            request.initialSeekMs > 0L -> request.initialSeekMs
            settings.resumePlayback -> video.startPositionMs
            else -> 0L
        }
        val local = if (explicit <= 0L && settings.resumePlayback) {
            // 本机记录最准；换设备/刚安装时用历史接口给的进度兜底。
            ports.progress.resumeFor(video.bvid, entryCid).takeIf { it > 0L } ?: video.historyProgressMs
        } else {
            0L
        }
        VideoPlaybackSelectionStateHolder(video.bvid, entryCid, request.defaultQuality,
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
