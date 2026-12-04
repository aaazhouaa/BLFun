package app.islet.client.ui
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.islet.client.core.model.comment.CommentItem
import com.aritxonly.teak.common.navigation.TeakMorphMenuState

@Composable
internal fun CommentRowBody(
    item: CommentItem, disliked: Boolean, liked: Boolean, like: Int,
    bounds: CardBoundsHolder, actions: CommentRowActions,
    menuState: TeakMorphMenuState,
    footerLeading: (@Composable () -> Unit)? = null,
) {
    Row {
        CommentRowAvatar(item)
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            CommentRowAuthor(item)
            // 作者与正文之间的间距不要动：上一次把它改成 6dp 是错的，改回 12dp。
            Spacer(Modifier.height(12.dp))
            CommentRowMessage(item, actions.onSeek)
            Spacer(Modifier.height(6.dp))
            CommentRowFooter(item, disliked, liked, like, bounds, actions, menuState, footerLeading)

            ReplyBlock(item, CommentPreviewActions(actions.onOpenReplies, actions.onReplyToReply,
                actions.onLongPressReply, actions.onPreviewLike, actions.onSeek,
                actions.repliesCollapsed, actions.onToggleReplies, actions.onViewDialog))
        }
    }
}
