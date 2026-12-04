package app.islet.client.ui
import androidx.compose.runtime.Composable

internal val settingsEmbeddedDestinations = setOf(SettingsDestination.Update, SettingsDestination.Help, SettingsDestination.Changelog,
    SettingsDestination.Credits)

internal fun settingsDetailTitle(destination: SettingsDestination): String = when (destination) {
    SettingsDestination.Update -> "检查更新"
    SettingsDestination.Help -> "帮助中心"
    SettingsDestination.Changelog -> "更新日志"
    SettingsDestination.Credits -> "引用"
    else -> error("不是内嵌设置页面")
}

@Composable
internal fun SettingsDetailContent(destination: SettingsDestination, onBack: () -> Unit) {
    when (destination) {
        SettingsDestination.Update -> app.islet.client.UpdateScreenRoute()
        SettingsDestination.Help -> HelpScreen()
        SettingsDestination.Changelog -> ChangelogScreen(onBack)
        SettingsDestination.Credits -> CreditsScreen()
        else -> error("不是内嵌设置页面")
    }
}
