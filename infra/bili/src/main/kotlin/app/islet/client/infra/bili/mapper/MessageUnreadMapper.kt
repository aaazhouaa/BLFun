package app.islet.client.infra.bili.mapper

import app.islet.client.core.model.message.*
import app.islet.client.core.domain.*
import app.islet.client.infra.bili.cancellableCatching
import app.islet.client.infra.bili.decodeSharedVideo
import app.islet.client.infra.bili.biliAvatar as avatar
import org.json.JSONObject

internal fun mapFeedUnreadCounts(data: JSONObject): Map<String, Int> =
    listOf("reply", "at", "like", "sys_msg").associateWith { data.optInt(it).coerceAtLeast(0) }

internal fun mapTotalUnread(privateData: JSONObject, feed: JSONObject): Int =
    listOf("follow_unread", "unfollow_unread").sumOf { privateData.optInt(it).coerceAtLeast(0) } +
        listOf("at", "like", "reply", "sys_msg").sumOf { feed.optInt(it).coerceAtLeast(0) }
