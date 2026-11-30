package com.blfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons

/**
 * 全屏顶部的快捷图标，排在点赞 / 评论 / 收藏 / 分享正下方。
 *
 * 这四项原在「更多」面板里，全屏没有第二个入口，所以**不受**「全屏显示互动按钮」控制：
 * 跟着一起隐藏就会把这些功能一起锁死（issue #154 同一结论）。
 */
@Composable
internal fun FullscreenHeaderQuickActions(actions: FullscreenActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuickIconAction(
            label = "听视频",
            glyph = { HeadphoneGlyph() },
            onClick = {
                // 和「更多」面板里的旧行为一致：进听视频时顺便打开后台播放。
                actions.onBackgroundPlayChanged(true)
                actions.onAudioOnlyChanged(true)
            },
        )
        Spacer(Modifier.width(2.dp))
        QuickIconAction(
            label = "稍后再看",
            glyph = { AppGlyph(LucideIcons.Clock, Color.White, size = 21.dp) },
            onClick = actions.onAddWatchLater,
        )
        Spacer(Modifier.width(2.dp))
        QuickIconAction(
            label = "小窗播放",
            glyph = { AppGlyph(LucideIcons.PictureInPicture2, Color.White, size = 21.dp) },
            onClick = actions.onPictureInPicture,
        )
        Spacer(Modifier.width(2.dp))
        QuickIconAction(
            label = "投屏",
            glyph = { CastGlyph() },
            onClick = actions.onCast,
        )
    }
}

@Composable
private fun QuickIconAction(
    label: String,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}
