package com.blfun.infra.bili

import com.blfun.core.domain.MessageBadgeRepository

class BiliMessageBadgeRepository(private val load: suspend () -> Int) : MessageBadgeRepository {
    override suspend fun unreadCount() = biliOutcome { load() }
}
