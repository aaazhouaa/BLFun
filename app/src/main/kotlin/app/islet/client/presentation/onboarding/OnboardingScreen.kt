package app.islet.client.ui
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.basic.Scaffold

/** 首次启动只有「重要提醒」一页：勾选后点「同意并继续」直接进主界面。 */
@Composable
fun OnboardingScreen(onAccept: () -> Unit, onExit: () -> Unit) {
    val controller = rememberOnboardingController()
    val state by controller.state.collectAsState()
    val actions = OnboardingActions(controller, onAccept)
    BackHandler { if (controller.back()) onExit() }
    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NoticePage(
                accepted = state.accepted, termsViewed = state.termsViewed,
                onAcceptedChange = actions::setAccepted, onOpenTerms = actions::openTerms,
                onNext = actions::complete,
            )
            if (state.showTerms) TermsSheet(show = true, onDismiss = actions::dismissTerms)
        }
    }
}
