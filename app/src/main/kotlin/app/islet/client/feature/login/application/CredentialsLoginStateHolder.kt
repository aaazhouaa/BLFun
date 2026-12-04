package app.islet.client.feature.login.application
import app.islet.client.core.domain.CredentialsLoginResult
import app.islet.client.core.domain.CredentialsOutcome
import app.islet.client.core.model.user.GeetestResult
import app.islet.client.core.domain.PasswordLoginRepository
import app.islet.client.core.domain.SmsLoginRepository
import app.islet.client.core.model.user.GeetestChallenge
import app.islet.client.core.model.user.RiskPhoneVerify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 凭证登录公共 UI 状态：极验挑战出现时 UI 层弹 WebView，拿到结果后回填重试。 */
data class CredentialsLoginUiState(
    val loading: Boolean = false,
    val status: String = "",
    val geetest: GeetestChallenge? = null,
    /** 本次极验是为了重发风控短信，而不是重试登录：两套表单共用同一弹窗。 */
    val geetestForRiskSms: Boolean = false,
    val risk: RiskPhoneVerify? = null,
    val riskCaptchaSent: Boolean = false,
    val profile: app.islet.client.core.model.user.UserProfile? = null,
    val done: Boolean = false,
)

/** 密码登录 + 风控兑底链的状态容器。 */
class PasswordLoginStateHolder(private val repository: PasswordLoginRepository) {
    private val mutable = MutableStateFlow(CredentialsLoginUiState())
    val state = mutable.asStateFlow()

    fun reset() { mutable.value = CredentialsLoginUiState() }

    suspend fun login(username: String, password: String, geetest: GeetestResult? = null) {
        if (mutable.value.loading) return
        mutable.update { it.copy(loading = true, status = "正在登录…", geetest = null, geetestForRiskSms = false, risk = null, done = false) }
        when (val outcome = repository.login(username, password, geetest)) {
            is CredentialsOutcome.Success -> finish(outcome.value)
            is CredentialsOutcome.NeedGeetest -> mutable.update {
                it.copy(loading = false, status = "需要人机验证", geetest = outcome.challenge, geetestForRiskSms = false)
            }
            is CredentialsOutcome.RiskVerify -> mutable.update {
                it.copy(loading = false, status = "本次登录需要验证绑定手机号", risk = outcome.info)
            }
            is CredentialsOutcome.Failure -> mutable.update {
                it.copy(loading = false, status = outcome.message ?: "登录失败")
            }
        }
    }

    suspend fun sendRiskSms(geetest: GeetestResult? = null) {
        val info = mutable.value.risk ?: return
        mutable.update { it.copy(loading = true, status = "正在发送短信…", geetest = null, geetestForRiskSms = false) }
        when (val outcome = repository.sendRiskSms(info, geetest)) {
            is CredentialsOutcome.Success -> mutable.update {
                it.copy(loading = false, riskCaptchaSent = true, status = "短信已发送，请查收")
            }
            is CredentialsOutcome.NeedGeetest -> mutable.update {
                it.copy(
                    loading = false, status = "发送短信需要人机验证",
                    geetest = outcome.challenge, geetestForRiskSms = true,
                )
            }
            is CredentialsOutcome.Failure -> mutable.update {
                it.copy(loading = false, status = outcome.message ?: "发送短信失败")
            }
            is CredentialsOutcome.RiskVerify -> mutable.update { it.copy(loading = false) }
        }
    }

    suspend fun verifyRiskPhone(code: String) {
        val info = mutable.value.risk ?: return
        mutable.update { it.copy(loading = true, status = "正在验证…") }
        when (val outcome = repository.verifyRiskPhone(info, code)) {
            is CredentialsOutcome.Success -> finish(outcome.value)
            is CredentialsOutcome.Failure -> mutable.update {
                it.copy(loading = false, status = outcome.message ?: "验证失败")
            }
            else -> mutable.update { it.copy(loading = false) }
        }
    }

    private fun finish(result: CredentialsLoginResult) {
        mutable.update { current -> when (result) {
            is CredentialsLoginResult.Success -> current.copy(
                loading = false, done = true, status = "登录成功", profile = result.profile,
            )
            is CredentialsLoginResult.Failure -> current.copy(
                loading = false, status = result.message ?: "登录失败",
            )
        } }
    }
}

/** 短信验证码登录状态容器：60 秒发送 CD、5 分钟验证码有效期提示。 */
class SmsLoginStateHolder(
    private val repository: SmsLoginRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutable = MutableStateFlow(CredentialsLoginUiState())
    val state = mutable.asStateFlow()

    /** 发送时间戳与 captcha_key 只在容器内部流转，UI 不接触。 */
    private var captchaKey = ""
    private var sentAt = 0L

    fun reset() {
        mutable.value = CredentialsLoginUiState()
        captchaKey = ""
        sentAt = 0L
    }

    /** UI 每秒读一次，驱动倒计时显示。 */
    fun cooldownSeconds(): Int {
        if (sentAt == 0L) return 0
        val left = 60 - ((clock() - sentAt) / 1000L).toInt()
        return if (left > 0) left else 0
    }

    fun codeExpired(): Boolean = sentAt != 0L && clock() - sentAt > 5 * 60 * 1000L

    suspend fun send(cid: Int, tel: String, geetest: GeetestResult? = null) {
        if (mutable.value.loading || cooldownSeconds() > 0) return
        if (tel.isBlank()) {
            mutable.update { it.copy(status = "手机号不能为空") }
            return
        }
        mutable.update { it.copy(loading = true, status = "正在发送验证码…", geetest = null) }
        when (val outcome = repository.send(cid, tel, geetest)) {
            is CredentialsOutcome.Success -> {
                captchaKey = outcome.value.captchaKey
                sentAt = clock()
                mutable.update { it.copy(loading = false, status = "验证码已发送，请查收") }
            }
            is CredentialsOutcome.NeedGeetest -> mutable.update {
                it.copy(loading = false, status = "发送验证码需要人机验证", geetest = outcome.challenge)
            }
            is CredentialsOutcome.Failure -> mutable.update {
                it.copy(loading = false, status = outcome.message ?: "发送验证码失败")
            }
            is CredentialsOutcome.RiskVerify -> mutable.update { it.copy(loading = false) }
        }
    }

    suspend fun login(cid: Int, tel: String, code: String) {
        if (mutable.value.loading) return
        when {
            captchaKey.isBlank() -> mutable.update { it.copy(status = "请先获取验证码") }
            code.isBlank() -> mutable.update { it.copy(status = "验证码不能为空") }
            codeExpired() -> mutable.update { it.copy(status = "验证码已过期，请重新获取") }
            else -> {
                mutable.update { it.copy(loading = true, status = "正在登录…") }
                when (val outcome = repository.login(cid, tel, code, captchaKey)) {
                    is CredentialsOutcome.Success -> mutable.update {
                        it.copy(loading = false, done = true, status = "登录成功", profile = (outcome.value as? CredentialsLoginResult.Success)?.profile)
                    }
                    is CredentialsOutcome.NeedGeetest -> mutable.update {
                        it.copy(loading = false, status = "登录需要人机验证", geetest = outcome.challenge)
                    }
                    is CredentialsOutcome.Failure -> mutable.update {
                        it.copy(loading = false, status = outcome.message ?: "登录失败")
                    }
                    is CredentialsOutcome.RiskVerify -> mutable.update { it.copy(loading = false) }
                }
            }
        }
    }
}
