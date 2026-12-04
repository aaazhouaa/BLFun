package app.islet.client.core.domain

import app.islet.client.core.model.message.MessageCursor
import app.islet.client.core.model.message.MessageSession
import kotlinx.coroutines.CancellationException

/** A filtered/empty visible page must still advance by the server cursor. */
fun messageContinuation(previous: MessageCursor?, id: Long, time: Long, ended: Boolean): MessageCursor? =
    MessageCursor(id, time).takeIf { !ended && id > 0L && it != previous }

fun sessionContinuation(previous: Long, next: Long, hasMore: Boolean): Long? =
    next.takeIf { hasMore && it > 0L && (previous == 0L || it < previous) }

fun messageFeedParams(type: Int, cursor: MessageCursor?): Map<String, String> {
    require(type in 0..2)
    return buildMap {
        put("platform", "web"); put("mobi_app", "web"); put("build", "0")
        put("web_location", "333.40164")
        cursor?.let {
            put("id", it.id.toString())
            put(listOf("reply_time", "at_time", "like_time")[type], it.time.toString())
        }
    }
}

fun messageDeleteType(type: Int): Int = when (type) {
    0 -> 1 // Reply
    1 -> 2 // Mention
    2 -> 0 // Like
    else -> error("Unknown message feed")
}

fun sessionPinOperation(pinned: Boolean): String = if (pinned) "0" else "1"

/** Ack every unread session even when some fail; throw one aggregated error if any ack failed. */
suspend fun acknowledgeUnreadSessions(sessions: List<MessageSession>, ack: suspend (MessageSession) -> Unit) {
    val failures = mutableListOf<Throwable>()
    for (session in sessions.groupBy { it.id }.values.map { group -> group.maxBy { it.maxSeqno } }.filter { it.unread > 0 }) {
        if (session.maxSeqno <= 0L) {
            failures.add(IllegalStateException("会话 ${session.id} 缺少已读位置，请刷新后重试"))
            continue
        }
        try {
            ack(session)
        } catch (failure: Throwable) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            failures.add(failure)
        }
    }
    if (failures.isNotEmpty()) throw failures.first()
}
