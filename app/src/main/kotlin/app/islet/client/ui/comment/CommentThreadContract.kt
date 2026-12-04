package app.islet.client.ui
import androidx.compose.ui.unit.Dp
import app.islet.client.core.model.comment.CommentItem

internal data class CommentThreadInput(
    val visible: Boolean, val comment: CommentItem, val replies: List<CommentItem>,
    val loading: Boolean, val end: Boolean, val commentOid: String, val commentType: Int,
    val bvid: String, val videoTitle: String, val sortHot: Boolean,
    /** 非空表示这是「查看对话」层：只列该条回复所在对话链，根评论显示对话起点。 */
    val dialogueRoot: CommentItem? = null,
)
internal data class CommentThreadViewport(
    val focusRpid: Long, val minTopPx: Float, val playerBottomDp: Dp?, val paneWidth: Dp?,
)
internal class CommentThreadNavigation(
    val onToggleSort: () -> Unit, val onLoadMore: () -> Unit, val onDismiss: () -> Unit,
)
