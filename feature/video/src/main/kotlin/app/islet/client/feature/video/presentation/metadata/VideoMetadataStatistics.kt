package app.islet.client.feature.video.presentation

import app.islet.client.core.common.formatCount
import app.islet.client.core.common.formatDateTime

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoMetadataTitle(content: VideoMetadataContent, description: VideoDescriptionStateHolder) {
    val colors = MiuixTheme.colorScheme
    val detail = content.detail
    val video = content.video
    // 标题栏整行可点：标题可能只有两三个字，只把热区放在文字上很难点中。
    // 标题在 SelectionContainer 里，普通点击会被文本自身的链接/选择手势先吃掉，
    // 所以在 Initial 阶段自己判定：只把「短按抬手」这一种情况消费掉，
    // 长按与滑动完全不消费，选择/复制能力原样保留。
    // expandable 进 key：不可展开时根本不注册手势，状态变化后要重建手势块。
    Box(
        Modifier
            .fillMaxWidth()
            .pointerInput(description.expandable) {
                // 不足两行且无标签时简介没有折叠态，点标题不该有任何反馈。
                if (!description.expandable) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val start = down.position
                    val downAt = System.currentTimeMillis()
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            // 抬手时再判一次时长：按住超过长按阈值（默认 500ms）的事件已经属于
                            // 文本选择，若在这里消费会和选择手势抢同一次抬手。
                            if (!moved &&
                                System.currentTimeMillis() - downAt < viewConfiguration.longPressTimeoutMillis
                            ) {
                                change.consume()
                                description.toggle()
                            }
                            break
                        }
                        if ((change.position - start).getDistance() > viewConfiguration.touchSlop) {
                            moved = true
                        }
                    }
                }
            },
    ) {
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                text = detail?.title ?: video.title,
                color = colors.onBackground,
                fontSize = 17.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun VideoMetadataStatistics(content: VideoMetadataContent, slots: VideoMetadataSlots) {
    val colors = MiuixTheme.colorScheme
    val detail = content.detail
    val video = content.video
    val onlineCount = content.onlineCount
    val onlineText = content.onlineText
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            slots.metric(true, colors.onBackgroundVariant, 14.dp)
            Spacer(Modifier.width(3.dp))
            Text(formatCount(detail?.play ?: video.play.toLong()),
                color = colors.onBackgroundVariant, fontSize = 12.sp, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            slots.metric(false, colors.onBackgroundVariant, 14.dp)
            Spacer(Modifier.width(3.dp))
            Text(formatCount(detail?.danmaku ?: video.danmaku.toLong()),
                color = colors.onBackgroundVariant, fontSize = 12.sp, maxLines = 1)
        }
        detail?.pubdate?.takeIf { it > 0 }?.let {
            Text(formatDateTime(it), color = colors.onBackgroundVariant,
                fontSize = 12.sp, maxLines = 1)
        }
        if (onlineCount > 0 || onlineText.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppGlyph(LucideIcons.Users, colors.onBackgroundVariant, size = 12.dp)
                Spacer(Modifier.width(3.dp))
                Text("${onlineText.ifBlank { formatCount(onlineCount) }} 人",
                    color = colors.onBackgroundVariant, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}
