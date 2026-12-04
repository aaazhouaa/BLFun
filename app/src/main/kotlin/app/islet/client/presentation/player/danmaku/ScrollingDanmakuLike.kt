package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import app.islet.client.core.domain.isHighLikeScrollingDanmaku
import app.islet.client.core.model.video.DanmakuItem
import kotlinx.coroutines.delay
import app.islet.client.feature.video.presentation.PlayerDanmakuHit

private const val VOTE_WINDOW_MS = 5_000L

@Composable
internal fun PrefetchScrollingDanmakuVotes(
    items: List<DanmakuItem>, cid: Long, positionMs: () -> Long, hit: PlayerDanmakuHit,
) {
    // 预读当前位置附近的点赞状态，跳播时也只请求新位置附近的条目。
    val windows = remember(items) {
        items.asSequence().filter(::isHighLikeScrollingDanmaku)
            .groupBy({ it.timeMs.coerceAtLeast(0L) / VOTE_WINDOW_MS }, { it.id })
    }
    val position = rememberUpdatedState(positionMs)
    LaunchedEffect(windows, cid, hit) {
        if (windows.isEmpty() || cid <= 0) return@LaunchedEffect
        val requested = mutableSetOf<Long>()
        var lastWindow = -1L
        while (true) {
            val window = position.value().coerceAtLeast(0L) / VOTE_WINDOW_MS
            val loadVotes = hit.loadVotes
            if (window != lastWindow && loadVotes != null) {
                lastWindow = window
                val nearby = (window - 1L..window + 1L).flatMap { windows[it].orEmpty() }
                nearby.filter(requested::add).chunked(20).forEach { loadVotes(it) }
            }
            delay(500L)
        }
    }
}
