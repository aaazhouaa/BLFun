package app.islet.client.ui
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import app.islet.client.core.model.settings.*
import app.islet.client.feature.settings.application.IndexedSettingsStateHolder
import app.islet.client.feature.settings.application.SettingUpdate
import app.islet.client.feature.settings.application.indexedOptionIndex
import com.aritxonly.teak.common.settings.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun IndexedSettingComponent(entry: Setting, value: SettingValue?, runtime: SettingsPageRuntime,
    controller: IndexedSettingsStateHolder) {
    when (entry.type) {
        "switch", "boolean" -> {
            val checked = (value as? SettingValue.Flag)?.value ?: return
            TeakSettingsSwitchRow(entry.title, entry.subtitle.orEmpty(), checked xor entry.inverted) {
                updateIndexedSetting(controller, runtime, entry.prefName, SettingValue.Flag(it xor entry.inverted))
            }
        }
        "dropdown", "select" -> if (entry.prefName == "color_style") IndexedColorStyle(entry, runtime, controller)
            else IndexedDropdown(entry, value ?: entry.default, runtime, controller)
        "cdn_dropdown" -> CdnIndexedDropdown(entry, runtime)
        "font_scale" -> GlobalFontScaleRow(runtime.settings.fontScale, { runtime.settings.fontScale = it }, entry.title)
        "extension" -> runtime.extensions[entry.prefName]?.invoke(entry)
        "app_identity" -> SettingsAboutAppHeader(entry.title) { runtime.navigation.onAbout(SettingsDestination.Update) }
        "page_switches" -> ScrollPageSwitches(runtime)
        "mine_switch" -> MineIndexedSwitch(entry, runtime)
        else -> IndexedActionComponent(entry, runtime)
    }
}

/**
 * 「色彩风格」只有自定义一档：不再弹下拉选项，点整行直接开取色盘；
 * 行尾展示当前自定义色块，确认/取消都关闭。
 */
@Composable
private fun IndexedColorStyle(entry: Setting, runtime: SettingsPageRuntime,
    controller: IndexedSettingsStateHolder) {
    var showPicker by remember { mutableStateOf(false) }
    val current = Color(runtime.settings.customColor)
    if (showPicker) {
        CustomColorPicker(
            initialColor = current,
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                runtime.settings.customColor = picked.toArgb()
                updateIndexedSetting(controller, runtime, entry.prefName, SettingValue.Number(2))
                showPicker = false
            },
        )
    }
    TeakSettingsActionRow(title = entry.title, trailing = entry.subtitle.orEmpty(), onClick = { showPicker = true })
}

@Composable
private fun IndexedDropdown(entry: Setting, value: SettingValue, runtime: SettingsPageRuntime,
    controller: IndexedSettingsStateHolder) {
    val ui = remember(entry.prefName) { SettingsAppearancePresentationStateHolder() }
    LaunchedEffect(value) { ui.pendingDark = null }
    val description = if (entry.prefName == "decoder_mode") when ((value as? SettingValue.Number)?.value) {
        1 -> "优先硬件解码，失败时自动回退"
        2 -> "只使用软件解码，兼容性优先"
        3 -> "只使用硬件解码，失败时不回退"
        else -> "自动选择，优先硬件解码"
    } else entry.subtitle.orEmpty()

    // 只在用户从下拉里点选「自定义」后打开取色盘；确认/取消都会清空 pendingColor。
    // 不能拿 `value == 2` 当条件，否则一旦 color_style 持久化为 2，每次重组都会重新弹出。
    if (entry.prefName == "color_style" && ui.pendingColor != null) {
        CustomColorPicker(
            initialColor = Color(runtime.settings.customColor),
            onDismiss = { ui.pendingColor = null },
            onConfirm = { picked ->
                runtime.settings.customColor = picked.toArgb()
                updateIndexedSetting(controller, runtime, entry.prefName, SettingValue.Number(2))
                ui.pendingColor = null
            },
        )
    }

    TeakSettingsDropdownRow(title = entry.title, description = description,
        options = entry.options.map { it.title },
        selected = ui.pendingDark ?: indexedOptionIndex(entry, value),
        onSelected = { index ->
            if (entry.prefName == "color_style") {
                val next = entry.options[index].value
                // 选「自定义」时先开取色盘，确认后把 color_style 置 2。
                if (next == SettingValue.Number(2)) {
                    ui.pendingColor = 2
                } else {
                    updateIndexedSetting(controller, runtime, entry.prefName, next)
                }
            } else if (entry.prefName in setOf("dark_mode")) {
                ui.pendingDark = index
                runtime.scope.launch {
                    delay(260)
                    updateIndexedSetting(controller, runtime, entry.prefName, entry.options[index].value)
                }
            } else updateIndexedSetting(controller, runtime, entry.prefName, entry.options[index].value)
        },
    )
}

@Composable
private fun CdnIndexedDropdown(entry: Setting, runtime: SettingsPageRuntime) {
    val scope = rememberCoroutineScope()
    TeakSettingsDropdownRow(title = entry.title, description = entry.subtitle.orEmpty(),
        options = runtime.cdnState.labels,
        closedValue = runtime.cdn.services[runtime.cdn.selectedIndex(runtime.settings.cdnService)].label,
        selected = runtime.cdn.selectedIndex(runtime.settings.cdnService), panelWidth = 300.dp,
        // 只有用户主动展开选择框时才测速：一次探测要下载多个节点的 1MB 样本。
        onOpen = { scope.launch { runtime.cdn.probe() } },
        onSelected = { runtime.settings.cdnService = runtime.cdn.services[it].id },
    )
}

@Composable
private fun ScrollPageSwitches(runtime: SettingsPageRuntime) {
    scrollTopPageEntries.forEach { (key, label) ->
        TeakSettingsSwitchRow(label, checked = runtime.settings.isScrollTopPageEnabled(key),
            onCheckedChange = { runtime.settings.setScrollTopPageEnabled(key, it) })
    }
}

@Composable
private fun MineIndexedSwitch(entry: Setting, runtime: SettingsPageRuntime) {
    val layout by runtime.mineLayout.state.collectAsState()
    val checked = when (entry.prefName) {
        "history" -> layout.history
        "favorites" -> layout.favorites
        else -> layout.watchLater
    }
    TeakSettingsSwitchRow(entry.title, entry.subtitle.orEmpty(), checked) { value ->
        when (entry.prefName) {
            "history" -> runtime.mineLayout.setHistory(value)
            "favorites" -> runtime.mineLayout.setFavorites(value)
            "watch_later" -> runtime.mineLayout.setWatchLater(value)
        }
    }
}

private fun updateIndexedSetting(controller: IndexedSettingsStateHolder, runtime: SettingsPageRuntime,
    key: String, value: SettingValue) {
    val result = controller.update(key, value)
    if (result is SettingUpdate.Rejected) runtime.navigation.onNotify(result.reason)
    if (key == "interface_style") com.aritxonly.teak.common.theme.TeakUiStyle.style = runtime.settings.interfaceStyle
}
