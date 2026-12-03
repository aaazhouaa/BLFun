package com.blfun.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.theme.TeakUiStyle
import com.blfun.core.common.messageOr
import com.blfun.core.model.video.SubscribedSeason
import com.blfun.core.model.video.VideoItem
import com.blfun.feature.mine.application.SubscribedSeasonsState
import com.blfun.feature.mine.application.SubscribedSeasonsStateHolder
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「我的订阅」页：先展示订阅合集网格，点进某个合集后在同一页面内换成该合集的视频列表。
 *
 * 合集详情只作为这一层页面的子视图，不另开 Activity：返回键回网格，
 * 与「我的」-> 订阅列表这个入口语义一致。
 */
@Composable
internal fun SubscribedSeasonsScreen(
    controller: SubscribedSeasonsStateHolder,
    mid: Long,
    loggedIn: Boolean,
    onOpenVideo: (VideoItem) -> Unit,
) {
    if (!loggedIn) {
        SubscriptionMessage("登录后可以查看已订阅的合集")
        return
    }
    val state by controller.state.collectAsState()
    val videos by controller.videos.collectAsState()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var opened by remember { mutableStateOf<SubscribedSeason?>(null) }
    var pendingUnsubscribe by remember { mutableStateOf<SubscribedSeason?>(null) }

    LaunchedEffect(mid) { controller.load(mid) }

    val open = opened
    if (open == null) {
        SubscribedSeasonGrid(
            state = state,
            onOpen = { season ->
                opened = season
                scope.launch { controller.openSeason(season.seasonId) }
            },
            onMore = { pendingUnsubscribe = it },
            onReload = { scope.launch { controller.load(mid) } },
            onLoadMore = { scope.launch { controller.loadMore(mid) } },
        )
    } else {
        // 只有进到合集详情时接管返回键；网格层交还给 Activity 的返回。
        BackHandler { opened = null }
        SubscribedSeasonVideoList(
            season = open,
            videos = videos.videos,
            error = videos.error?.messageOr("合集加载失败"),
            loading = videos.loading,
            hasMore = videos.hasMore,
            onBack = { opened = null },
            onOpenVideo = onOpenVideo,
            onLoadMore = { scope.launch { controller.loadMoreSeasonVideos() } },
        )
    }

    pendingUnsubscribe?.let { season ->
        UnsubscribeSeasonDialog(
            season = season,
            onDismiss = { pendingUnsubscribe = null },
            onConfirm = {
                pendingUnsubscribe = null
                scope.launch {
                    context.showToast(controller.unsubscribe(season).ifBlank { "已取消订阅" })
                }
            },
        )
    }
}

@Composable
private fun SubscribedSeasonGrid(
    state: SubscribedSeasonsState,
    onOpen: (SubscribedSeason) -> Unit,
    onMore: (SubscribedSeason) -> Unit,
    onReload: () -> Unit,
    onLoadMore: () -> Unit,
) {
    if (!state.ready && state.error != null) {
        SubscriptionMessage(state.error?.messageOr("订阅列表加载失败").orEmpty(), onAction = onReload)
        return
    }
    if (state.ready && state.seasons.isEmpty()) {
        SubscriptionMessage("还没有订阅合集")
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // 与空间页合集卡一致：窄屏两列，宽屏按可用宽度加列。
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val gridState = rememberLazyGridState()
        TrackTeakPageScroll(gridState)
        val inset = TeakUiStyle.design.contentInset(14.dp)
        // Activity 顶栏高 56dp，内容必须从顶栏下沿开始，否则会和返回键叠在一起。
        val topInset = TeakChromeDefaults.TopOverlayHeight + rememberStatusBarTop()
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = inset, end = inset, top = topInset, bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(TeakUiStyle.design.itemSpacing(14.dp, 8.dp)),
        ) {
            if (!state.ready) {
                items(6) { SubscriptionCardSkeleton() }
            } else {
                items(state.seasons, key = { it.seasonId }) { season ->
                    SubscribedSeasonCard(
                        season = season,
                        onClick = { onOpen(season) },
                        onMore = { onMore(season) },
                    )
                }
            }
            if (state.loadingMore) item(key = "more-loading") { MiuixLoadingRow(verticalPadding = 8.dp) }
        }
        if (state.hasMore && !state.loadingMore && state.ready) {
            LoadMoreGridEffect(gridState, onLoadMore)
        }
    }
}

@Composable
private fun SubscribedSeasonVideoList(
    season: SubscribedSeason,
    videos: List<VideoItem>,
    error: String?,
    loading: Boolean,
    hasMore: Boolean,
    onBack: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onLoadMore: () -> Unit,
) {
    if (error != null && videos.isEmpty()) {
        SubscriptionMessage(error, onAction = onLoadMore)
        return
    }
    if (!loading && videos.isEmpty()) {
        SubscriptionMessage("合集里还没有视频")
        return
    }
    val listState = rememberLazyListState()
    TrackTeakPageScroll(listState)
    Column(Modifier.fillMaxSize()) {
        SeasonVideoHeader(season = season, onBack = onBack)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(TeakUiStyle.design.itemSpacing(8.dp)),
        ) {
            items(videos, key = { it.bvid }) { video ->
                SubscribedSeasonVideoRow(video = video) { onOpenVideo(video) }
            }
            if (loading) item(key = "loading") { MiuixLoadingRow(verticalPadding = 8.dp) }
        }
        if (hasMore && !loading) {
            LoadMoreListEffect(listState, onLoadMore)
        }
    }
}

@Composable
private fun SeasonVideoHeader(season: SubscribedSeason, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 合集详情在同一个 Activity 里，也要让出顶栏高度。
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = TeakChromeDefaults.TopOverlayHeight + rememberStatusBarTop(),
                bottom = 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(32.dp).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            AppGlyph(MiuixIcons.ChevronBackward, MiuixTheme.colorScheme.primary, size = 18.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                season.title,
                color = MiuixTheme.colorScheme.onBackground,
                fontSize = 15.sp,
                maxLines = 1,
            )
            Text(
                "${season.count} 个视频 · ${season.upperName}",
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
    }
}

/** 滚动临近末尾时请求下一页；只在快照流变化时触发，不轮询。 */
@Composable
private fun LoadMoreGridEffect(state: androidx.compose.foundation.lazy.grid.LazyGridState, onLoadMore: () -> Unit) {
    LaunchedEffect(state) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { last ->
                val total = state.layoutInfo.totalItemsCount
                if (total > 0 && last >= total - 3) onLoadMore()
            }
    }
}

@Composable
private fun LoadMoreListEffect(state: androidx.compose.foundation.lazy.LazyListState, onLoadMore: () -> Unit) {
    LaunchedEffect(state) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { last ->
                val total = state.layoutInfo.totalItemsCount
                if (total > 0 && last >= total - 3) onLoadMore()
            }
    }
}

@Composable
private fun SubscriptionMessage(text: String, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, color = MiuixTheme.colorScheme.onBackgroundVariant, fontSize = 13.sp)
        if (onAction != null) {
            Text(
                "点击重试",
                color = MiuixTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp).clickable(onClick = onAction),
            )
        }
    }
}

@Composable
private fun SubscriptionCardSkeleton() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(MiuixTheme.colorScheme.surfaceContainer, FeedCardShape),
    )
}

@Composable
private fun UnsubscribeSeasonDialog(
    season: SubscribedSeason,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = { Text("取消订阅合集", fontSize = 17.sp, color = colors.onSurface) },
        text = { Text("确定取消订阅「${season.title}」？", fontSize = 14.sp, color = colors.onSurfaceContainer) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColorsPrimary(), cornerRadius = 18.dp) {
                Text("取消订阅", color = colors.onPrimary)
            }
        },
        dismissButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColorsPrimary(), cornerRadius = 18.dp) {
                Text("再想想", color = colors.onPrimary)
            }
        },
    )
}
