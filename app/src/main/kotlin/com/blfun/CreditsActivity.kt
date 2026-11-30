package com.blfun

import com.blfun.ui.ActivityPageOptions

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.blfun.ui.CreditsScreen
import com.blfun.ui.TeakActivityScaffold

class CreditsActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    title = "引用",
                ),
            ) {
                CreditsScreen()
            }
        }
    }
}
