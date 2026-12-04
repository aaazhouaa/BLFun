package app.islet.client.ui
import androidx.compose.runtime.*
import app.islet.client.core.model.comment.CommentItem
import app.islet.client.feature.comment.application.CommentThreadStateHolder

/** 菜单、展开动画与短暂高亮跟随原评论组合的生命周期。 */
internal class CommentPagePresentationStateHolder {
    var consumedFocusKey by mutableStateOf("")
    var highlightRpid by mutableStateOf(0L)
    /** 高亮序号；同一条评论再次定位时也要重新闪烁。 */
    var flashSeq by mutableIntStateOf(0)
    var replySheetTarget by mutableStateOf<CommentItem?>(null)
    var replySheetVisible by mutableStateOf(false)
    var replySheetFocusRpid by mutableStateOf(0L)
    /** 楼中楼当前挂载的本地回复控制器：页面级发送把刚发的回复直接投影进去。 */
    var threadController by mutableStateOf<CommentThreadStateHolder?>(null)
    /**
     * 正在「查看对话」的回复：非空时在其所在楼中楼之上再叠一层，只列这一条对话链。
     * 与 PiliPlus 一致：点「查看对话」不再只是滚动定位，而是新开一层只看该链。
     */
    var dialogueReply by mutableStateOf<CommentItem?>(null)
    val disliked = mutableStateMapOf<Long, Boolean>()

    /**
     * 主评论区「折叠回复」的总开关：默认展开，保持原来的浏览习惯。
     * 折叠后每条一级评论只留回复入口和就地展开操作。
     */
    var repliesCollapsed by mutableStateOf(false)
        private set
    /** 行级覆盖：true = 这一条已就地展开；空表示跟随总开关。 */
    private val rowExpanded = mutableStateMapOf<Long, Boolean>()

    fun isRepliesCollapsed(rpid: Long): Boolean = rowExpanded[rpid]?.let { !it } ?: repliesCollapsed

    fun allRepliesCollapsed(): Boolean = repliesCollapsed

    /** 总开关：切完清空行级覆盖，免得上一轮展开的楼层把折叠吃掉。 */
    fun toggleAllReplies() {
        repliesCollapsed = !repliesCollapsed
        rowExpanded.clear()
    }

    fun toggleReplies(rpid: Long) {
        if (rpid <= 0L) return
        rowExpanded[rpid] = isRepliesCollapsed(rpid)
    }

    /** 自己回复成功：这一楼必须可见，否则刚发的回复被折叠藏起来。 */
    fun expandReplies(rpid: Long) {
        if (rpid > 0L) rowExpanded[rpid] = true
    }
}
