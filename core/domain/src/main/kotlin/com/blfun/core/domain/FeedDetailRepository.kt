package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.feed.FeedItem

interface FeedDetailRepository {
    suspend fun detail(id: String): Outcome<FeedItem?>
    suspend fun userIpLocation(mid: Long): Outcome<String>
    suspend fun like(id: String, liked: Boolean): Outcome<Boolean>
}
