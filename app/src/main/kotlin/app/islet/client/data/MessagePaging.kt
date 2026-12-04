package app.islet.client.data
internal fun messageContinuation(previous: MessageCursor?, id: Long, time: Long, ended: Boolean) =
    app.islet.client.core.domain.messageContinuation(previous, id, time, ended)

internal fun sessionContinuation(previous: Long, next: Long, hasMore: Boolean) =
    app.islet.client.core.domain.sessionContinuation(previous, next, hasMore)

internal fun messageFeedParams(type: Int, cursor: MessageCursor?) =
    app.islet.client.core.domain.messageFeedParams(type, cursor)

internal fun messageDeleteType(type: Int) =
    app.islet.client.core.domain.messageDeleteType(type)

internal fun sessionPinOperation(pinned: Boolean) =
    app.islet.client.core.domain.sessionPinOperation(pinned)

internal suspend fun acknowledgeUnreadSessions(sessions: List<MessageSession>, ack: suspend (MessageSession) -> Unit) =
    app.islet.client.core.domain.acknowledgeUnreadSessions(sessions, ack)
