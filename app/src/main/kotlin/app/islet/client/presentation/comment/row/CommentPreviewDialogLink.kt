package app.islet.client.ui
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.islet.client.core.model.comment.CommentItem
import com.aritxonly.teak.common.icons.AppGlyph
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 回复行的「查看对话」链接，与点赞点踩排在同一行。
 *
 * 与官方/PiliPlus 一致：只有回答了楼里某个人的回复才给入口（`parent != root`），
 * 直接回答楼主的回复本身就是那条对话链的开头，再给入口没有意义。
 */
internal fun showsViewDialog(reply: CommentItem): Boolean =
    reply.parent > 0L && reply.root > 0L && reply.parent != reply.root

@Composable
internal fun CommentPreviewDialogLink(reply: CommentItem, actions: CommentPreviewActions) {
    if (!showsViewDialog(reply)) return
    val onClick = actions.onViewDialog ?: return
    val tint = MiuixTheme.colorScheme.onBackgroundVariant
    Row(
        modifier = Modifier
            // 高度锁在点赞图标的 16dp：文字行高一旦走 Material 默认的 24sp，
            // footer 就会被这条链接撑高，同一楼里带链接和不带链接的回复下间距不一致。
            .height(16.dp)
            // 整体下移用 offset 而不是 padding：padding 会把行高从 16dp 撑到 19dp，
            // 正好破坏上面锁住的对齐关系。
            .offset(y = 3.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(interactionSource = null, indication = null) { onClick(reply) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("查看对话", color = tint, fontSize = 12.sp, lineHeight = 12.sp)
        Spacer(Modifier.width(2.dp))
        AppGlyph(MiuixIcons.Basic.ArrowRight, size = 10.dp, tint = tint)
    }
}
