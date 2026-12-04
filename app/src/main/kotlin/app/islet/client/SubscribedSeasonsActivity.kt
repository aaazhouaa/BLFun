package app.islet.client
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.islet.client.ui.ActivityPageOptions
import app.islet.client.ui.ActivityPageSlots
import app.islet.client.ui.TeakActivityScaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme

class SubscribedSeasonsActivity : IsletActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        val settings = AppGraph.settings
        setContent {
            // 进入合集详情后隐藏 Activity 顶栏，由页面里的合集标题栏接管。
            var inSeason by remember { mutableStateOf(false) }
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(
                    // 标题只显示在返回键右侧（下面用 topBarLeading 画）；
                    // 这里置空，避免滚动时顶栏又浮现一个居中的「我的订阅」。
                    title = null,
                    showTopBar = !inSeason,
                ),
                slots = ActivityPageSlots(
                    topBarLeading = {
                        Text(
                            text = "我的订阅",
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                ),
            ) {
                SubscribedSeasonsScreenRoute(onSeasonOpenChanged = { inSeason = it })
            }
        }
    }
}
