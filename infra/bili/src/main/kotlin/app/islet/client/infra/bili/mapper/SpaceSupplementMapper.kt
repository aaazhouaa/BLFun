package app.islet.client.infra.bili.mapper

import app.islet.client.core.model.user.*
import app.islet.client.core.model.video.*
import app.islet.client.core.model.feed.*
import app.islet.client.infra.bili.biliImage as image
import app.islet.client.infra.bili.biliAvatar as avatar
import app.islet.client.infra.bili.parseBiliDurationText as parseDurationText
import org.json.JSONArray
import org.json.JSONObject

internal fun readSpaceBrief(data: JSONObject): Pair<String, String>? {
    val name = data.s("name")
    return if (name.isBlank()) null else name to avatar(data.s("face"), 120)
}

/**
 * 空间 IP 属地只出现在 App 聚合接口 `/x/v2/space` 的 `card.space_tag[]` 里，
 * 网页的 `acc/info` 始终不返回该字段。`space_tag` 为空时再读 `space_tag_bottom`
 * （两者承载同一份展示数据，按客户端顺序取第一个 location 项）。
 */
internal fun readSpaceIpLocation(appSpace: JSONObject?): String {
    val card = appSpace?.optJSONObject("card") ?: return ""
    fun firstLocation(tags: JSONArray?): String =
        tags.objects().firstOrNull { it.s("type") == "location" }?.s("title").orEmpty()
    return firstLocation(card.optJSONArray("space_tag")).ifBlank {
        firstLocation(card.optJSONArray("space_tag_bottom"))
    }
}

internal fun readSpaceVideoCount(data: JSONObject): Long = data.l("video")
internal fun readSpaceLikeCount(data: JSONObject?): Long = data?.l("likes") ?: 0L
