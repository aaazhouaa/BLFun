package app.islet.client.core.model.comment

data class CommentItem(
    val rpid: Long,
    val uname: String,
    val avatar: String,
    val message: String,
    val like: Int,
    val ctime: Long,
    val level: Int,
    val replyCount: Int,
    val isUp: Boolean,
    val isTop: Boolean,
    val liked: Boolean = false,
    val extras: CommentExtras = CommentExtras(),
) {
    val mid get() = extras.mid
    val oid get() = extras.oid
    val root get() = extras.root
    val parent get() = extras.parent
    val dialog get() = extras.dialog
    val previewReplies get() = extras.previewReplies
    val emotes get() = extras.emotes
    val emoteSizes get() = extras.emoteSizes
    val ipLocation get() = extras.ipLocation
    val isVip get() = extras.isVip
    val pictures get() = extras.pictures
    val mentions get() = extras.mentions
    val wordSearches get() = extras.wordSearches
    val upLiked get() = extras.upLiked
    val upReplied get() = extras.upReplied
}

data class CommentExtras(
    val mid: Long = 0L,
    val oid: Long = 0L,
    val root: Long = 0L,
    val parent: Long = 0L,
    /** 该回复所属对话链的锚点：直接回复楼主的回复里等于自己的 rpid，更深层回复指向那条首回复。 */
    val dialog: Long = 0L,
    /** 官方接口随主评论一起返回的前几条回复（不用额外请求）。 */
    val previewReplies: List<CommentItem> = emptyList(),
    /** 该评论正文里用到的表情：code -> 图片地址（来自 content.emote，不需要额外请求）。 */
    val emotes: Map<String, String> = emptyMap(),
    /** 上面字典里各表情的尺寸（content.emote.*.meta.size，2 为大表情）；缺省视为普通表情。 */
    val emoteSizes: Map<String, Int> = emptyMap(),
    /** 评论 IP 属地（reply_control.location）。 */
    val ipLocation: String = "",
    /** 大会员（评论名称显示主题色）。 */
    val isVip: Boolean = false,
    /** 评论附图（content.pictures，已转成可直接加载的地址）。 */
    val pictures: List<String> = emptyList(),
    /** 评论里 @ 到的人（content.members），用来染色并跳到对方主页。 */
    val mentions: List<CommentMention> = emptyList(),
    /** 服务端标记的可搜索关键词（content.jump_url 中 extra.is_word_search）。 */
    val wordSearches: List<CommentWordSearch> = emptyList(),
    /** UP 主赞过这条评论（up_action.like）。 */
    val upLiked: Boolean = false,
    /** UP 主回复过这条评论 / 楼主（up_action.reply）。 */
    val upReplied: Boolean = false,
)
