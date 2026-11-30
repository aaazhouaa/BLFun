package com.blfun.infra.bili.mapper

import com.blfun.core.model.video.VideoItemExtras
import org.json.JSONObject
import com.blfun.core.model.feed.*
import com.blfun.core.model.video.*
import com.blfun.infra.bili.biliImage as image
import com.blfun.infra.bili.biliAvatar as avatar
import com.blfun.infra.bili.parseBiliCountText as parseCountText
import com.blfun.infra.bili.parseBiliDurationText as parseDurationText
import com.blfun.infra.bili.cancellableCatching

internal fun parseFeedVideo(archive: JSONObject?, ugcSeason: JSONObject?, author: JSONObject): VideoItem? {
    return archive?.let {
        VideoItem(
            bvid = it.s("bvid"),
            aid = it.l("aid"),
            title = it.s("title"),
            cover = image(it.s("cover"), 480),
            ownerName = author.s("name"),
            ownerFace = avatar(author.s("face"), 120),
            ownerMid = author.l("mid"),
            play = parseCountText(it.optJSONObject("stat")?.optString("play").orEmpty()),
            danmaku = parseCountText(it.optJSONObject("stat")?.optString("danmaku").orEmpty()),
            duration = parseDurationText(it.s("duration_text")),
            pubdate = 0,
            extras = VideoItemExtras(
                cid = 0,
                isCharge = it.hasChargeBadge(),
            ),
        )
    } ?: ugcSeason?.let {
        VideoItem(
            bvid = it.s("bvid"),
            aid = it.l("aid"),
            title = it.s("title"),
            cover = image(it.s("cover"), 480),
            ownerName = author.s("name"),
            ownerFace = avatar(author.s("face"), 120),
            ownerMid = author.l("mid"),
            play = parseCountText(it.optJSONObject("stat")?.optString("play").orEmpty()),
            danmaku = parseCountText(it.optJSONObject("stat")?.optString("danmaku").orEmpty()),
            duration = parseDurationText(it.s("duration_text")),
            pubdate = 0,
            extras = VideoItemExtras(
                cid = 0,
            ),
        )
    }
}
