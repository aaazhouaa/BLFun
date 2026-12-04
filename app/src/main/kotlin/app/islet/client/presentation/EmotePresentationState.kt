package app.islet.client.presentation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.islet.client.core.application.EmoteStore
import app.islet.client.core.model.comment.EmoteItem
import kotlinx.coroutines.*

/** 与原来的独立字段一样观察，加载标记变化不重组所有正文。 */
internal class EmotePresentationState(private val store: EmoteStore, scope: CoroutineScope) {
    var items by mutableStateOf<List<EmoteItem>>(store.state.value.items)
        private set
    var byText by mutableStateOf(store.state.value.byText)
        private set
    /** 与 [byText] 同键的表情尺寸；正文渲染靠它区分大表情。 */
    var sizeByText by mutableStateOf(store.state.value.sizeByText)
        private set
    init { scope.launch(start = CoroutineStart.UNDISPATCHED) { store.state.collect { refresh() } } }
    private fun refresh() {
        items = store.state.value.items
        byText = store.state.value.byText
        sizeByText = store.state.value.sizeByText
    }
    suspend fun ensure() { store.ensure(); refresh() }
}
