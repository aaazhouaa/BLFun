package app.islet.client.core.domain

import app.islet.client.core.model.live.LiveChatMessage
import app.islet.client.core.model.live.LiveDanmakuPacket

interface LiveDanmakuConnection {
    fun connect(urls: List<String>, token: String, roomId: Long, uid: Long)
    fun disconnect()
    suspend fun collectMessages(consumer: suspend (LiveDanmakuPacket) -> Unit)
}

fun interface LiveMessageDecoder {
    fun decode(raw: String, id: Long): LiveChatMessage?
}
