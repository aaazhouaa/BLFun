package app.islet.client.feature.settings.application
import app.islet.client.core.domain.SettingsPreferences
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * 全屏顶栏的三个显示开关：时间、互动按钮、快捷按钮。
 *
 * 单独一个文件，避免 PlaybackSettingsStateHolder 超 400 行的尺寸门槛。
 * 三者都是纯开关，行为一致：改值、写 sp、立刻落盘。
 */
internal class PlaybackFullscreenSettings(
    prefs: SettingsPreferences,
    cell: (String, Boolean) -> SettingsCell<Boolean>,
) {
    val showTime: ReadWriteProperty<Any?, Boolean> =
        flag(prefs, "show_fullscreen_time", cell("showFullscreenTimeState", prefs.getBoolean("show_fullscreen_time", true)))

    val showActions: ReadWriteProperty<Any?, Boolean> =
        flag(prefs, "show_fullscreen_actions", cell("showFullscreenActionsState", prefs.getBoolean("show_fullscreen_actions", false)))

    val showQuickActions: ReadWriteProperty<Any?, Boolean> = flag(
        prefs, "show_fullscreen_quick_actions",
        cell("showFullscreenQuickActionsState", prefs.getBoolean("show_fullscreen_quick_actions", true)),
    )

    private fun flag(
        prefs: SettingsPreferences,
        key: String,
        cell: SettingsCell<Boolean>,
    ) = object : ReadWriteProperty<Any?, Boolean> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): Boolean = cell.value

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
            cell.value = value
            prefs.edit().putBoolean(key, value).apply()
        }
    }
}
