package app.islet.client
import androidx.compose.runtime.*
import app.islet.client.core.domain.update.AppVersion
import app.islet.client.feature.update.application.UpdateStateHolder
import app.islet.client.infra.bili.update.GithubUpdateRepository
import app.islet.client.ui.ChangelogContent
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
