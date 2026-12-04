package app.islet.client.ui
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 「我的」页的订阅入口：与设置卡同款单行，不挤进四个快捷图标那一行。 */
@Composable
internal fun MineSubscriptionCard(onSubscriptions: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val haptics = rememberTeakHaptics()
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        colors = CardDefaults.defaultColors(color = colors.surfaceContainer, contentColor = colors.onSurfaceContainer),
    ) {
        ArrowPreference(
            title = "我的订阅",
            onClick = { haptics.tap(); onSubscriptions() },
            startAction = {
                Icon(
                    MiuixIcons.Playlist,
                    contentDescription = null,
                    tint = colors.onSurfaceContainer,
                    modifier = Modifier.size(22.dp),
                )
            },
        )
    }
}
