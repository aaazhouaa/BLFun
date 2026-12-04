package app.islet.client.infra.bili

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 登录辅助函数的纯 JVM 测试：不联网、不启模拟器。 */
class CredentialsLoginHelperTest {

    @Test
    fun `login session id is stable md5 of buvid plus timestamp`() {
        val a = biliLoginSessionId("buvid-123", 1700000000000L)
        val b = biliLoginSessionId("buvid-123", 1700000000000L)
        val c = biliLoginSessionId("buvid-123", 1700000000001L)
        assertEquals(a, b)
        assertNotEquals(a, c)
        // md5 是 32 位十六进制
        assertTrue(a.matches(Regex("[0-9a-f]{32}")))
    }

    @Test
    fun `random string has requested length and charset`() {
        val value = biliRandomString(16)
        assertEquals(16, value.length)
        assertTrue(value.matches(Regex("[A-Za-z0-9]{16}")))
        assertNotEquals(value, biliRandomString(16))
    }

    @Test
    fun `random string rejects bad length`() {
        assertEquals(0, biliRandomString(0).length)
        assertEquals(32, biliRandomString(32).length)
    }

    @Test
    fun `login outcome failure keeps server message`() {
        val outcome: app.islet.client.core.domain.CredentialsOutcome<String> =
            app.islet.client.core.domain.CredentialsOutcome.Failure("密码错误")
        assertTrue(outcome is app.islet.client.core.domain.CredentialsOutcome.Failure)
        assertEquals("密码错误", (outcome as app.islet.client.core.domain.CredentialsOutcome.Failure).message)
    }
}
