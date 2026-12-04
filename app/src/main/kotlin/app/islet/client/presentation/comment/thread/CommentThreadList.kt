package app.islet.client.ui
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp

/** 楼中楼顶部渐变标题的高度；列表首项要让出这段空间，定位滚动也要压到它下方。 */
internal val CommentThreadHeaderHeight = 46.dp

@Composable
internal fun CommentThreadList(render: CommentThreadRender) {
    val content = render.content
    val allReplies = content.allReplies
    val end = content.end
    val loading = content.loading
    val transient = render.transient
    val callbacks = render.callbacks
    val runtime = render.runtime
    val listState = render.listState
    val playerCollapseConnection = render.connection
    val headerHeight = CommentThreadHeaderHeight
    val horizontalPadding = commentListHorizontalPadding(render.layout.flatList)
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(playerCollapseConnection),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = headerHeight + 8.dp,
            // 输入框统一用主评论区那个、画在楼中楼之上：列表尾部必须始终给它让位。
            bottom = 88.dp,
        ),
    ) {
        if (!content.dialogue) {
            item(key = "thread-op") {
                CommentThreadParentCard(content.comment, content.comment, runtime, transient, callbacks)
            }

            item(key = "thread-head") {
                CommentThreadSortRow(content, callbacks.onToggleSort, flatList = render.layout.flatList)
            }
        }
        itemsIndexed(allReplies, key = { _, r -> r.rpid }) { _, reply ->
            CommentThreadReplyCard(reply, content.comment, runtime, transient, callbacks, render.listState)
        }

        if (loading) {
            item(key = "thread-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TeakLoading(size = 34.dp)
                }
            }
        }
    }
}
