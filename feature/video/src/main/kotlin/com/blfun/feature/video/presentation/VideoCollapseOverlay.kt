package com.blfun.ui

import com.aritxonly.teak.common.player.PlayGlyph

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ExpandLess

@Composable
fun androidx.compose.foundation.layout.BoxScope.VideoCollapseOverlay(
    fullscreen: Boolean, collapseProgress: Float, playerBlockHeight: Dp, statusTop: Dp,
    accentColor: Color, playIcon: Int, onRestorePlay: () -> Unit, onBack: () -> Unit,
    onHome: () -> Unit,
    /** 横屏视频收起时画面隐藏，需要遮罩；竖屏视频最小态仍全宽显示，不遮。 */
    hidesPicture: Boolean = true,
    playing: Boolean = false,
) {
    // 随着收起进度给整个播放器盖一层遮罩；收满时完全不透明。
    // 深色模式用 #262626 的深灰替代主题色，避免收起态整块发粉；浅色仍用主题强调色。
    // 竖屏视频最小态画面仍全宽显示，不盖遮罩，只在画面上叠收起态工具栏。
    if (!fullscreen && hidesPicture && collapseProgress > 0.001f) {
        val darkTheme = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background.luminance() < 0.5f
        val maskColor = if (darkTheme) {
            androidx.compose.ui.graphics.Color(0xFF262626)
        } else {
            accentColor
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(playerBlockHeight)
                .background(maskColor.copy(alpha = collapseProgress)),
        )
    }

    // 收起态顶栏：竖屏最小态画面可见，工具栏按 PiliPlus 悬浮形式更早淡入（0.6 起）；
    // 横屏隐藏画面时保持原 0.85 阈值，避免遮罩未盖满就出现入口。
    val darkTheme = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background.luminance() < 0.5f
    val revealFrom = if (hidesPicture) 0.85f else 0.6f
    val collapsedPlayAlpha = (((collapseProgress - revealFrom) / (1f - revealFrom)).coerceIn(0f, 1f)) *
        (if (darkTheme && hidesPicture) 0.69f else 1f)
    if (!fullscreen && collapsedPlayAlpha > 0.01f) {
        CollapsedChromeBar(statusTop, collapsedPlayAlpha, playIcon, playing, onRestorePlay, onBack, onHome,
            floating = !hidesPicture)
    }
}

/** 收起态顶栏：中间恢复播放，左侧返回 + 回首页，三个入口共用同一行。 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.CollapsedChromeBar(
    statusTop: Dp, alpha: Float, playIcon: Int, playing: Boolean,
    onRestorePlay: () -> Unit, onBack: () -> Unit, onHome: () -> Unit,
    /** 竖屏最小态：画面可见，工具栏做成半透明悬浮条（PiliPlus 悬浮工具栏）。 */
    floating: Boolean,
) {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = statusTop)
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { this.alpha = alpha }
            .then(
                if (floating) Modifier.background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f),
                            androidx.compose.ui.graphics.Color.Transparent,
                        ),
                    ),
                ) else Modifier
            ),
    ) {
        // 播放入口保持整行居中：点整行都恢复播放。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clickable(interactionSource = null, indication = null) {
                    onRestorePlay()
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (playing) {
                    Icon(
                        imageVector = MiuixIcons.ExpandLess,
                        contentDescription = "展开画面",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    PlayGlyph(playIcon, tint = Color.White, size = 16.dp)
                }
            }
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (playing) "展开画面" else "立即播放",
                color = Color.White,
                fontSize = 15.sp,
            )
        }
        // 收起态左侧返回键：和「立即播放」同一行，点它退出页面（走后台播放交棒逻辑）。
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(interactionSource = null, indication = null) {
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.ChevronBackward,
                    contentDescription = "返回",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            // 回首页：直接复用半屏播放器左上角那颗首页图标，不另画一套。
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(interactionSource = null, indication = null) {
                        onHome()
                    },
                contentAlignment = Alignment.Center,
            ) {
                InlineHomeGlyph(tint = Color.White)
            }
        }
    }
}
