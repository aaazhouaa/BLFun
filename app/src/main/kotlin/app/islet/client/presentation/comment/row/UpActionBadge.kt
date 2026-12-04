package app.islet.client.ui
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「UP赞过」/「UP回复过」标记：主题色文字。
 * 深色模式下色板 primary 已自动降到 80% 不透明度（AppTheme 的 DarkBrightAlpha）。
 */
@Composable
internal fun UpActionBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = MiuixTheme.colorScheme.primary,
        fontSize = 11.sp,
        modifier = modifier,
    )
}
