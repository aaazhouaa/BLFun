package app.islet.client.feature.onboarding.application
import app.islet.client.core.domain.GeneralSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 首次启动只剩「重要提醒」一页；勾选与条款弹层属于本次会话，不落盘。 */
internal data class OnboardingUiState(
    val accepted: Boolean = false,
    val termsViewed: Boolean = false,
    val showTerms: Boolean = false,
)

internal class OnboardingStateHolder(private val general: GeneralSettings) {
    private val mutable = MutableStateFlow(OnboardingUiState())
    val state = mutable.asStateFlow()

    fun setAccepted(value: Boolean) {
        mutable.update { it.copy(accepted = value) }
    }
    fun openTerms() {
        mutable.update { it.copy(termsViewed = true, showTerms = true) }
    }
    fun dismissTerms() {
        mutable.update { it.copy(showTerms = false) }
    }
    /** 条款弹层优先于退出：开着先收弹层，返回 false；否则交给 Activity 退出。 */
    fun back(): Boolean {
        if (!mutable.value.showTerms) return true
        dismissTerms()
        return false
    }
    /** 继续只由「我已阅读」勾选控制，不新增完整阅读或滚动门槛。 */
    fun acknowledge(): Boolean {
        general.onboardingAcked = true
        return true
    }
}
