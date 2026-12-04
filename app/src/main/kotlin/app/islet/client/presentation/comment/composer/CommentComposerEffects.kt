package app.islet.client.ui
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.islet.client.feature.comment.application.CommentComposerStateHolder
import kotlinx.coroutines.delay

@Composable
internal fun CommentComposerEffects(
    page: VideoPagePresentationState, controller: CommentComposerStateHolder, actions: CommentComposerActions,
    auxiliary: Boolean, pickerActive: Boolean = false,
) {
    // 先消费请求，延迟聚焦期间不要改动 key；保留原 60ms 和重复请求幂等规则。
    LaunchedEffect(controller, page.requestReplyFocus) {
        val tick = page.requestReplyFocus
        if (tick == 0 || tick == page.consumedReplyFocus) return@LaunchedEffect
        page.consumedReplyFocus = tick
        delay(60)
        actions.focusReply()
    }
    LaunchedEffect(controller, page.dismissReply) {
        val tick = page.dismissReply
        if (tick == 0 || tick == page.consumedDismissReply) return@LaunchedEffect
        page.consumedDismissReply = tick
        // 点空白处：和返回键同一条路径，输入栏整体退出。
        actions.exit()
    }
    // 按回复对象记忆草稿（issue #144）：同一个视频里给 A 打了一半，转去回 B 再回来回 A，
    // 输入框要把上次对 A 写的内容捞回来。
    val targetName = page.replyTarget.name
    val targetMid = page.replyTarget.mid
    val targetRoot = page.replyTarget.root
    val targetParent = page.replyTarget.parent
    LaunchedEffect(controller, targetName, targetMid, targetRoot, targetParent) {
        controller.bindTarget(if (targetName != null) "$targetRoot:$targetParent:$targetMid" else "root")
    }
    // 所有收起入口（空白点击、返回键、键盘被返回键收起）都只发这一个请求，
    // 由上面的 LaunchedEffect 统一执行 exit()，动画和收尾时序不会分叉。
    val requestExit: () -> Unit = { page.dismissReply++ }
    ComposerImeDismissEffect(page.replyEditing, auxiliary, pickerActive, requestExit)
    // 返回键和「点空白处」完全对齐：清草稿、清图片、清回复对象、收键盘。
    BackHandler(enabled = page.replyEditing || page.replyTarget.name != null) {
        requestExit()
    }
    DisposableEffect(controller, page) { onDispose { page.replyEditing = false } }
}