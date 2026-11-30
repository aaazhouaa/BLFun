package com.blfun.infra.bili.mapper

import org.json.JSONObject
import com.blfun.core.model.feed.*
import com.blfun.core.model.video.*
import com.blfun.infra.bili.biliImage as image
import com.blfun.infra.bili.biliAvatar as avatar
import com.blfun.infra.bili.parseBiliCountText as parseCountText
import com.blfun.infra.bili.parseBiliDurationText as parseDurationText
import com.blfun.infra.bili.cancellableCatching

internal class FeedMajor(val value: JSONObject?) {
    val archive = value?.optJSONObject("archive")

    /** 稿件角标文案：B 站用 `充电专属` 标记包月充电视频。 */
    val archiveBadge = archive?.optJSONObject("badge")?.optString("text").orEmpty()
    val opus = value?.optJSONObject("opus")
    val article = value?.optJSONObject("article")
    val common = value?.optJSONObject("common")
    val pgc = value?.optJSONObject("pgc")
    val live = value?.optJSONObject("live")
    val liveRcmd = value?.optJSONObject("live_rcmd")
        ?: value?.optJSONObject("subscription_new")?.optJSONObject("live_rcmd")
    val medialist = value?.optJSONObject("medialist")
    val courses = value?.optJSONObject("courses")
    val music = value?.optJSONObject("music")
    val ugcSeason = value?.optJSONObject("ugc_season")
}
