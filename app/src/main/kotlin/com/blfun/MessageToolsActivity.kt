package com.blfun

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.blfun.core.navigation.Route
import com.blfun.navigation.readRouteIntent
import com.blfun.navigation.finishForMissingRoute

class MessageToolsActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val route = readRouteIntent(intent) as? Route.MessageTools
        if (route == null) { finishForMissingRoute("消息页面参数"); return }
        setContent { com.blfun.ui.MessageToolsScreen(route) { finish() } }
    }
}
