package app.islet.client.feature.video.presentation

import app.islet.client.core.domain.SentHistoryRepository
import app.islet.client.core.model.video.VideoDetail
import app.islet.client.core.model.video.VideoItem

interface VideoDetailDanmakuHost {
    var aid: Long
    var cid: Long
    val danmakuProgressMs: Long
    var danmakuModeration: app.islet.client.feature.video.application.DanmakuModerationStateHolder?
    var danmakuReporter: (suspend (Long, app.islet.client.core.domain.DanmakuReportReason, String) -> app.islet.client.core.common.Outcome<Unit>)?
    var danmakuVoteLoader: (suspend (List<Long>) -> Unit)?
    var danmakuVotes: kotlinx.coroutines.flow.StateFlow<Map<Pair<Long, Long>, app.islet.client.core.domain.DanmakuVote>>?
    var danmakuLiker: (suspend (Long) -> app.islet.client.core.common.Outcome<Boolean>)?
    var danmakuOwnerMid: Long
    var styledDanmakuSender: StyledDanmakuSender?
    var danmakuSender: (suspend (String, Int, Int, Int) -> Boolean)?
}

class VideoDetailEffectPorts(
    val danmaku: VideoDetailDanmakuHost,
    val sentHistory: () -> SentHistoryRepository,
    val publishFullscreen: (Boolean) -> Unit,
    /** 从画中画展开时要恢复的全屏态；每次展开递增 nonce。 */
    val restoreFullscreen: app.islet.client.core.application.FullscreenRestore?,
    /** 页面已执行过的恢复请求编号；存在页面级状态里，小窗重建子树也不会丢。 */
    val consumedFullscreenRestore: Int = 0,
    val onFullscreenRestoreConsumed: (Int) -> Unit = {},
    /** 当前播放的是竖屏视频：横着拿手机不再把它带进全屏。 */
    val portraitVideo: Boolean = false,
    val updateBackground: (VideoItem, VideoDetail?, Long, Int) -> Unit,
)
