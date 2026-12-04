package app.islet.client.core.application

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VideoPageState(
    val identity: VideoPageIdentity = VideoPageIdentity(),
    val requests: VideoPageRequests = VideoPageRequests(),
    val player: VideoPagePlayerState = VideoPagePlayerState(),
    val reply: VideoPageReplyState = VideoPageReplyState(),
) {
    val aid get() = identity.aid
    val cid get() = identity.cid
    val currentBvid get() = identity.currentBvid
    val autoNextRequest get() = requests.autoNextRequest
    val danmakuOn get() = player.danmakuOn
    val playerLiftPx get() = player.playerLiftPx
    val playerBottomPx get() = player.playerBottomPx
    /** 视频画面在窗口内的矩形（left/top/right/bottom），供画中画转场动画从画面开始。 */
    val playerRect get() = player.playerRect
    val danmakuInputClose get() = requests.danmakuInputClose
    val danmakuProgressMs get() = player.danmakuProgressMs
    val replyEditing get() = reply.replyEditing
    val requestReplyFocus get() = requests.requestReplyFocus
    val consumedReplyFocus get() = requests.consumedReplyFocus
    val dismissReply get() = requests.dismissReply
    val consumedDismissReply get() = requests.consumedDismissReply
    val commentThreadVisible get() = reply.commentThreadVisible
    val fullscreen get() = player.fullscreen
    val fullscreenRestore get() = player.fullscreenRestore
    val consumedFullscreenRestore get() = player.consumedFullscreenRestore
    /** 当前播放的是竖屏视频：全屏锁竖屏，姿态翻转不参与转屏。 */
    val portraitVideo get() = player.portraitVideo
    val pipExpandFrom get() = player.pipExpandFrom
    val controlsVisible get() = player.controlsVisible
    val orientationLocked get() = player.orientationLocked
    val replyName get() = reply.replyName
    val replyMid get() = reply.replyMid
    val replyRoot get() = reply.replyRoot
    val replyParent get() = reply.replyParent
}

data class VideoPageIdentity(
    val aid: Long = 0L,
    val cid: Long = 0L,
    val currentBvid: String = "",
)

data class VideoPageRequests(
    val autoNextRequest: Int = 0,
    val danmakuInputClose: Int = 0,
    val requestReplyFocus: Int = 0,
    val consumedReplyFocus: Int = 0,
    val dismissReply: Int = 0,
    val consumedDismissReply: Int = 0,
)

data class VideoPagePlayerState(
    val danmakuOn: Boolean = true,
    val playerLiftPx: Float = 0f,
    val playerBottomPx: Float = 0f,
    /** 视频视图在窗口坐标系下的矩形：left, top, right, bottom。全 0 表示尚未量到。 */
    val playerRect: List<Int> = emptyList(),
    val danmakuProgressMs: Long = 0L,
    val fullscreen: Boolean = false,
    /** 当前视频高大于宽：决定全屏锁竖屏还是横屏。 */
    val portraitVideo: Boolean = false,
    /** 从画中画展开时 Activity 交回的原状态。 */
    val fullscreenRestore: FullscreenRestore? = null,
    /** 页面已经执行过的恢复请求：画中画期间页面子树会重建，这个值必须比组合活得久。 */
    val consumedFullscreenRestore: Int = 0,
    /** 展开补间的起点（小窗在屏幕上的矩形）；空列表 = 不做补间。 */
    val pipExpandFrom: List<Int> = emptyList(),
    val controlsVisible: Boolean = false,
    val orientationLocked: Boolean = false,
)

/**
 * 画中画展开要恢复的全屏态。
 *
 * [nonce] 每次展开递增：页面侧只认比已消费值大的请求，
 * 否则重进页面或重组时会把一条旧请求当成新命令再执行一次。
 */
data class FullscreenRestore(val fullscreen: Boolean, val nonce: Int)

data class VideoPageReplyState(
    val replyEditing: Boolean = false,
    val commentThreadVisible: Boolean = false,
    val replyName: String? = null,
    /** 被回复人的 mid：回复楼里某人时用来登记真正的 @ 提及。 */
    val replyMid: Long = 0L,
    val replyRoot: Long = 0L,
    val replyParent: Long = 0L,
)


/** 每个详情页独占一份跨层状态，页面叠开时不覆盖旧页面的浮层与回复目标。 */
class VideoPageStateHolder {
    /** 明细页共享的分段弹幕窗口；由 AppContainer 装配，未登录/预览页可以为 null。 */
    var danmakuFeed: DanmakuSegmentFeed? = null
    private val mutableState = MutableStateFlow(VideoPageState())
    val state = mutableState.asStateFlow()
    fun update(transform: (VideoPageState) -> VideoPageState) { mutableState.update(transform) }
}
