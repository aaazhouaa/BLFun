package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.video.VideoItem
import app.islet.client.core.model.feed.FeedPage

interface FeedRepository {
    suspend fun recommend(page: Int): Outcome<List<VideoItem>>
    suspend fun dynamics(offset: String): Outcome<FeedPage>
}
