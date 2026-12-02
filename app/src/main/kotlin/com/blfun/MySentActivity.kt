package com.blfun

import com.blfun.ui.ActivityPageOptions

import android.os.Bundle
import androidx.activity.compose.setContent
import com.blfun.ui.TeakActivityScaffold

class MySentActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    title = "我的评论与弹幕",
                ),
            ) {
                MySentScreenRoute()
            }
        }
    }
}
