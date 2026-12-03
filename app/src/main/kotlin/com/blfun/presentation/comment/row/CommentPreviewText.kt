package com.blfun.ui

import com.blfun.navigateToSpace
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.blfun.core.model.comment.CommentItem
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun androidx.compose.foundation.layout.RowScope.CommentPreviewText(
    reply: CommentItem, liked: Boolean, likeCount: Int, actions: CommentPreviewActions,
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    // B 站给楼中楼回复自动拼「 回复 @某人 :」。折叠预览里把它读成一句话「某某 回复 @某人：…」，
    // 所以这种正文前面不再补名字后的冒号；直接回复楼主时正文没有这段前缀，仍保留「某某：」的写法。
    val trimmedMessage = remember(reply.message) { reply.message.trimStart() }
    val replyPrefix = remember(trimmedMessage) {
        trimmedMessage.startsWith("回复 @") || trimmedMessage.startsWith("回复@")
    }
    // 名字和「回复」之间要有和「回复 @」一样的空隙；顺手把「回复@」规范成「回复 @」。
    val displayMessage = remember(reply.message, trimmedMessage, replyPrefix) {
        if (replyPrefix) {
            " " + trimmedMessage.replaceFirst(Regex("^回复\\s*@"), "回复 @")
        } else {
            reply.message
        }
    }
    EmoteText(
        content = EmoteTextContent(
            text = displayMessage,
            prefix = reply.uname,
            extraEmotes = reply.emotes,
            extraEmoteSizes = reply.emoteSizes,
            mentions = remember(reply.mentions) {
            reply.mentions.associate { it.name to it.mid }
        },
            // 被 @ 的人是大会员时，引用目标用主题色（和大会员名字一致），不要灰/黑。
            vipMentions = remember(reply.mentions) {
            reply.mentions.filter { it.isVip }.map { it.name }.toSet()
        },
        ),
        style = EmoteTextStyle(
            // 楼中楼预览的两条评论深色下固定 80%；浅色不变。
            color = if (colors.background.luminance() < 0.5f)
                colors.onBackground.copy(alpha = 0.8f) else colors.onBackground,
            // 折叠预览的用户名：与是否大会员无关，统一主题色（深色模式 primary 自身已降到 80%）。
            prefixColor = colors.primary,
            fontSize = CommentTypography.previewBodySize,
            lineHeight = CommentTypography.previewLineHeight,
            prefixFontSize = CommentTypography.previewNameSize,
            fontWeight = FontWeight.Normal,
            // 预览里的 @（含“回复 @某人”）也统一主题色。
            mentionColor = colors.primary,
            replyTargetMentionColor = if (replyPrefix) colors.primary else null,
            vipMentionColor = colors.primary,
            trailingWidth = 26.sp,
        ),
        modifier = Modifier.weight(1f),
        decorations = EmoteTextDecorations(
            prefixColon = !replyPrefix,
            prefixBadge = if (reply.isUp) {
            { UpBadge() }
        } else {
            null
        },
            trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // UP 赞过：放在正文右侧（主题色，深色模式自动 80% 不透明度）。
                if (reply.upLiked) {
                    UpActionBadge("UP赞过", Modifier.offset(y = (-1).dp))
                }
            }
        },
            // 折叠预览里作者名也是入口：点名字直接进主页，和主评论行一致。
            onPrefixClick = if (reply.mid > 0L) {
                { navigateToSpace(context, reply.mid) }
            } else {
                null
            },
        ),
        onMentionClick = { mid ->
            if (mid > 0L) {
                navigateToSpace(context, mid)
            }
        },
        onSeek = actions.onSeek,
    )
}
