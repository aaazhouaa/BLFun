package app.islet.client.core.model.video

data class VideoItem(
    val bvid: String,
    val aid: Long,
    val title: String,
    val cover: String,
    val ownerName: String,
    val ownerFace: String,
    val ownerMid: Long,
    val play: Long,
    val danmaku: Long,
    val duration: Int,
    val pubdate: Long,
    val extras: VideoItemExtras = VideoItemExtras(),
) {
    val cid get() = extras.cid
    val reason get() = extras.reason
    val isFollowed get() = extras.isFollowed
    val startPositionMs get() = extras.startPositionMs
    val categoryName get() = extras.categoryName
    val recommendationTrackId get() = extras.recommendationTrackId
    val appRecommendation get() = extras.appRecommendation
    val dislikeReasons get() = extras.dislikeReasons
    val isCharge get() = extras.isCharge
    val partLabel get() = extras.partLabel
    val historyProgressMs get() = extras.historyProgressMs
    val historyCoverBadge get() = extras.historyCoverBadge
}

/** 列表来源/跳转与推荐扩展；不改变各字段的存储键与默认值。 */
data class VideoItemExtras(
    val cid: Long = 0L,
    val reason: String = "",
    val isFollowed: Boolean = false,
    /** 从「我的评论与弹幕」等入口跳转时，进入视频后直接定位到这个时间点。 */
    val startPositionMs: Long = 0L,
    val categoryName: String = "",
    val recommendationTrackId: String = "",
    val appRecommendation: Boolean = false,
    val dislikeReasons: List<RecommendationReason> = emptyList(),
    /** 包月充电专属视频：列表封面显示黄色「充电」标识。 */
    val isCharge: Boolean = false,
    /** 历史聚合后要显示的「P3 · 共 12P」；空表示不显示（非历史入口或只有一 P）。 */
    val partLabel: String = "",
    /**
     * 历史接口给出的续播进度（毫秒），只在本机没有该分 P 的进度记录时兜底。
     *
     * 不复用 [startPositionMs]：那个字段是「直接定位到这里」的语义（发送记录/评论定位），
     * 优先级高于本地续播，用它会把用户刚看的位置退回去。
     */
    val historyProgressMs: Long = 0L,
    /** 历史页封面角标「P3 · 12:34/45:00」；空表示不显示。只在历史列表展示，由调用方显式开启。 */
    val historyCoverBadge: String = "",
)
