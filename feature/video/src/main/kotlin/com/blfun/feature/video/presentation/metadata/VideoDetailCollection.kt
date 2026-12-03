package com.blfun.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blfun.core.model.video.VideoDetail
import com.blfun.core.model.video.VideoPage

/**
 * 合集区（PiliPlus SeasonPanel 方案）：详情内只留一条紧凑横栏，
 * 点击弹出整表选集面板；不再内嵌展开列表。
 */
internal fun androidx.compose.foundation.lazy.LazyListScope.videoDetailCollection(
    detail: VideoDetail?, seasonFav: Boolean?, metaReady: Boolean, currentCid: Long,
    onToggleSeasonFav: () -> Unit, onPage: (VideoPage) -> Unit,
    slots: VideoDetailTailSlots, maxSheetHeight: androidx.compose.ui.unit.Dp,
) {
    // 首屏加载统一由元信息区的一个加载图标承担，这里不再重复出现。
    if (detail == null || !metaReady) {
        return
    }
    if (detail.episodes.size > 1) {
        item(key = "collection-card") {
            var open by remember { mutableStateOf(false) }
            val currentIndex = detail.episodes.indexOfFirst { it.cid == currentCid }
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            ) {
                VideoCollectionBar(
                    title = detail.seasonTitle.ifBlank { detail.title },
                    count = detail.episodes.size,
                    currentIndex = currentIndex.coerceAtLeast(0),
                    expanded = open,
                    seasonFav = seasonFav,
                    onToggleSeasonFav = onToggleSeasonFav,
                    onClick = { open = true },
                )
            }
            VideoCollectionSheet(
                show = open,
                title = detail.seasonTitle.ifBlank { detail.title },
                episodes = detail.episodes,
                currentCid = currentCid,
                onDismiss = { open = false },
                onSelect = { episode ->
                    open = false
                    val index = detail.episodes.indexOf(episode).coerceAtLeast(0)
                    onPage(episode.toVideoPage(index))
                },
                cover = slots.cover,
                maxBodyHeight = maxSheetHeight,
            )
        }
    }
}
