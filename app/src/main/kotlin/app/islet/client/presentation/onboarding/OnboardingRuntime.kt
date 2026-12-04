package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.islet.client.feature.onboarding.application.OnboardingStateHolder

/** 只剩一页，勾选与条款都是会话状态，无需 saveable，也没有要退订的外部订阅。 */
@Composable
internal fun rememberOnboardingController(): OnboardingStateHolder =
    remember { app.islet.client.AppGraph.onboardingStateHolder() }
