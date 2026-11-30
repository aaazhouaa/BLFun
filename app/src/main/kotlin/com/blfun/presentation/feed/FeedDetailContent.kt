package com.blfun

import com.blfun.ui.ActivityDiscOptions
import com.blfun.ui.ActivityPageOptions
import com.blfun.ui.ActivityPageSlots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.theme.LocalTeakContentColors
import com.blfun.core.model.feed.FeedItem
import com.blfun.ui.CommentReplyBar
import com.blfun.ui.LocalVideoPageState
import com.blfun.ui.TeakActivityScaffold

@Composable
internal fun FeedDetailContent(dynamic: FeedItem, onBack: () -> Unit) {
    val pageScope = rememberCoroutineScope()
    val pageState = remember { AppGraph.videoPageState(pageScope) }
    // 楼中楼的页面级覆盖宿主：动态详情的评论页和视频页共用同一套顶层渲染。
    val commentThreadOverlayHost = remember { com.blfun.ui.CommentThreadOverlayHost() }
    CompositionLocalProvider(
        LocalVideoPageState provides pageState,
        com.blfun.ui.LocalCommentThreadOverlayHost provides commentThreadOverlayHost,
    ) {
        TeakActivityScaffold(
            settings = AppGraph.settings,
            onBack = onBack,
            options = ActivityPageOptions(
                title = "动态详情",
            ),
            disc = ActivityDiscOptions(
                discLift = com.blfun.ui.BackgroundDiscDockLift,
                discEndPadding = 0.dp,
            ),
            slots = ActivityPageSlots(
                overlay = { CommentReplyBar(modifier = Modifier.align(Alignment.BottomCenter)) },
                // 楼中楼画在页面最顶层：动态详情没有 Tab 条，但回复条同样会压住输入框。
                topOverlay = { com.blfun.ui.CommentThreadOverlaySlot() },
            ),
        ) {
            // 和视频详情同款平铺底色：评论区、折叠回复的分组灰都基于这份白色，
            // 不然页面会落回外壳的 grouped 灰，折叠回复和背景同色看不见。
            Box(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background)) {
                FeedDetailScreen(dynamic = dynamic, onBack = onBack)
            }
        }
    }
}
