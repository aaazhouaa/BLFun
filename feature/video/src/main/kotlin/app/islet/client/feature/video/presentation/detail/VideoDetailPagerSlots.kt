package app.islet.client.feature.video.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import app.islet.client.core.model.video.VideoDetail
import app.islet.client.core.model.video.VideoItem
import app.islet.client.core.model.video.VideoPage

class VideoMetadataVisuals(val appearance: VideoMetadataAppearance, val slots: VideoMetadataSlots)
class VideoDetailRenderActions(
    val metadata: VideoMetadataActions, val onPage: (VideoPage) -> Unit, val onRelated: (VideoItem) -> Unit,
    val onToggleSeasonFav: () -> Unit,
)
class VideoDetailPagerSlots(
    val metadata: @Composable () -> VideoMetadataVisuals,
    val tail: VideoDetailTailSlots,
    val comments: @Composable (VideoCommentPane) -> Unit,
)
/** 评论实现留app，模块沿用原公式只传显式几何与定位请求。 */
data class VideoCommentPane(
    val detail: VideoDetail, val root: Long, val target: Long,
    val topInset: Dp, val trackBackProgress: Boolean, val threadPlayerBottom: Dp,
    val threadPaneWidth: Dp?, val fullscreen: Boolean,
    /** 竖屏主评论区：标题上下留白收紧；横屏分栏（threadPaneWidth != null）保持原样。 */
    val compactHeaderSpacing: Boolean = false,
    /** 评论列表滚动位置：小窗卸载 pager 后靠它接回去。 */
    val listState: androidx.compose.foundation.lazy.LazyListState? = null,
)
