package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.comment.EmoteItem

interface EmoteRepository { suspend fun replyEmotes(): Outcome<List<EmoteItem>> }
