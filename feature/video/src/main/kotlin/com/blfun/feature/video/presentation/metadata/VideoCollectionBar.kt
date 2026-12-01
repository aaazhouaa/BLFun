package com.blfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.theme.LocalTeakContentColors
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 合集入口（PiliPlus SeasonPanel 同款）：一条紧凑横栏，显示合集名与当前进度，
 * 点击弹出整表选集面板；不再在详情页内嵌展开列表。
 */
@Composable
internal fun VideoCollectionBar(
    title: String, count: Int, currentIndex: Int, expanded: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val background = LocalTeakContentColors.current.groupedBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppGlyph(MiuixIcons.Playlist, colors.primary, size = 15.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "合集：$title",
            color = colors.onBackground,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${currentIndex + 1}/$count",
            color = colors.primary,
            fontSize = 12.sp,
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))
        AppGlyph(MiuixIcons.ChevronForward, colors.onBackgroundVariant, size = 13.dp)
    }
}
