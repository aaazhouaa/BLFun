package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.message.*
import com.blfun.core.model.feed.FeedItem

interface MessageFeedRepository {
    suspend fun page(type: Int, cursor: MessageCursor?): Outcome<MessageFeedPage>
    suspend fun followers(page: Int): Outcome<List<MessageItem>>
    suspend fun follow(mid: Long, follow: Boolean): Outcome<Boolean>
    suspend fun dynamic(id: String): Outcome<FeedItem?>
    suspend fun delete(type: Int?, id: String): Outcome<Unit>
    suspend fun notice(id: String, enabled: Boolean): Outcome<Unit>
}
