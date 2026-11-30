package com.blfun.data

internal fun messageContinuation(previous: MessageCursor?, id: Long, time: Long, ended: Boolean) =
    com.blfun.core.domain.messageContinuation(previous, id, time, ended)

internal fun sessionContinuation(previous: Long, next: Long, hasMore: Boolean) =
    com.blfun.core.domain.sessionContinuation(previous, next, hasMore)

internal fun messageFeedParams(type: Int, cursor: MessageCursor?) =
    com.blfun.core.domain.messageFeedParams(type, cursor)

internal fun messageDeleteType(type: Int) =
    com.blfun.core.domain.messageDeleteType(type)

internal fun sessionPinOperation(pinned: Boolean) =
    com.blfun.core.domain.sessionPinOperation(pinned)

internal suspend fun acknowledgeUnreadSessions(sessions: List<MessageSession>, ack: suspend (MessageSession) -> Unit) =
    com.blfun.core.domain.acknowledgeUnreadSessions(sessions, ack)
