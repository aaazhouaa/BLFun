package com.blfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import com.blfun.core.common.formatDuration
import com.blfun.core.model.video.VideoEpisode
import com.blfun.core.model.video.VideoPage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 合集选集面板（PiliPlus EpisodePanel 同款）：底部 sheet 整表列出合集单集，
 * 打开时定位到当前集并居中，顶部提供回顶/回底/定位三个按钮。
 */
@Composable
internal fun VideoCollectionSheet(
    show: Boolean,
    title: String,
    episodes: List<VideoEpisode>,
    currentCid: Long,
    onDismiss: () -> Unit,
    onSelect: (VideoEpisode) -> Unit,
    cover: @Composable (String, Modifier) -> Unit,
    maxBodyHeight: androidx.compose.ui.unit.Dp,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentIndex = episodes.indexOfFirst { it.cid == currentCid }.coerceAtLeast(0)
    // 打开时直接落在当前集附近，和分 P 面板同一套定位行为。
    LaunchedEffect(show) {
        if (show && episodes.isNotEmpty()) {
            listState.scrollToItem(currentIndex)
        }
    }
    val rows = episodes.size.coerceAtLeast(1)
    val listHeight = 79.dp * rows + 8.dp * (rows - 1)
    val contentHeight = 56.dp + listHeight + 32.dp
    MiuixBottomSheet(
        show = show,
        title = "合集 · $title",
        onDismissRequest = onDismiss,
        sheetHeight = SheetHeight.MEDIUM,
        maxBodyHeight = minOf(contentHeight, maxBodyHeight),
        endAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                CollectionScrollButton(LucideIcons.ArrowUpToLine) { scope.launch { listState.animateScrollToItem(0) } }
                CollectionScrollButton(LucideIcons.ArrowDownToLine) {
                    scope.launch { listState.animateScrollToItem(episodes.lastIndex.coerceAtLeast(0)) }
                }
                CollectionScrollButton(LucideIcons.LocateFixedFilled) {
                    scope.launch { listState.animateScrollToItem(currentIndex) }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(episodes, key = { index, episode -> "$index:${episode.cid}" }) { index, episode ->
                VideoCollectionSheetRow(
                    episode = episode,
                    index = index,
                    active = episode.cid == currentCid,
                    onClick = { onSelect(episode) },
                    coverSlot = cover,
                )
            }
        }
    }
}

@Composable
private fun CollectionScrollButton(icon: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 与合集横栏用同一套图标尺寸，面板标题行的三个按钮不再显得细小。
        AppGlyph(icon, MiuixTheme.colorScheme.onBackgroundVariant, size = 22.dp)
    }
}

/** 与分 P 行同构：左边封面，右侧标题 + 序号/时长。 */
@Composable
private fun VideoCollectionSheetRow(
    episode: VideoEpisode,
    index: Int,
    active: Boolean,
    onClick: () -> Unit,
    coverSlot: @Composable (String, Modifier) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (active) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primary.copy(alpha = 0.10f))
                } else Modifier,
            )
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        coverSlot(
            episode.cover,
            Modifier
                .width(112.dp)
                .height(63.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = episode.title,
                color = if (active) colors.primary else colors.onBackground,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append("第${index + 1}个")
                    if (episode.duration > 0) append(" · ${formatDuration(episode.duration)}")
                },
                color = colors.onBackgroundVariant,
                fontSize = 11.5.sp,
                maxLines = 1,
            )
        }
    }
}


/** 供详情尾部调用：把合集单集转成分页模型走统一选集回调。 */
internal fun VideoEpisode.toVideoPage(index: Int): VideoPage = VideoPage(
    cid = cid,
    page = index + 1,
    part = title,
    duration = duration,
)
