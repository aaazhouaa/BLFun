package com.blfun

import com.blfun.navigateToVideo
import com.blfun.ui.ActivityPageOptions
import android.os.Bundle
import androidx.activity.compose.setContent
import com.blfun.ui.CacheScreen
import com.blfun.ui.TeakActivityScaffold

/** 离线缓存列表。 */
class CacheActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    title = "离线缓存",
                ),
            ) {
                CacheScreen(AppGraph.videoCache) { navigateToVideo(this@CacheActivity, it) }
            }
        }
    }
}
