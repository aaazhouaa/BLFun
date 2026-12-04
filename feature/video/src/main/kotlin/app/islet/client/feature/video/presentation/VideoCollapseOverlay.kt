package app.islet.client.feature.video.presentation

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

@Composable
fun androidx.compose.foundation.layout.BoxScope.VideoCollapseOverlay(
    fullscreen: Boolean, collapseProgress: Float, playerBlockHeight: Dp, statusTop: Dp,
    playIcon: Int, onRestorePlay: () -> Unit, onBack: () -> Unit,
    onHome: () -> Unit,
    /** 收起到底时是否盖住画面并显示收起态工具条：播放中的竖屏视频只压缩显示区域，不遮不显。 */
    hidesPicture: Boolean = true,
    /** 已播完：中间那颗入口改成「重新播放」，否则是暂停后的「继续播放」。 */
    ended: Boolean = false,
) {
    // 随着收起进度给整个播放器盖一层遮罩；收满时完全不透明。
    // 遮罩取视频页整页铺的底色（LocalTeakContentColors，浅色纯白 / 深色 #1E1E1E），
    // 而不是主题强调色，也不再用 #262626 那种自定义灰：收满后这一块就应该和
    // 页面本身同色。MiuixTheme.background 浅色是 #F3F3F3，与页面纯白对不上，
    // 用它会在遮罩与下方内容之间留一道色差。
    val background = com.aritxonly.teak.common.theme.LocalTeakContentColors.current.background
    // 页面底色上白字 / 黑字都够对比：深色 #1E1E1E 沿用白色（与原效果一致），
    // 浅色白底改用 onBackground，否则原本硬编码的白字压在白底上完全看不见。
    val darkTheme = background.luminance() < 0.5f
    val contentColor = if (darkTheme) Color.White
        else top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground
    if (!fullscreen && hidesPicture && collapseProgress > 0.001f) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(playerBlockHeight)
                .background(background.copy(alpha = collapseProgress)),
        )
    }

    // 收起态顶栏只在画面被收起（横屏视频，或暂停/播完的竖屏视频）时出现，
    // 播放中的竖屏视频只缩显示区域，压到最小也不出工具栏。
    val collapsedPlayAlpha = (((collapseProgress - 0.85f) / 0.15f).coerceIn(0f, 1f)) *
        (if (darkTheme) 0.69f else 1f)
    if (!fullscreen && hidesPicture && collapsedPlayAlpha > 0.01f) {
        CollapsedChromeBar(statusTop, collapsedPlayAlpha, contentColor, playIcon, ended,
            onRestorePlay, onBack, onHome)
    }
}

/** 收起态顶栏：中间恢复播放，左侧返回 + 回首页，三个入口共用同一行。 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.CollapsedChromeBar(
    statusTop: Dp, alpha: Float, contentColor: Color, playIcon: Int, ended: Boolean,
    onRestorePlay: () -> Unit, onBack: () -> Unit, onHome: () -> Unit,
) {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = statusTop)
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { this.alpha = alpha },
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
                PlayGlyph(playIcon, tint = contentColor, size = 16.dp)
            }
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (ended) "重新播放" else "继续播放",
                color = contentColor,
                fontSize = 15.sp,
            )
        }
        // 收起态左侧返回键：和中间入口同一行，点它退出页面（走后台播放交棒逻辑）。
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
                    tint = contentColor,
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
                InlineHomeGlyph(tint = contentColor)
            }
        }
    }
}
