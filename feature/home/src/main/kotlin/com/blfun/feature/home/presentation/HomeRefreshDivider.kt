package com.blfun.feature.home.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「上 次 浏 览 到 这 里」分割线：线 — 文字 — 线。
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
            text = "上 次 浏 览 到 这 里",
            color = MiuixTheme.colorScheme.primary,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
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
