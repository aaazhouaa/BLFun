package com.blfun.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blfun.feature.home.presentation.pullRefreshReveal

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.FeedIndicators(state: FeedState, statusTop: Dp) {
    // 首页同款下拉小电视：只在真的下拉时出现，不压头像卡片。
    // 淡入按本页阈值归一化，阈值改大改小都跟着走。
    HomePullIndicator(
        reveal = if (state.refreshing) 1f else pullRefreshReveal(state.pullFraction),
        animated = state.refreshing,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = statusTop + FeedTopBarHeight + 4.dp),
    )

    if (state.refreshing && state.items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TeakLoading(size = 44.dp)
        }
    }
}
