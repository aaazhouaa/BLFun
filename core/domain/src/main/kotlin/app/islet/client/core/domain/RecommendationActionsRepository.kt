package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.video.RecommendationReason
import app.islet.client.core.model.video.VideoItem

interface RecommendationActionsRepository {
    suspend fun addWatchLater(aid: Long): Outcome<Boolean>
    suspend fun dislike(video: VideoItem, reason: RecommendationReason): Outcome<Unit>

    /** 撤销上一次“不感兴趣”反馈；App 推荐走 `/x/feed/dislike/cancel`。 */
    suspend fun cancelDislike(video: VideoItem, reason: RecommendationReason): Outcome<Unit>
}
