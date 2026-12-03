package com.blfun

import android.os.Bundle
import androidx.activity.compose.setContent
import com.blfun.ui.ActivityPageOptions
import com.blfun.ui.TeakActivityScaffold

class SubscribedSeasonsActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(title = "我的订阅"),
            ) {
                SubscribedSeasonsScreenRoute()
            }
        }
    }
}
