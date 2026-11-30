package com.blfun

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.blfun.ui.ActivityPageOptions
import com.blfun.ui.TeakActivityScaffold

class UpdateActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        setContent {
            TeakActivityScaffold(settings = AppGraph.settings, onBack = { onBackPressedDispatcher.onBackPressed() },
                options = ActivityPageOptions(title = "检查更新")) { UpdateScreenRoute() }
        }
    }
}
