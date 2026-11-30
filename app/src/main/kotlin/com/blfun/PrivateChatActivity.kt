package com.blfun

import com.blfun.navigation.readRouteIntent
import com.blfun.navigation.finishForMissingRoute
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.blfun.data.MessageSession

class PrivateChatActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val route = readRouteIntent(intent) as? com.blfun.core.navigation.Route.PrivateChat
        val talkerId = route?.talkerId ?: intent?.getLongExtra("talker_id", 0L) ?: 0L
        if (route == null && !intent.hasExtra("talker_id")) {
            finishForMissingRoute("会话标识")
            return
        }
        val sessionType = route?.sessionType ?: intent?.getIntExtra("session_type", 1) ?: 1
        val name = (route?.name ?: intent?.getStringExtra("name")).orEmpty().ifBlank { "私信" }
        val avatar = (route?.avatar ?: intent?.getStringExtra("avatar")).orEmpty()
        com.blfun.data.LogCollector.record(
            "CHAT",
            "open talker=$talkerId type=$sessionType name=$name",
        )
        val session = MessageSession(
            id = "1_$talkerId",
            talkerId = talkerId,
            sessionType = sessionType,
            name = name,
            avatar = avatar,
            preview = "",
            time = 0L,
            unread = route?.unread ?: intent?.getIntExtra("unread", 0) ?: 0,
            isSystem = false,
            maxSeqno = route?.maxSeqno ?: intent?.getLongExtra("max_seqno", 0L) ?: 0L,
        )
        setContent {
            PrivateChatRoot(session = session)
        }
    }
}
