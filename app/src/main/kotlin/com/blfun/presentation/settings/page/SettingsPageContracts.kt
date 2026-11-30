package com.blfun.ui

import com.blfun.feature.settings.presentation.SettingsBindings
import com.blfun.feature.settings.application.CdnSettingsStateHolder
import com.blfun.feature.settings.application.CdnSettingsUiState

internal enum class SettingsDestination { Update, Discussion, QqGroup, Changelog, Help, Onboarding, Credits, Project, Logs, LivePreview }
internal class SettingsNavigation(
    val onBack: () -> Unit, val onLogout: () -> Unit,
    val onAbout: (SettingsDestination) -> Unit, val onDeveloper: (String) -> Unit, val onNotify: (String) -> Unit,
)
internal class SettingsDependencies(val createCdn: () -> CdnSettingsStateHolder,
    val mineLayout: com.blfun.core.application.MineLayoutStateHolder,
    val recommendation: com.blfun.core.application.RecommendationOptimizer)
internal class SettingsPageRuntime(
    val settings: SettingsBindings, val cdn: CdnSettingsStateHolder, val cdnState: CdnSettingsUiState,
    val navigation: SettingsNavigation, val scope: kotlinx.coroutines.CoroutineScope, val onPickWallpaper: () -> Unit,
    val mineLayout: com.blfun.core.application.MineLayoutStateHolder,
    val extensions: Map<String, @androidx.compose.runtime.Composable (com.blfun.core.model.settings.Setting) -> Unit> = emptyMap(),
)
