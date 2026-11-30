package com.blfun

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.blfun.ui.OnboardingScreen
import com.blfun.ui.TeakBareTheme

/** 启动入口：首次进入展示一次「重要提醒」，确认后进主界面。 */
class TermsActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.blfun.data.LogCollector.init(applicationContext)
        AppGraph.ensure(applicationContext)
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
        enableEdgeToEdge()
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
