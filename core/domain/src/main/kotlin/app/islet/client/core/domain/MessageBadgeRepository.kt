package app.islet.client.core.domain

import app.islet.client.core.common.Outcome

fun interface MessageBadgeRepository {
    suspend fun unreadCount(): Outcome<Int>
}
