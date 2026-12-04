package app.islet.client.feature.comment.application
import app.islet.client.core.application.CommentLikeStore
import app.islet.client.core.domain.CommentAiBlockConfig
import app.islet.client.core.domain.CommentContentRepository
import app.islet.client.core.domain.CommentImageRepository
import app.islet.client.core.domain.CommentQuery

/** 评论和楼中楼取得独立控制器，共享的只有账号内点赞快照。 */
internal class CommentStateFactory(
    private val content: CommentContentRepository,
    private val images: CommentImageRepository,
    private val likes: CommentLikeStore,
    /** 每次拉取时读取当前屏蔽设置，改设置后下一次翻页/刷新即生效，不做组合期快照。 */
    private val blockConfig: () -> CommentAiBlockConfig = { CommentAiBlockConfig() },
) {
    fun list(query: CommentQuery) = CommentListStateHolder(content, query, blockConfig)
    fun actions(query: CommentQuery) = CommentActionsStateHolder(content, query, likes)
    fun composer() = CommentComposerStateHolder(images)
}
