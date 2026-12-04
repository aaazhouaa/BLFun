package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.video.ResolvedVideoLink

interface VideoLinkTitleRepository { suspend fun resolve(token: String): Outcome<ResolvedVideoLink?> }
