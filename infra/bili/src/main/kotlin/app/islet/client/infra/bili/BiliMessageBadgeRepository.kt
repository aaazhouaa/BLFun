package app.islet.client.infra.bili

import app.islet.client.core.domain.MessageBadgeRepository

class BiliMessageBadgeRepository(private val load: suspend () -> Int) : MessageBadgeRepository {
    override suspend fun unreadCount() = biliOutcome { load() }
}
