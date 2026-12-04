package app.islet.client
import app.islet.client.feature.onboarding.application.*
import app.islet.client.feature.settings.application.MemorySettingsPreferences
import app.islet.client.feature.settings.application.SettingsStateHolder
import app.islet.client.feature.settings.application.TestHistoryCodec
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

/** 首次启动只剩「重要提醒」一页：勾选 + 使用条款弹层，没有步骤与设置页。 */
class OnboardingStateHolderTest {
    private class Fixture : AutoCloseable {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val prefs = MemorySettingsPreferences()
        val repository = SettingsStateHolder.create(prefs, TestHistoryCodec, scope)
        fun holder() = OnboardingStateHolder(repository.general)
        override fun close() { scope.cancel() }
    }
    @Test fun initialStateIsConsentPendingWithNoTermsShown() {
        Fixture().use { f ->
            val state = f.holder().state.value
            assertFalse(state.accepted); assertFalse(state.termsViewed); assertFalse(state.showTerms)
            assertFalse(f.repository.onboardingAcked)
        }
    }
    @Test fun openingTermsMarksViewedImmediatelyWithoutAccepting() {
        Fixture().use { f ->
            val holder = f.holder(); holder.openTerms()
            assertTrue(holder.state.value.termsViewed); assertTrue(holder.state.value.showTerms)
            assertFalse(holder.state.value.accepted)
            holder.dismissTerms(); assertTrue(holder.state.value.termsViewed)
            assertFalse(holder.state.value.showTerms)
        }
    }
    /** 唯一一页没有可返回的上一步：返回键只在条款弹层打开时被拦下。 */
    @Test fun backOnlyDismissesTermsAndOtherwiseExits() {
        Fixture().use { f ->
            val holder = f.holder(); holder.openTerms()
            assertFalse(holder.back()); assertFalse(holder.state.value.showTerms)
            assertTrue(holder.state.value.termsViewed)
            assertTrue(holder.back())
            assertEquals(OnboardingUiState(termsViewed = true), holder.state.value)
        }
    }
    @Test fun consentIsIndependentFromHavingOpenedTerms() {
        Fixture().use { f ->
            val holder = f.holder(); holder.setAccepted(true)
            assertFalse(holder.state.value.termsViewed)
            holder.setAccepted(false); assertFalse(holder.state.value.accepted)
            assertFalse(f.repository.onboardingAcked)
        }
    }
    @Test fun acknowledgeWritesOnlyTheOnboardingFlagAndKeepsTermsVersionOwnedByActivity() {
        Fixture().use { f ->
            f.repository.termsAckedVersion = "before"
            val holder = f.holder()
            assertTrue(holder.acknowledge()); assertTrue(holder.acknowledge())
            assertTrue(f.repository.onboardingAcked)
            assertEquals("before", f.repository.termsAckedVersion)
        }
    }
    /** 提醒页不再改设置：勾选、条款与确认都不应碰其余偏好键。 */
    @Test fun consentAndAcknowledgeLeaveOtherPreferencesUntouched() {
        Fixture().use { f ->
            val holder = f.holder()
            val before = f.prefs.values.toMap()
            holder.openTerms(); holder.dismissTerms(); holder.setAccepted(true)
            assertEquals(before, f.prefs.values)
            val writes = f.prefs.applies
            holder.acknowledge()
            assertEquals(writes + 1, f.prefs.applies)
            assertEquals(before + ("onboarding_acked_v4" to true), f.prefs.values)
        }
    }
}
