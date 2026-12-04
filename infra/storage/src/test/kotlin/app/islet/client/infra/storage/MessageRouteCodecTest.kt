package app.islet.client.infra.storage

import app.islet.client.core.model.message.MessageNavigation
import app.islet.client.core.navigation.Route
import org.junit.Assert.*
import org.junit.Test

class MessageRouteCodecTest {
    @Test fun likesRetainOriginalContentTargetAcrossProcessRecreation() {
        val codec = RouteJsonCodec()
        val route = Route.MessageTools("likes", "42", count = 9,
            navigation = MessageNavigation("BV1orW46aEba", 8, 10, 11, 12, 1, 9000, "bilibili://video/8"))
        assertEquals(route, codec.decode(codec.encode(route)))
    }
    @Test fun secondaryInboxAndSettingsRoundTripWithoutGlobalState() {
        val codec = RouteJsonCodec()
        listOf(Route.MessageInbox(4, "消息垃圾箱"), Route.MessageTools("settings", type = 19),
            Route.MessageTools("chat", "123")).forEach { assertEquals(it, codec.decode(codec.encode(it))) }
    }
}
