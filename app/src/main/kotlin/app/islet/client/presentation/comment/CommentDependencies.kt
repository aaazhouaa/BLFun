package app.islet.client.ui
import app.islet.client.feature.comment.application.CommentStateFactory
import app.islet.client.presentation.CommentLikePresentationState
import app.islet.client.presentation.SessionPresentationStateHolder
import kotlinx.coroutines.flow.StateFlow

/** app组装的评论展示接缝，不存储页面、Activity或另一个登录状态。 */
internal class CommentDependencies(
    val controllers: CommentStateFactory,
    val session: SessionPresentationStateHolder,
    val likes: CommentLikePresentationState,
    val likeGeneration: StateFlow<Long>,
)
