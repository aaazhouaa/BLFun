package app.islet.client.core.model.user

/** web/key 返回的密码加密材料：16 位盐（20 秒有效）+ RSA 公钥 PEM。 */
data class PasswordLoginKey(
    val hash: String,
    val publicKey: String,
)

/** 极验（geetest v3）验证结果，由 UI 层 WebView 拿到后传回仓储。 */
data class GeetestResult(
    val challenge: String,
    val validate: String,
    val seccode: String,
    val token: String,
)

/** 短信发送成功后的登录凭据。 */
data class SmsSendTicket(val captchaKey: String)

/** 登录接口触发人机验证时返回的极验挑战参数。 */
data class GeetestChallenge(
    val geeGt: String,
    val geeChallenge: String,
    val recaptchaToken: String,
)

/** 密码登录 status=2/3 风控：需要验证绑定手机号。 */
data class RiskPhoneVerify(
    val tmpCode: String,
    val requestId: String,
    val source: String,
    val hideTel: String?,
    val refererUrl: String,
)
