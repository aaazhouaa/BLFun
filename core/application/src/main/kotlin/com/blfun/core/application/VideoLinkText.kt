package com.blfun.core.application

import com.blfun.core.domain.videoLinkTokens
import com.blfun.core.domain.isVideoLinkToken
import com.blfun.core.common.UrlPattern
import com.blfun.core.common.trimUrlTrailing
import com.blfun.core.model.video.ResolvedVideoLink

val videoTextUrls get() = UrlPattern
fun trimVideoTextToken(raw: String) = trimUrlTrailing(raw)
fun videoTextTokens(text: String) = videoLinkTokens(text)
fun isBiliVideoTextToken(token: String) = isVideoLinkToken(token)
fun displayVideoTextToken(token: String, resolved: Map<String, ResolvedVideoLink>) = resolved[token]?.title ?: token
fun videoTextClickBvid(token: String, resolved: Map<String, ResolvedVideoLink>): String? = resolved[token]?.bvid
    ?: if (token.startsWith("BV", ignoreCase = true)) "BV" + token.substring(2) else null
