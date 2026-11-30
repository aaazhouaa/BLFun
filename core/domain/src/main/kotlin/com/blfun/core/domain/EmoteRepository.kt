package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.comment.EmoteItem

interface EmoteRepository { suspend fun replyEmotes(): Outcome<List<EmoteItem>> }
