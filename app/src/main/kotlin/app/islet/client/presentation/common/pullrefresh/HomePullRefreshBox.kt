package app.islet.client.presentation.common.pullrefresh
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.islet.client.feature.home.presentation.PullRefreshSession
import app.islet.client.feature.home.presentation.PullRefreshSettleEffect
import app.islet.client.feature.home.presentation.RefreshToTopEffect
import app.islet.client.feature.home.presentation.rememberPullRefreshHaptic
import app.islet.client.ui.HomePullIndicator
import kotlin.math.roundToInt

/**
 * 首页同款下拉刷新外壳：[PullRefreshSession] + App 层小电视 + 回顶/收尾时序。
 *
 * 消息等独立 Activity 页没有主壳的 `MainHomeChrome`，所以由这个外壳自己画小电视；
 * 手势、阻尼、阈值、收尾时序仍走首页那一份实现，不再各页用 M3 的 PullToRefreshBox。
 *
 * [content] 拿到的是已经挂好下拉位移和 nestedScroll 的 Modifier，页面直接交给自己的列表。
 */
@Composable
internal fun HomePullRefreshBox(
    refreshing: Boolean,
    topPadding: Dp,
    canScrollBackward: () -> Boolean,
    isAtTop: () -> Boolean,
    scrollToTop: suspend () -> Unit,
    onRefresh: suspend () -> Unit,
    modifier: Modifier = Modifier,
    refreshRequest: Int = 0,
    content: @Composable (Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val offsetPx = remember { mutableFloatStateOf(0f) }
    // 只在真的有下拉位移（或刷新中）时组合指示器；derivedStateOf 避免拖动时逐帧重组。
    val indicatorVisible by remember { derivedStateOf { offsetPx.floatValue > 1f } }
    val latestRefreshing by rememberUpdatedState(refreshing)
    val latestCanScrollBackward by rememberUpdatedState(canScrollBackward)
    val latestOnRefresh by rememberUpdatedState(onRefresh)
    val pullHaptic = rememberPullRefreshHaptic()
    val session = remember(density) {
        PullRefreshSession(
            thresholdPx = with(density) { 50.dp.toPx() },
            maxPullPx = with(density) { 260.dp.toPx() },
            density = density,
            onThreshold = pullHaptic,
            currentOffset = { offsetPx.floatValue },
            onPull = { px, _, _ -> offsetPx.floatValue = px },
            canScrollBackward = { latestCanScrollBackward() },
            isRefreshing = { latestRefreshing },
            onRefresh = { latestOnRefresh() },
        )
    }
    // “再点一次当前入口”的回顶刷新；消息页目前没有这个入口，默认 request=0 不触发。
    RefreshToTopEffect(
        request = refreshRequest,
        pullThresholdPx = session.thresholdPx,
        animatePull = { target, duration -> session.animatePullTo(target, duration) },
        isBusy = { latestRefreshing },
        onPulling = { _ -> },
        isAtTop = isAtTop,
        scrollToTop = scrollToTop,
        refresh = { latestOnRefresh() },
    )
    PullRefreshSettleEffect(
        refreshing = refreshing,
        currentOffset = { offsetPx.floatValue },
        onSettledStart = {},
        animatePull = { target, duration -> session.animatePullTo(target, duration) },
    )
    Box(modifier) {
        content(
            Modifier
                .offset { IntOffset(0, offsetPx.floatValue.roundToInt()) }
                .nestedScroll(session.connection()),
        )
        // 圆弧按本页阈值归一化，阈值改大改小都跟着走。
        if (latestRefreshing || indicatorVisible) {
            HomePullIndicator(
                fraction = { offsetPx.floatValue / session.thresholdPx },
                refreshing = { latestRefreshing },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = topPadding),
            )
        }
    }
}
