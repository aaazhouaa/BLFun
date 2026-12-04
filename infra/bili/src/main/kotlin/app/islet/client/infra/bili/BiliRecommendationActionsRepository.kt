package app.islet.client.infra.bili

import app.islet.client.core.domain.RecommendationActionsRepository
import app.islet.client.core.model.video.RecommendationReason
import app.islet.client.core.model.video.VideoItem

class BiliRecommendationActionsRepository(
    private val watchLater: suspend (Long) -> Boolean,
    private val feedback: suspend (VideoItem, RecommendationReason) -> Unit,
    private val cancelFeedback: suspend (VideoItem, RecommendationReason) -> Unit,
) : RecommendationActionsRepository {
    override suspend fun addWatchLater(aid: Long) = biliOutcome { watchLater(aid) }
    override suspend fun dislike(video: VideoItem, reason: RecommendationReason) = biliOutcome { feedback(video, reason) }
    override suspend fun cancelDislike(video: VideoItem, reason: RecommendationReason) =
        biliOutcome { cancelFeedback(video, reason) }
}
