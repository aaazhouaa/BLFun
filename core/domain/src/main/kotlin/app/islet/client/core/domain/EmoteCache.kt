package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.comment.EmoteItem

data class CachedEmotes(val items: List<EmoteItem>, val savedAt: Long)

interface EmoteCache {
    suspend fun read(accountId: Long): Outcome<CachedEmotes?>
    suspend fun write(accountId: Long, snapshot: CachedEmotes): Outcome<Unit>
}
