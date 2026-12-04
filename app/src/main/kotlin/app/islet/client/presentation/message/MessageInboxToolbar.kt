package app.islet.client.ui
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.islet.client.core.model.message.*
import app.islet.client.core.navigation.Route
import app.islet.client.navigation.createRouteIntent

private val toolbarTalkerPattern = Regex("/(\\d{3,})")

internal fun messageMenuAction(context: Context, item: MessageMenuItem, menu: MessageSessionMenuStateHolder,
    navigate: (Route) -> Unit = { context.startActivity(createRouteIntent(context, it)) }) {
    when (item.type) {
        1 -> menu.confirmRead = true
        9 -> menu.confirmClear = true
        2 -> navigate(Route.MessageTools("settings"))
        8 -> navigate(Route.MessageTools("contacts"))
        4 -> {
            val talker = toolbarTalkerPattern.find(item.url)?.groupValues?.get(1)?.toLongOrNull()
            if (talker != null) navigate(MessageSession("1_$talker", talker, 1, item.title, item.icon, "", 0, 0, false).chatRoute())
        }
        else -> if (item.url.startsWith("http")) context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
            else context.showToast("暂不支持此入口：${item.title}")
    }
}
