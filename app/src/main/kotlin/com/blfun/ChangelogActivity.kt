package com.blfun

import com.blfun.ui.ActivityPageOptions

import android.os.Bundle
import androidx.activity.compose.setContent
import com.blfun.ui.ChangelogScreen
import com.blfun.ui.TeakActivityScaffold

class ChangelogActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    title = "更新日志",
                ),
            ) {
                ChangelogScreen(onBack = { finish() })
            }
        }
    }
}
