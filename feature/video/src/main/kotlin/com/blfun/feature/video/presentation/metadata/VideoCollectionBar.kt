package com.blfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.theme.LocalTeakContentColors
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.icon.glass.NotificationFill
import top.yukonga.miuix.kmp.icon.glass.NotificationMuted
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 横栏与展开面板共用的图标尺寸：原来 13–15dp 在一行里过小，与 PiliPlus 的 22 对齐。 */
internal val CollectionIconSize = 22.dp

/** 点击热区不小于 32dp；图标本身仍按 [CollectionIconSize] 绘制。 */
private val CollectionHitSize = 32.dp

/**
 * 合集入口（PiliPlus SeasonPanel 同款）：一条紧凑横栏，显示合集名与当前进度，
 * 点击弹出整表选集面板；不再在详情页内嵌展开列表。
 *
 * 订阅按钮放在最左侧：它只属于合集，不该混进右侧的「进度 + 展开」语义里。
 * [seasonFav] 为 null 表示状态未知（未登录、非 UGC 合集或还没读到），此时不显示按钮。
 */
@Composable
internal fun VideoCollectionBar(
    title: String, count: Int, currentIndex: Int, expanded: Boolean,
    seasonFav: Boolean?, onToggleSeasonFav: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val background = LocalTeakContentColors.current.groupedBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 订阅按钮出现与否不能改变行高：以热区高度为下限，避免状态读回时横栏跳动。
            .heightIn(min = CollectionHitSize)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (seasonFav != null) {
            CollectionIconButton(
                icon = if (seasonFav) MiuixIcons.Glass.NotificationMuted else MiuixIcons.Glass.NotificationFill,
                tint = if (seasonFav) colors.onBackgroundVariant else colors.primary,
                description = if (seasonFav) "取消订阅合集" else "订阅合集",
                onClick = onToggleSeasonFav,
            )
            Spacer(Modifier.width(6.dp))
        }
        AppGlyph(MiuixIcons.Playlist, colors.primary, size = CollectionIconSize)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "合集：$title",
            color = colors.onBackground,
            fontSize = 12.5.sp,
            // 合集名较长时换到第二行，逐行左对齐；靠 weight 吃掉剩余宽度，不被左侧图标挤成居中。
            textAlign = TextAlign.Start,
            maxLines = 2,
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
        AppGlyph(MiuixIcons.ChevronForward, colors.onBackgroundVariant, size = CollectionIconSize)
    }
}

/** 图标按钮：热区固定 [CollectionHitSize]，图形沿用统一尺寸，避免点击时误触整条横栏。 */
@Composable
private fun CollectionIconButton(
    icon: ImageVector,
    tint: Color,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(CollectionHitSize)
            .clip(CircleShape)
            .clickable(interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppGlyph(icon, tint, size = CollectionIconSize, contentDescription = description)
    }
}
