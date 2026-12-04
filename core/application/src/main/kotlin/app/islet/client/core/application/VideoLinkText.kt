package app.islet.client.core.application

import app.islet.client.core.domain.videoLinkTokens
import app.islet.client.core.domain.isVideoLinkToken
import app.islet.client.core.common.UrlPattern
import app.islet.client.core.common.trimUrlTrailing
import app.islet.client.core.model.video.ResolvedVideoLink

val videoTextUrls get() = UrlPattern
fun trimVideoTextToken(raw: String) = trimUrlTrailing(raw)
fun videoTextTokens(text: String) = videoLinkTokens(text)
fun isBiliVideoTextToken(token: String) = isVideoLinkToken(token)
fun displayVideoTextToken(token: String, resolved: Map<String, ResolvedVideoLink>) = resolved[token]?.title ?: token
fun videoTextClickBvid(token: String, resolved: Map<String, ResolvedVideoLink>): String? = resolved[token]?.bvid
    ?: if (token.startsWith("BV", ignoreCase = true)) "BV" + token.substring(2) else null
