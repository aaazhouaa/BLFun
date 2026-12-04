package app.islet.client.core.domain

import app.islet.client.core.model.user.GeetestChallenge
import app.islet.client.core.model.user.GeetestResult
import app.islet.client.core.model.user.RiskPhoneVerify
import app.islet.client.core.model.user.SmsSendTicket

/** 登录失败文案保留服务端原消息。 */
sealed interface CredentialsOutcome<out T> {
    data class Success<T>(val value: T) : CredentialsOutcome<T>
    /** 服务端要求先完成极验人机验证，UI 拿到结果后重试。 */
    data class NeedGeetest(val challenge: GeetestChallenge) : CredentialsOutcome<Nothing>
    /** 密码登录触发 status=2/3 风控：需要验证绑定手机号。 */
    data class RiskVerify(val info: RiskPhoneVerify) : CredentialsOutcome<Nothing>
    data class Failure(val message: String?) : CredentialsOutcome<Nothing>
}

sealed interface CredentialsLoginResult {
    data class Success(val profile: app.islet.client.core.model.user.UserProfile?) : CredentialsLoginResult
    data class Failure(val message: String?) : CredentialsLoginResult
}

interface PasswordLoginRepository {
    suspend fun login(username: String, password: String, geetest: GeetestResult?): CredentialsOutcome<CredentialsLoginResult>
    suspend fun sendRiskSms(info: RiskPhoneVerify, geetest: GeetestResult?): CredentialsOutcome<SmsSendTicket>
    suspend fun verifyRiskPhone(info: RiskPhoneVerify, code: String): CredentialsOutcome<CredentialsLoginResult>
}

interface SmsLoginRepository {
    suspend fun send(cid: Int, tel: String, geetest: GeetestResult?): CredentialsOutcome<SmsSendTicket>
    suspend fun login(cid: Int, tel: String, code: String, captchaKey: String): CredentialsOutcome<CredentialsLoginResult>
}
