package app.islet.client.infra.bili

import app.islet.client.core.domain.EmoteRepository

class BiliEmoteRepository(private val backend: BiliBackend) : EmoteRepository {
    override suspend fun replyEmotes() = biliOutcome { backend.replyEmotes() }
}
