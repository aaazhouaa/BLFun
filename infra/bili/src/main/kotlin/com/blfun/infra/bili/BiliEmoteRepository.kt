package com.blfun.infra.bili

import com.blfun.core.domain.EmoteRepository

class BiliEmoteRepository(private val backend: BiliBackend) : EmoteRepository {
    override suspend fun replyEmotes() = biliOutcome { backend.replyEmotes() }
}
