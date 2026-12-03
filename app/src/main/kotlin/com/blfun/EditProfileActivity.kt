package com.blfun

import com.blfun.ui.ActivityPageOptions
import android.os.Bundle
import androidx.activity.compose.setContent
import com.blfun.ui.EditProfileScreen
import com.blfun.ui.TeakActivityScaffold

/**
 * 「编辑资料」独立页。入口在用户自己主页的「编辑资料」胶囊（见 SpaceContentActions.follow）。
 */
class EditProfileActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(title = "编辑资料"),
            ) {
                EditProfileScreen()
            }
        }
    }
}
