package app.islet.client.ui
import app.islet.client.navigateToSpace
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.islet.client.core.model.comment.CommentItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CommentRowAuthor(item: CommentItem) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.isUp) {
                UpBadge()
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = item.uname,
                color = if (item.isVip) colors.primary else colors.onBackgroundVariant,
                fontSize = CommentTypography.authorSize,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                ) {
                    if (item.mid > 0L) {
                        navigateToSpace(context, item.mid)
                    }
                },
            )
            Spacer(Modifier.width(4.dp))
            Image(
                painter = androidx.compose.ui.res.painterResource(
                    id = when (item.level.coerceIn(1, 6)) {
                        1 -> app.islet.client.R.drawable.bili_lv1
                        2 -> app.islet.client.R.drawable.bili_lv2
                        3 -> app.islet.client.R.drawable.bili_lv3
                        4 -> app.islet.client.R.drawable.bili_lv4
                        5 -> app.islet.client.R.drawable.bili_lv5
                        else -> app.islet.client.R.drawable.bili_lv6
                    },
                ),
                contentDescription = null,
                modifier = Modifier
                    .size(width = 22.dp, height = 10.dp)
                    .then(if (colors.background.luminance() < 0.5f) Modifier.alpha(0.5f) else Modifier),
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            // 今年显示 MM-dd，非今年显示 yyyy-MM-dd；放在用户名下面，左对齐。
            // 属地跟在日期后面，用「 · 」分隔。
            text = buildString {
                append(app.islet.client.core.common.formatCommentDate(item.ctime))
                if (item.ipLocation.isNotBlank() && app.islet.client.feature.settings.presentation.LocalSettingsBindings.current.showIpLocation) {
                    append(" · ")
                    append(item.ipLocation.removePrefix("IP属地").trimStart('：', ':', ' '))
                }
            },
            color = colors.onBackgroundVariant,
            fontSize = 11.sp,
            // 行高压到紧贴字体，把日期行向上提，视觉上与用户名的间距减半。
            lineHeight = 12.sp,
        )
    }
}
