package app.islet.client.infra.bili.mapper

import app.islet.client.core.model.comment.*
import app.islet.client.infra.bili.biliImage as image
import app.islet.client.infra.bili.biliAvatar as avatar
import org.json.JSONObject

internal fun parseComment(
    reply: JSONObject,
    upMid: Long,
    top: Boolean,
    depth: Int = 0,
): CommentItem {
    val member = reply.optJSONObject("member")
    val content = reply.optJSONObject("content")
    val mid = member?.l("mid") ?: 0
    val emotes = mutableMapOf<String, String>()
    val emoteSizes = mutableMapOf<String, Int>()
    content?.optJSONObject("emote")?.let { obj ->
        obj.keys().forEach { rawKey ->
            // 接口里的 key 是 "[doge]"，正文里是 [doge]，统一成不带括号的 "doge"
            val key = rawKey.removeSurrounding("[", "]").trim()
            val emote = obj.optJSONObject(rawKey)
            val url = emote?.s("url").orEmpty()
            if (key.isNotBlank() && url.isNotBlank()) {
                emotes[key] = url
                emoteSizes[key] = emote?.optJSONObject("meta")?.optInt("size", 1) ?: 1
            }
        }
    }
    val pictures = content?.optJSONArray("pictures")?.objects()?.mapNotNull { pic ->
        val url = pic.s("img_src").ifBlank { pic.s("url") }
        if (url.isBlank()) null else image(url, 0)
    }.orEmpty()
    // 正文里 @ 的人。content.at_name_to_mid 以**正文里的名字**为键：改名后正文和键都仍是旧名，
    // 靠它才能让改过名的 @ 既上色又能跳转；没有这张表时才回退到 members 的当前昵称。
    val members = content?.optJSONArray("members")?.objects().orEmpty()
    val vipMids = members.filter { it.optJSONObject("vip")?.optInt("vipStatus", 0) == 1 }
        .mapNotNull { member -> member.l("mid").takeIf { it > 0L } }.toSet()
    val atNames = content?.optJSONObject("at_name_to_mid")
    val mentions = if (atNames != null && atNames.length() > 0) {
        atNames.keys().asSequence().mapNotNull { name ->
            val mentionMid = atNames.optLong(name, 0L)
            if (name.isBlank() || mentionMid <= 0L) null else CommentMention(mentionMid, name, mentionMid in vipMids)
        }.toList()
    } else {
        members.mapNotNull { m ->
            val name = m.s("uname").ifBlank { m.s("name") }
            val memberMid = m.l("mid")
            if (name.isBlank() || memberMid <= 0L) null else CommentMention(memberMid, name, memberMid in vipMids)
        }
    }
    val upAction = reply.optJSONObject("up_action")
    val replyControl = reply.optJSONObject("reply_control")
    // 服务端把可搜索关键词放在 content.jump_url 里，正文拍平成普通文本后只能靠这份表还原可点片段。
    val wordSearches = content?.optJSONObject("jump_url")?.let { urls ->
        urls.keys().asSequence().mapNotNull { text ->
            val entry = urls.optJSONObject(text) ?: return@mapNotNull null
            if (entry.optJSONObject("extra")?.optBoolean("is_word_search", false) != true) return@mapNotNull null
            val keyword = entry.s("title").ifBlank { text }
            if (text.isBlank() || keyword.isBlank()) null
            else CommentWordSearch(text, keyword, entry.optBoolean("match_once", false))
        }.toList()
    }.orEmpty()
    return CommentItem(
        rpid = reply.l("rpid"),
        uname = member?.s("uname").orEmpty(),
        avatar = avatar(member?.s("avatar").orEmpty(), 120),
        message = decodeCommentText(content?.s("message").orEmpty()),
        like = reply.optInt("like", 0),
        ctime = reply.l("ctime"),
        level = member?.optJSONObject("level_info")?.optInt("current_level") ?: 0,
        replyCount = reply.optInt("rcount", 0),
        isUp = upMid > 0 && mid == upMid,
        isTop = top,
        liked = reply.optInt("action", 0) == 1,
        extras = CommentExtras(
            mid = mid,
            oid = reply.l("oid"),
            root = reply.l("root"),
            parent = reply.l("parent"),
            dialog = reply.l("dialog"),
            emotes = emotes,
            emoteSizes = emoteSizes,
            ipLocation = replyControl?.s("location").orEmpty(),
            // UP 主操作标记：老接口在 up_action，新版在 reply_control.up_like / up_reply。
            upLiked = upAction?.optBoolean("like", false) == true ||
                replyControl?.optBoolean("up_like", false) == true,
            upReplied = upAction?.optBoolean("reply", false) == true ||
                replyControl?.optBoolean("up_reply", false) == true,
            isVip = member?.optJSONObject("vip")?.optInt("vipStatus", 0) == 1,
            pictures = pictures,
            mentions = mentions,
            wordSearches = wordSearches,
            previewReplies = if (depth < 1) {
            reply.optJSONArray("replies")?.objects()
                ?.take(3)
                ?.map { parseComment(it, upMid, false, depth + 1) }
                .orEmpty()
        } else {
            emptyList()
        },
        ),
    )
}
