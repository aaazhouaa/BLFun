package app.islet.client
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.islet.client.core.model.video.VideoItem
import app.islet.client.feature.home.presentation.HomeFeedState
import app.islet.client.feature.home.presentation.HomeLargeCardAutoPlay
import app.islet.client.feature.home.presentation.HomePresentationHost
import app.islet.client.feature.home.presentation.HomeScreen
import app.islet.client.ui.*
/** 只接线共享UI、平台提示与诊断；首页业务状态/页面由feature模块持有。 */
@Composable
internal fun HomeScreenRoute(
    state: HomeFeedState,
    onOpenVideo: (VideoItem) -> Unit,
    cardStyle: Int = 0,
    interactive: Boolean = true,
    topBarHeight: androidx.compose.ui.unit.Dp = HomeTopBarHeight,
    autoPlay: HomeLargeCardAutoPlay = HomeLargeCardAutoPlay(),
) {
    val context = LocalContext.current
    val host = remember(context, topBarHeight) {
        HomePresentationHost(
            topBarHeight = topBarHeight,
            gridCells = { min, max -> BoundedVideoGridCells(min, max) },
            card = { video, large, cardAutoPlay, onOpen, onLongClick, onMore, morphState, onMorphTrigger ->
                HomeFeedCard(video, large, cardAutoPlay, onOpen, onLongClick, onMore, morphState, onMorphTrigger)
            },
            loading = { color, size -> TeakLoading(color = color, size = size) },
            onMessage = { context.showToast(it) },
            onEnter = { if (BuildConfig.DEBUG) app.islet.client.data.LiveCounters.homeInstances++ },
            onExit = { if (BuildConfig.DEBUG) app.islet.client.data.LiveCounters.homeInstances-- },
        )
    }
    HomeScreen(state, onOpenVideo, cardStyle, autoPlay, host, interactive)
}
