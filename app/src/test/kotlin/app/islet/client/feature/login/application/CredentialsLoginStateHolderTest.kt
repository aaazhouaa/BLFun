package app.islet.client.feature.login.application
import app.islet.client.core.domain.CredentialsLoginResult
import app.islet.client.core.domain.CredentialsOutcome
import app.islet.client.core.domain.PasswordLoginRepository
import app.islet.client.core.domain.SmsLoginRepository
import app.islet.client.core.model.user.GeetestChallenge
import app.islet.client.core.model.user.GeetestResult
import app.islet.client.core.model.user.RiskPhoneVerify
import app.islet.client.core.model.user.SmsSendTicket
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 凭证登录状态容器的纯 JVM 测试。 */
class CredentialsLoginStateHolderTest {

    private class FakePasswordRepo(
        var loginOutcome: CredentialsOutcome<CredentialsLoginResult>,
        var smsOutcome: CredentialsOutcome<SmsSendTicket> =
            CredentialsOutcome.Success(SmsSendTicket("key")),
        var verifyOutcome: CredentialsOutcome<CredentialsLoginResult> = loginOutcome,
    ) : PasswordLoginRepository {
        var loginCalls = 0
        var lastGeetest: GeetestResult? = null
        var lastRiskSmsGeetest: GeetestResult? = null
        var verifyCalls = 0
        override suspend fun login(username: String, password: String, geetest: GeetestResult?) =
            loginOutcome.also { loginCalls++; lastGeetest = geetest }
        override suspend fun sendRiskSms(info: RiskPhoneVerify, geetest: GeetestResult?) =
            smsOutcome.also { lastRiskSmsGeetest = geetest }
        override suspend fun verifyRiskPhone(info: RiskPhoneVerify, code: String) =
            verifyOutcome.also { verifyCalls++ }
    }

    private class FakeSmsRepo(
        var sendOutcome: CredentialsOutcome<SmsSendTicket> =
            CredentialsOutcome.Success(SmsSendTicket("captcha")),
        var loginOutcome: CredentialsOutcome<CredentialsLoginResult> =
            CredentialsOutcome.Success(CredentialsLoginResult.Success(null)),
    ) : SmsLoginRepository {
        var sendCalls = 0
        var loginCalls = 0
        override suspend fun send(cid: Int, tel: String, geetest: GeetestResult?) =
            sendOutcome.also { sendCalls++ }
        override suspend fun login(cid: Int, tel: String, code: String, captchaKey: String) =
            loginOutcome.also { loginCalls++ }
    }

    private fun riskInfo() = RiskPhoneVerify(
        tmpCode = "tmp", requestId = "req", source = "risk", hideTel = "138****0000", refererUrl = "u",
    )

    // ------------------------------------------------ 密码登录

    @Test
    fun `password login success sets done and profile`() = runBlocking {
        val repo = FakePasswordRepo(CredentialsOutcome.Success(CredentialsLoginResult.Success(null)))
        val holder = PasswordLoginStateHolder(repo)
        holder.login("user", "pass")
        assertTrue(holder.state.value.done)
        assertEquals("登录成功", holder.state.value.status)
    }

    @Test
    fun `password login failure keeps message`() = runBlocking {
        val repo = FakePasswordRepo(CredentialsOutcome.Failure("密码错误"))
        val holder = PasswordLoginStateHolder(repo)
        holder.login("user", "wrong")
        assertFalse(holder.state.value.done)
        assertEquals("密码错误", holder.state.value.status)
    }

    @Test
    fun `password login need geetest exposes challenge and retry carries result`() = runBlocking {
        val repo = FakePasswordRepo(CredentialsOutcome.Failure("x"))
        val holder = PasswordLoginStateHolder(repo)
        repo.loginOutcome = CredentialsOutcome.NeedGeetest(
            GeetestChallenge("gt", "challenge", "token"),
        )
        holder.login("user", "pass")
        assertNotNull(holder.state.value.geetest)
        assertEquals("gt", holder.state.value.geetest?.geeGt)
        assertFalse(holder.state.value.geetestForRiskSms)
        // 带极验结果重试
        repo.loginOutcome = CredentialsOutcome.Success(CredentialsLoginResult.Success(null))
        holder.login("user", "pass", GeetestResult("challenge", "validate", "seccode", "token"))
        assertEquals("challenge", repo.lastGeetest?.challenge)
        assertTrue(holder.state.value.done)
    }

    @Test
    fun `risk verify flow exposes phone and completes after verify`() = runBlocking {
        val repo = FakePasswordRepo(
            CredentialsOutcome.RiskVerify(riskInfo()),
            verifyOutcome = CredentialsOutcome.Success(CredentialsLoginResult.Success(null)),
        )
        val holder = PasswordLoginStateHolder(repo)
        holder.login("user", "pass")
        assertEquals("138****0000", holder.state.value.risk?.hideTel)
        holder.sendRiskSms()
        assertTrue(holder.state.value.riskCaptchaSent)
        holder.verifyRiskPhone("123456")
        assertEquals(1, repo.verifyCalls)
        assertTrue(holder.state.value.done)
    }

    @Test
    fun `risk sms geetest retries sending instead of login`() = runBlocking {
        val repo = FakePasswordRepo(
            CredentialsOutcome.RiskVerify(riskInfo()),
            smsOutcome = CredentialsOutcome.NeedGeetest(GeetestChallenge("gt", "c", "t")),
        )
        val holder = PasswordLoginStateHolder(repo)
        holder.login("user", "pass")
        holder.sendRiskSms()
        // -105 要求极验：标记成「发短信的极验」，极验结果回填后重发短信而不是重试登录。
        assertTrue(holder.state.value.geetestForRiskSms)
        assertEquals("gt", holder.state.value.geetest?.geeGt)
        repo.smsOutcome = CredentialsOutcome.Success(SmsSendTicket("captcha"))
        holder.sendRiskSms(GeetestResult("c", "v", "s", "t"))
        assertEquals("c", repo.lastRiskSmsGeetest?.challenge)
        assertTrue(holder.state.value.riskCaptchaSent)
        assertFalse(holder.state.value.geetestForRiskSms)
    }

    // ------------------------------------------------ 短信登录

    @Test
    fun `sms send success stores ticket and starts cooldown`() = runBlocking {
        val repo = FakeSmsRepo()
        var now = 1_000_000L
        val holder = SmsLoginStateHolder(repo) { now }
        holder.send(86, "13800000000")
        assertEquals(1, repo.sendCalls)
        assertEquals("验证码已发送，请查收", holder.state.value.status)
        assertEquals(60, holder.cooldownSeconds())
        now += 61_000L
        assertEquals(0, holder.cooldownSeconds())
    }

    @Test
    fun `sms login requires captcha key and fresh code`() = runBlocking {
        val repo = FakeSmsRepo()
        var now = 1_000_000L
        val holder = SmsLoginStateHolder(repo) { now }
        holder.login(86, "13800000000", "123456")
        assertEquals("请先获取验证码", holder.state.value.status)
        assertEquals(0, repo.loginCalls)

        holder.send(86, "13800000000")
        holder.login(86, "13800000000", "123456")
        assertEquals(1, repo.loginCalls)
        assertTrue(holder.state.value.done)

        // 验证码过期
        val repo2 = FakeSmsRepo()
        val holder2 = SmsLoginStateHolder(repo2) { now }
        holder2.send(86, "13800000000")
        now += 6 * 60 * 1000L
        holder2.login(86, "13800000000", "123456")
        assertEquals(0, repo2.loginCalls)
        assertEquals("验证码已过期，请重新获取", holder2.state.value.status)
    }

    @Test
    fun `sms send need geetest exposes challenge`() = runBlocking {
        val repo = FakeSmsRepo(
            sendOutcome = CredentialsOutcome.NeedGeetest(GeetestChallenge("gt", "c", "t")),
        )
        val holder = SmsLoginStateHolder(repo)
        holder.send(86, "13800000000")
        assertNotNull(holder.state.value.geetest)
        assertEquals(0, holder.cooldownSeconds())
    }
}
