package app.islet.client.ui
import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import app.islet.client.feature.comment.application.CommentComposerStateHolder
import kotlinx.coroutines.*

internal class CommentComposerPresentationStateHolder {
    val focusRequester = FocusRequester()
    var pickerOwner: CommentComposerStateHolder? by mutableStateOf(null)
}
internal data class CommentComposerRuntime(val controller: CommentComposerStateHolder, val scope: CoroutineScope)

@Composable
internal fun rememberCommentComposerRuntime(page: VideoPagePresentationState): CommentComposerRuntime {
    val dependencies = LocalVideoPageState.current.dependencies.comments
    val owner = dependencies.session.identity
    val parent = rememberCoroutineScope()
    val controller = remember(owner, page) { dependencies.controllers.composer() }
    val scope = remember(controller) { CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job])) }
    DisposableEffect(controller) { onDispose { scope.cancel(); controller.close() } }
    return CommentComposerRuntime(controller, scope)
}
