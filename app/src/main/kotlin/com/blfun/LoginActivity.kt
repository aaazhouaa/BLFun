package com.blfun

import com.blfun.ui.ActivityPageOptions

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.launch
import com.blfun.ui.LoginScreen
import com.blfun.ui.TeakActivityScaffold

class LoginActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val login = AppGraph.createQrLogin()
        val passwordLogin = AppGraph.createPasswordLogin()
        val smsLogin = AppGraph.createSmsLogin()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    showBackButton = false,
                ),
            ) {
                LoginScreen(
                    controller = login,
                    passwordController = passwordLogin,
                    smsController = smsLogin,
                    onBack = { finish() },
                    onSuccess = { profile ->
                        // 登录态写进进程级单例，MainActivity 的 Compose 状态会立即刷新
                        AppGraph.session.value = profile
                        // 凭证登录可能拿不到用户信息，回主壳前兜底刷新一次
                        if (profile == null) {
                            kotlinx.coroutines.GlobalScope.launch { AppGraph.refreshSession() }
                        }
                        finish()
                    },
                )
            }
        }
    }
}
