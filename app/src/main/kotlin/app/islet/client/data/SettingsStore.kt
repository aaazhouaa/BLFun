package app.islet.client.data
import android.content.Context
import app.islet.client.feature.settings.application.SettingsStateHolder
import app.islet.client.feature.settings.presentation.SettingsBindings
import app.islet.client.infra.storage.AndroidSettingsPreferences
import app.islet.client.infra.storage.JsonSearchHistoryCodec
import kotlinx.coroutines.*

/** 旧构造入口仅负责 Android 存储装配，界面使用 SettingsBindings。 */
class SettingsStore private constructor(context: Context, scope: CoroutineScope) : SettingsBindings(
    scope, SettingsStateHolder.create(AndroidSettingsPreferences(context), JsonSearchHistoryCodec(), scope),
) {
    private val index = loadSettingsIndex(context)
    internal val indexed = app.islet.client.feature.settings.application.IndexedSettingsStateHolder(
        index, this, state, scope, loadSettingsSeperation(context, index),
    )

    constructor(context: Context) : this(context, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
}

private fun loadSettingsIndex(context: Context): app.islet.client.core.domain.SettingsIndex = runCatching {
    val json = context.assets.open("settings-index.json").bufferedReader().use { it.readText() }
    when (val result = app.islet.client.infra.storage.JsonSettingsIndexCodec().decode(json)) {
        is app.islet.client.core.domain.SettingsIndexImport.Success ->
            app.islet.client.core.domain.SettingsIndex(result.categories)
        is app.islet.client.core.domain.SettingsIndexImport.Invalid -> error(result.reason)
    }
}.getOrElse {
    // 设置清单坏了也不能让 App 起不来：退化成空设置页，至少还能用。
    LogCollector.record("SETTINGS", "settings-index 解析失败：${it.message}")
    app.islet.client.core.domain.SettingsIndex(emptyList())
}

private fun loadSettingsSeperation(context: Context, index: app.islet.client.core.domain.SettingsIndex):
    List<app.islet.client.core.model.settings.SettingsSeperation> = runCatching {
    val json = context.assets.open("settings-seperation.json").bufferedReader().use { it.readText() }
    when (val result = app.islet.client.infra.storage.JsonSettingsSeperationCodec().decode(json, index)) {
        is app.islet.client.core.domain.SettingsSeperationImport.Success -> result.index.groups
        is app.islet.client.core.domain.SettingsSeperationImport.Invalid -> error(result.reason)
    }
}.getOrElse {
    LogCollector.record("SETTINGS", "settings-seperation 解析失败：${it.message}")
    emptyList()
}
