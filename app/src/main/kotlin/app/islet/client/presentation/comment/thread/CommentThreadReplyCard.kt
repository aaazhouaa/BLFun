package app.islet.client.ui
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import app.islet.client.core.model.comment.CommentItem

@Composable
internal fun CommentThreadReplyCard(
    reply: CommentItem, threadRoot: CommentItem, runtime: CommentPageRuntime,
    transient: CommentThreadPresentationStateHolder, callbacks: ThreadSheetCallbacks,
    listState: LazyListState,
) {
    val page = LocalVideoPageState.current
    val likes = page.dependencies.comments.likes
    // 回复行没有折叠预览块，入口和点赞点踩排在同一行；
    // 已经在「查看对话」层里就不再给入口，否则会无限套一层。
    val viewDialogLink: (@Composable () -> Unit)? =
        if (runtime.ui.dialogueReply == null && showsViewDialog(reply)) {
            {
                CommentPreviewDialogLink(
                    reply = reply,
                    actions = CommentPreviewActions(
                        onOpen = {}, onReplyToReply = {}, onLongPressReply = { _, _, _ -> },
                        onPreviewLike = {}, onViewDialog = { target ->
                            // 进对话层前记住整楼列表的位置，退回时恢复到点击处。
                            transient.dialogueReturnIndex = listState.firstVisibleItemIndex
                            transient.dialogueReturnOffset = listState.firstVisibleItemScrollOffset
                            runtime.openDialogue(target)
                        },
                    ),
                )
            }
        } else null
    // 与主评论区一致：平铺评论行，没有圆角卡片；高亮从楼中楼共享目标里判断。
    // 长按/省略号也走主评论区同一个形变菜单（锚点从省略号或手指位置展开）。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .commentFlash(reply.rpid),
    ) {
        androidx.compose.foundation.layout.Column {
        CommentRow(
            item = reply.copy(
                liked = likes.isLiked(reply),
                like = likes.likeCount(reply),
            ),
            disliked = transient.dislikedIds[reply.rpid] == true,
            actions = CommentRowActions(
                onLike = { callbacks.onLike(reply) },
                onDislike = {
                    transient.dislikedIds[reply.rpid] =
                        transient.dislikedIds[reply.rpid] != true
                },
                onReply = { replyToThread(page, threadRoot.rpid, reply) },
                onLongPress = { bounds, state ->
                    runtime.menu.open(reply, state, Offset(bounds.left, bounds.top))
                },
                onOpenReplies = {},
                onReplyToReply = { target -> replyToThread(page, threadRoot.rpid, target) },
                onLongPressReply = { target, bounds, state ->
                    runtime.menu.open(target, state, Offset(bounds.left, bounds.top))
                },
                onPreviewLike = { callbacks.onLike(it) },
                onSeek = page.seekAction?.let { action ->
                    { seconds: Int -> action(seconds * 1000L) }
                },
            ),
            footerLeading = viewDialogLink,
        )
        }
    }
}
