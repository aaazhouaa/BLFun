package app.islet.client
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.OnboardingScreen
import app.islet.client.ui.TeakBareTheme

/** 启动入口：首次进入展示一次「重要提醒」，确认后进主界面。 */
class TermsActivity : IsletActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = AppGraph.settings
        // 只看一次：确认过就直接进主界面。
        if (settings.onboardingAcked) {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                },
            )
            finish()
            return
        }
        applyEdgeToEdge()
        setContent {
            TeakBareTheme(settings = settings) { _, _ ->
                OnboardingScreen(
                    onAccept = {
                        settings.onboardingAcked = true
                        settings.termsAckedVersion = BuildConfig.VERSION_NAME
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TASK,
                                )
                            },
                        )
                        finish()
                    },
                    onExit = { finishAffinity() },
                )
            }
        }
    }
}
