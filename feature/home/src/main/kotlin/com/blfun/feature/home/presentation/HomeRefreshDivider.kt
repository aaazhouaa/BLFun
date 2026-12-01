package com.blfun.feature.home.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「上次浏览到这里」分割线：细线 — 文字 — 细线。
 *
 * 竖向间距不在这里加：网格本身 `verticalArrangement.spacedBy(12.dp)`，
 * 这里再叠一层 padding 会变成 24dp，和卡片间距对不上。
 */
@Composable
internal fun HomeRefreshDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DividerLine(Modifier.weight(1f))
        Text(
            text = "上次浏览到这里",
            color = MiuixTheme.colorScheme.onBackgroundVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        DividerLine(Modifier.weight(1f))
    }
}

/** 用 Hairline 而不是 0.5dp：低密度屏上 0.5dp 会被取整成 0px，线直接消失。 */
@Composable
private fun DividerLine(modifier: Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = Dp.Hairline,
        color = MiuixTheme.colorScheme.dividerLine,
    )
}
