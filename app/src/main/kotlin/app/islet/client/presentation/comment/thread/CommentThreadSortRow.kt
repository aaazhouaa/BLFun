package app.islet.client.ui
import androidx.compose.runtime.Composable

@Composable
internal fun CommentThreadSortRow(
    content: ThreadSheetContent,
    onToggleSort: () -> Unit,
    flatList: Boolean = false,
) {
    CommentSortRow(
        total = content.comment.replyCount + content.extraCount,
        sortHot = content.sortHot,
        onSort = onToggleSort,
        flatList = flatList,
        // 对话链只有一条路径，没有排序意义。
        compactSpacing = content.dialogue,
    )
}
