package app.islet.client.ui
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import app.islet.client.feature.video.presentation.VideoActivityLayout
import app.islet.client.feature.video.presentation.VideoActivityPageStateHolder
import app.islet.client.feature.video.presentation.VideoPageTabs

/** 页面拥有状态写入，模块保留原tab布局与TeakUI组件。 */
@Composable
internal fun androidx.compose.foundation.layout.BoxScope.VideoActivityTabs(
    layout: VideoActivityLayout, ui: VideoActivityPageStateHolder,
    pager: androidx.compose.foundation.pager.PagerState, scope: kotlinx.coroutines.CoroutineScope,
) {
    val page = LocalVideoPageState.current
    val settings = page.settings
    VideoPageTabs(layout, { page.playerBottomPx }, pager,
        onSelect = { scope.launch { pager.animateScrollToPage(it) } },
        danmakuOn = settings.danmakuOn,
        onOpenInput = {
            // 上一次关闭如果被切全屏之类打断，收起标记会残留，这里先清掉，避免遮罩不出现。
            page.danmakuInputClosing = false
            ui.danmakuInputOpen.value = true
        },
        onToggleDanmaku = {
            settings.danmakuOn = !settings.danmakuOn
            page.danmakuOn = settings.danmakuOn
        },
        // 设置里关掉时传 0，Tab 标签退回纯「评论」。
        commentCount = if (settings.showCommentCount) ui.commentCount.value else 0L,
    )
}
