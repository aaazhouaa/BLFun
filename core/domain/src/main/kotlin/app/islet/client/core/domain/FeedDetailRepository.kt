package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.feed.FeedItem

interface FeedDetailRepository {
    suspend fun detail(id: String): Outcome<FeedItem?>
    suspend fun userIpLocation(mid: Long): Outcome<String>
    suspend fun like(id: String, liked: Boolean): Outcome<Boolean>
}
