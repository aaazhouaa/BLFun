package app.islet.client.ui
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import app.islet.client.core.model.video.VideoItem
import app.islet.client.feature.library.application.*
internal class LibraryPresentationStateHolder(chrome: PageChromePresentationState) {
    var consumedScrollTop by mutableIntStateOf(chrome.scrollTopRequest)
    var consumedBatch by mutableIntStateOf(chrome.batchRequest)
    var consumedSearch by mutableIntStateOf(chrome.searchRequest)
    var consumedBatchAction by mutableIntStateOf(chrome.batchActionRequest)
    var scrollTopTick by mutableIntStateOf(0)
    /** 长按/省略号打开的操作菜单目标；null 表示不显示。 */
    var sheetVideo by mutableStateOf<VideoItem?>(null)
    /** 菜单锚点（卡片窗口坐标）。 */
    var sheetAnchor by mutableStateOf(Rect.Zero)
    /** 已点「删除」但还没确认的目标：非空时页面弹二次确认。 */
    var pendingDeleteVideos by mutableStateOf<LibraryDeleteSelection?>(null)
}

/** 单个分类页的「回到顶部」消费进度。 */
internal class LibraryGridPresentationStateHolder(tick: Int) { var seenScrollTop by mutableIntStateOf(tick) }
