package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.video.ResolvedVideoLink

interface VideoLinkTitleRepository { suspend fun resolve(token: String): Outcome<ResolvedVideoLink?> }
