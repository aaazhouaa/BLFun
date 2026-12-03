package com.blfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blfun.core.model.comment.CommentItem
import com.aritxonly.teak.common.icons.AppGlyph
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 回复行下方的「查看对话」。
 *
 * 与官方/PiliPlus 一致：只有回答了楼里某个人的回复才给入口（`parent != root`），
 * 直接回答楼主的回复本身就是那条对话链的开头，再给入口没有意义。
 */
internal fun showsViewDialog(reply: CommentItem): Boolean =
    reply.parent > 0L && reply.root > 0L && reply.parent != reply.root

@Composable
internal fun CommentPreviewDialogLink(
    reply: CommentItem,
    actions: CommentPreviewActions,
    modifier: Modifier = Modifier,
) {
    if (!showsViewDialog(reply)) return
    val onClick = actions.onViewDialog ?: return
    val tint = MiuixTheme.colorScheme.onBackgroundVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(interactionSource = null, indication = null) { onClick(reply) }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("查看对话", color = tint, fontSize = 11.sp)
        Spacer(Modifier.width(2.dp))
        AppGlyph(MiuixIcons.Basic.ArrowRight, size = 10.dp, tint = tint)
    }
}
