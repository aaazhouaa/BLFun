package app.islet.client.core.model.library

data class HistoryItem(
    val bvid: String,
    val title: String,
    val cover: String,
    val author: String,
    val viewedAt: Long,
    val progress: Int,
    val duration: Int,
    /** 播放量 / 弹幕数（接口里的 stat 字段，历史与稍后再看都有） */
    val play: Int = 0,
    val danmaku: Int = 0,
    /** 稿件 aid：批量删除历史 / 稍后再看时要用；历史游标接口放在 history.oid 里。 */
    val aid: Long = 0,
    val cid: Long = 0,
    /** 历史接口的 history.business：archive / article / live / pgc 等，用于分类。 */
    val business: String = "",
    /** 历史接口 history.page：这条记录是稿件的第几 P，1 起；未知为 0。 */
    val part: Int = 0,
    /** 稿件分 P 总数；来自稿件详情接口的 videos 字段，取不到为 0。 */
    val partCount: Int = 0,
)
