package app.islet.client.ui
import app.islet.client.core.model.comment.CommentItem

/**
 * 楼中楼展示顺序：服务端回复保持原顺序，本地刚发出的回复插到它回复的那条下面。
 * 回复根评论时父级不在回复列表里，落在列表最前，也就是根评论下面。
 */
internal fun mergeThreadReplies(
    server: List<CommentItem>,
    local: List<CommentItem>,
    deleted: Set<Long>,
): List<CommentItem> {
    if (local.isEmpty()) return if (deleted.isEmpty()) server else server.filterNot { it.rpid in deleted }
    val localIds = local.mapTo(HashSet()) { it.rpid }
    val merged = server.filterNot { it.rpid in deleted || it.rpid in localIds }.toMutableList()
    local.filterNot { it.rpid in deleted }.forEach { reply ->
        if (merged.any { it.rpid == reply.rpid }) return@forEach
        val parentIndex = merged.indexOfFirst { it.rpid == reply.parent }
        if (parentIndex >= 0) merged.add(parentIndex + 1, reply) else merged.add(0, reply)
    }
    return merged
}

/**
 * 「查看对话」只留该条回复所在的一条链：从对话起点沿着 parent 一路走到目标回复。
 *
 * 接口给的是整楼平铺回复，没有对话链 id 可查，只能靠 parent 反推；
 * 中途某条被删除时链会断开，此时至少保留目标本身，避免抽屉空白。
 */
internal fun dialogueChain(replies: List<CommentItem>, target: CommentItem): List<CommentItem> {
    val byId = replies.associateBy { it.rpid }
    val chain = ArrayDeque<CommentItem>()
    var current: CommentItem? = byId[target.rpid] ?: target
    val seen = HashSet<Long>()
    while (current != null && seen.add(current.rpid)) {
        chain.addFirst(current)
        // 走到直接回复楼主的那条就停：它的 parent 是根评论，不属于这条链。
        if (current.parent == current.root || current.parent <= 0L) break
        current = byId[current.parent]
    }
    return chain.toList()
}
