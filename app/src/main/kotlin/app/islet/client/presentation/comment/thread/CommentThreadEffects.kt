package app.islet.client.ui
import androidx.compose.runtime.*
import app.islet.client.core.model.comment.CommentItem
import kotlinx.coroutines.flow.first

@Composable
internal fun CommentThreadEffects(
    runtime: CommentThreadRuntime, input: CommentThreadInput, viewport: CommentThreadViewport,
    allReplies: List<CommentItem>, latestLocalRpid: Long, localRevision: Long,
    navigation: CommentThreadNavigation,
) {
    val listState = runtime.listState
    val comment = input.comment
    val commentOid = input.commentOid
    val commentType = input.commentType
    val end = input.end
    val loading = input.loading
    val focusRpid = viewport.focusRpid
    // 「查看对话」层没有「原评论」「共 N 条评论」两个前导 item。
    val leadingItems = if (input.dialogueRoot == null) 2 else 0
    // 返回键：输入框打开时先交给页面 composer 处理（它注册得更早、优先级更低），
    // 只有没在回复时才由这里关闭展开页。
    val page = LocalVideoPageState.current
    androidx.activity.compose.BackHandler(
        enabled = !page.replyEditing && page.replyTarget.name == null,
    ) { navigation.onDismiss() }

    LaunchedEffect(runtime.controller, listState, commentOid, commentType, comment.rpid, allReplies.size, end, loading) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, count) ->
            if (!end && !loading && allReplies.isNotEmpty() && last >= count - 1) {
                navigation.onLoadMore()
            }
        }
    }

    // 消息页定位到楼中楼：回复列表里找到这条就直接滚过去。
    LaunchedEffect(runtime.controller, comment.rpid, focusRpid, allReplies.size, loading, end) {
        if (focusRpid <= 0L || runtime.transient.consumedFocusRpid == focusRpid) return@LaunchedEffect
        val index = allReplies.indexOfFirst { it.rpid == focusRpid }
        if (index >= 0) {
            runtime.transient.consumedFocusRpid = focusRpid
            // 闪灰放在 finally：滚动期间 allReplies/loading 变化会让这个 effect 重启，
            // 先把“已消费”写掉再滚，闪灰必须无条件执行，否则就会出现偶发不闪。
            try {
                runCatching { listState.animateScrollToItem(index + leadingItems) }
                    .getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it }
            } finally {
                runtime.flash(focusRpid)
            }
        } else if (!end && !loading) {
            navigation.onLoadMore()
        } else if (end && !loading) {
            // 目标回复确实不在列表里（已删除/被折叠）：至少闪一下它所在的根评论楼。
            runtime.transient.consumedFocusRpid = focusRpid
            runtime.flash(comment.rpid)
        }
    }

    // 本地刚发出的回复：直接滚到它并闪灰；回复楼主时定位到末尾，楼内点名保留当前视口。
    val currentReplies by rememberUpdatedState(allReplies)
    LaunchedEffect(runtime.controller, localRevision) {
        if (localRevision == 0L || latestLocalRpid <= 0L) return@LaunchedEffect
        val reply = snapshotFlow { currentReplies.firstOrNull { it.rpid == latestLocalRpid } }
            .first { it != null } ?: return@LaunchedEffect
        val index = currentReplies.indexOfFirst { it.rpid == latestLocalRpid }
        if (index < 0) return@LaunchedEffect
        if (reply.parent == 0L || reply.parent == comment.rpid) {
            try {
                listState.animateScrollToItem(index + leadingItems)
            } finally {
                runtime.flash(latestLocalRpid)
            }
        } else {
            runtime.flash(latestLocalRpid)
        }
    }
}
