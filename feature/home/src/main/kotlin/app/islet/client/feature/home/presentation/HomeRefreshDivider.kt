package app.islet.client.feature.home.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「上 次 浏 览 到 这 里」分割线：线 — 文字 — 线。
 *
 * 竖向间距由这里的 padding 和网格的 `verticalArrangement.spacedBy(12.dp)` 叠加，
 * 所以在网格间距之外再加 4dp，上下各留 16dp，比卡片间距松一点。
 */
@Composable
internal fun HomeRefreshDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DividerLine(Modifier.weight(1f))
        Text(
            text = "上 次 浏 览 到 这 里",
            color = MiuixTheme.colorScheme.primary,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        DividerLine(Modifier.weight(1f))
    }
}

/** 1.5dp 加粗；Hairline 在低密度屏上太细甚至取整消失。 */
@Composable
private fun DividerLine(modifier: Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.5.dp,
        color = MiuixTheme.colorScheme.primary,
    )
}
