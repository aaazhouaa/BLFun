package com.blfun.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blfun.core.model.comment.CommentItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun androidx.compose.foundation.layout.RowScope.CommentRowMetadata(item: CommentItem, onReply: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Text(
        text = formatDate(item.ctime),
        color = colors.onBackgroundVariant,
        fontSize = 11.sp,
    )
    if (item.ipLocation.isNotBlank() && com.blfun.feature.settings.presentation.LocalSettingsBindings.current.showIpLocation) {
        Spacer(Modifier.width(6.dp))
        Text(
            // 接口返回「IP属地：xx」，展示层把前缀换成「IP」，地点跟随原文。
            text = "IP" + item.ipLocation.removePrefix("IP属地").trimStart('：', ':', ' ')
                .let { if (it.isBlank()) "" else "：$it" },
            color = colors.onBackgroundVariant,
            fontSize = 11.sp,
        )
    }
}
