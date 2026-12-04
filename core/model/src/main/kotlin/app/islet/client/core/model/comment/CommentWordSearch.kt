package app.islet.client.core.model.comment

/**
 * 评论正文里服务端标记的关键词搜索片段。
 *
 * 数据来自 content.jump_url 中 extra.is_word_search 为 true 的条目：key 是正文原文，
 * title 是点开搜索时要填的词。
 */
data class CommentWordSearch(
    val text: String,
    val keyword: String,
    /** true 表示正文里只标记第一次出现（match_once）。 */
    val once: Boolean = false,
)
