package com.blfun

import androidx.compose.runtime.*
import com.blfun.core.domain.update.AppVersion
import com.blfun.feature.update.application.UpdateStateHolder
import com.blfun.infra.bili.update.GithubUpdateRepository
import com.blfun.ui.ChangelogContent
import kotlinx.coroutines.launch

@Composable
internal fun ChangelogScreenRoute() {
    val controller = remember { UpdateStateHolder(GithubUpdateRepository(),
        AppVersion(BuildConfig.VERSION_NAME.removeSuffix("-debug"), BuildConfig.VERSION_CODE)) }
    val state by controller.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { controller.check() }
    ChangelogContent(state.releases, state.checking, state.error) { scope.launch { controller.check() } }
}
