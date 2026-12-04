package app.islet.client.feature.video.presentation

import app.islet.client.core.common.formatDuration

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.icons.AppGlyph
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.NotificationFill
import top.yukonga.miuix.kmp.icon.glass.NotificationMuted
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EpisodesPanel(
    info: FullscreenPlayerInfo,
    actions: FullscreenActions,
    onClose: () -> Unit,
    accentColor: Color,
) {

    val currentIndex = info.pages.indexOfFirst { it.cid == info.currentCid }
    PanelCard(
        title = if (info.collectionTitle.isNotBlank()) "合集" else "选集",
        titleTrailing = {
            // 订阅按钮只对 UGC 合集出现；seasonFav 为 null 表示未登录 / 非合集 / 还没读到。
            val seasonFav = info.seasonFav
            if (seasonFav != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(interactionSource = null, indication = null) { actions.onToggleSeasonFav() },
                    contentAlignment = Alignment.Center,
                ) {
                    AppGlyph(
                        icon = if (seasonFav) MiuixIcons.Glass.NotificationMuted else MiuixIcons.Glass.NotificationFill,
                        tint = if (seasonFav) Color.White.copy(alpha = 0.55f) else accentColor,
                        size = 18.dp,
                        contentDescription = if (seasonFav) "取消订阅合集" else "订阅合集",
                    )
                }
            }
            if (currentIndex >= 0) {
                Text(
                    text = "当前第${currentIndex + 1}P",
                    // 用主题色而非传入 accentColor：主题色在深色下已统一压到 80%，不再手算 alpha。
                    color = MiuixTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
    ) {
        Text(
            text = if (info.pages.size <= 1) "当前视频为单集" else "共 ${info.pages.size} 集",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(8.dp))
        val listState = rememberLazyListState()
        // 打开面板时把当前集摆在正中：先滚到它，等布局出来再回退半个视口。
        LaunchedEffect(currentIndex, info.pages.size) {
            if (currentIndex < 0) return@LaunchedEffect
            listState.scrollToItem(currentIndex)
            val layout = snapshotFlow { listState.layoutInfo }
                .first { it.visibleItemsInfo.isNotEmpty() }
            val item = layout.visibleItemsInfo.firstOrNull { it.index == currentIndex }
                ?: layout.visibleItemsInfo.first()
            val offset = ((layout.viewportSize.height - item.size) / 2).coerceAtLeast(0)
            if (offset > 0) listState.scrollToItem(currentIndex, -offset)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
        ) {
            itemsIndexed(
                items = info.pages,
                key = { index, _ -> "episode-$index" },
            ) { index, page ->
                val active = page.cid == info.currentCid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) accentColor.copy(alpha = 0.18f) else Color.Transparent,
                        )
                        .clickable(interactionSource = null, indication = null) {
                            actions.onPageSelected(page)
                            onClose()
                        }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        // 无封面，序号落在行首：只留数字，用主题色。
                        text = "${index + 1}",
                        color = MiuixTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        modifier = Modifier.width(34.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            // 序号已在行首单独显示，这里不再重复号数。
                            text = page.part.ifBlank { "未命名" },
                            color = if (active) accentColor else Color.White,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatDuration(page.duration),
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 10.sp,
                        )
                    }
                    if (active) {
                        Text("播放中", color = accentColor, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
