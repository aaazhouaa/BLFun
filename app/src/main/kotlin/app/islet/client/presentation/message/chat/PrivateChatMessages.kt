package app.islet.client
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import app.islet.client.core.model.message.MessageSession

@Composable
internal fun PrivateChatMessages(
    content: app.islet.client.feature.message.application.PrivateChatUiState,
    session: MessageSession, listState: LazyListState, onRetry: () -> Unit, onHistory: () -> Unit,
) {
    if (content.loading) PrivateChatLoading()
    else if (content.loadError) PrivateChatLoadError(content.loadErrorText, onRetry)
    else PrivateChatMessageList(content, session, listState, onHistory)
}
