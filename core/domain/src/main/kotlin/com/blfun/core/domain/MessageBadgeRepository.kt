package com.blfun.core.domain

import com.blfun.core.common.Outcome

fun interface MessageBadgeRepository {
    suspend fun unreadCount(): Outcome<Int>
}
