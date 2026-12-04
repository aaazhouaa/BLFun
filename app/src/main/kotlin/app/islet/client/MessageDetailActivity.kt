package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import app.islet.client.ui.MessageDetailScreen
import app.islet.client.ui.MessageFeedKind

/** 「回复与@」「收到喜欢」「新增粉丝」的二级消息页。 */
class MessageDetailActivity : BLFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val kind = when (intent?.getStringExtra("kind")) {
            "like" -> MessageFeedKind.Like
            "fans" -> MessageFeedKind.Fans
            "system" -> MessageFeedKind.System
            else -> MessageFeedKind.Reply
        }
        setContent {
            MessageDetailScreen(
                kind = kind,
                onBack = ::finish,
                initialTab = if (intent?.getStringExtra("kind") == "at") 2 else 0,
            )
        }
    }
}
