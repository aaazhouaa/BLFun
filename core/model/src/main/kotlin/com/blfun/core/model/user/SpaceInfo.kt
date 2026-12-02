package com.blfun.core.model.user

import com.blfun.core.model.video.VideoItem

data class SpaceInfo(
    val profile: UserProfile,
    val videos: List<VideoItem>,
    val videoCount: Int = 0,
    val isFollowed: Boolean = false,
    /** IP 属地（acc/info `ip_location`），已去掉「IP属地：」前缀，仅保留地名。 */
    val ipLocation: String = "",
)
