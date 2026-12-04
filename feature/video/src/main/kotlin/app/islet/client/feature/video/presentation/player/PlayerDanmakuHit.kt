package app.islet.client.feature.video.presentation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates

/** 以窗口坐标连接手势层和变换后的弹幕层，不向 feature 暴露渲染引擎。 */
class PlayerDanmakuHit {
    val votes = kotlinx.coroutines.flow.MutableStateFlow<Map<Long, app.islet.client.core.domain.DanmakuVote>>(emptyMap())
    val filteredSnapshot = androidx.compose.runtime.mutableStateOf<List<app.islet.client.core.model.video.DanmakuItem>>(emptyList())
    val hotReservationLeadMs = androidx.compose.runtime.mutableLongStateOf(0L)
    val hotPresentation = androidx.compose.runtime.mutableStateOf(HotDanmakuPresentation())
    var loadVotes: (suspend (List<Long>) -> Unit)? = null
    var sendSame: (suspend (String) -> Boolean)? = null
    var like: ((Long) -> Unit)? = null
    var coordinates: LayoutCoordinates? = null
    var captureSpecial: ((Offset) -> PlayerDanmakuPress?)? = null
    var capture: ((Offset) -> PlayerDanmakuPress?)? = null
    fun at(position: Offset): PlayerDanmakuPress? {
        val layout = coordinates?.takeIf { it.isAttached } ?: return null
        val window = layout.localToWindow(position)
        return captureSpecial?.invoke(window) ?: capture?.invoke(window)
    }
}

class PlayerDanmakuPress(val confirm: () -> Unit, val cancel: () -> Unit)
