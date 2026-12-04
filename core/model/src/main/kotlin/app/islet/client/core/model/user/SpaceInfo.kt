package app.islet.client.core.model.user

import app.islet.client.core.model.video.VideoItem

data class SpaceInfo(
    val profile: UserProfile,
    val videos: List<VideoItem>,
    val videoCount: Int = 0,
    val isFollowed: Boolean = false,
    /** IP 属地（App 接口 `/x/v2/space` 的 `card.space_tag`），已去掉「IP属地：」前缀，仅保留地名。 */
    val ipLocation: String = "",
)
