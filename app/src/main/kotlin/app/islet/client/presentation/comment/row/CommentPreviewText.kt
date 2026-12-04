package app.islet.client.ui
import app.islet.client.navigateToSpace
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.islet.client.core.model.comment.CommentItem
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
            // 占位宽度要能装下 4 个汉字加 Latin 的「UP赞过」；只有 upLiked 时才会用到。
            trailingWidth = if (reply.upLiked) 40.sp else 0.sp,
        ),
        modifier = Modifier.weight(1f),
        decorations = EmoteTextDecorations(
            prefixColon = !replyPrefix,
            prefixBadge = if (reply.isUp) {
            { UpBadge() }
        } else {
            null
        },
            // 只有真的需要画「UP赞过」时才占位。
            // 之前无条件传了 trailingContent，富文本一定会插入一个 26sp 宽的 InlineTextContent，
            // 即使里面什么都不画也会占满行尾：短正文被提前挤到下一行，长正文最后一行为它多留一行空白，
            // 这就是“楼中楼预览逆间距忽大忽小”的真因。
            trailingContent = if (reply.upLiked) {
            {
                UpActionBadge("UP赞过")
            }
        } else {
            null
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
