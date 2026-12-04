package app.islet.client.ui
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.purebilibili.danmaku.engine.DanmakuRenderConfig
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import top.yukonga.miuix.kmp.theme.MiuixTheme
import app.islet.client.feature.video.presentation.DANMAKU_TEXT_SIZE_SP


internal const val BASE_TRAVEL_MS = 8_500f
internal const val FIXED_SHOW_MS = 4_000L
@Composable
internal fun danmakuEngineConfig(drawing: DanmakuLayerDrawing, viewSize: IntSize, playbackSpeed: Float): DanmakuRenderConfig {
    val density = LocalDensity.current
    val baseTextPx = with(density) { DANMAKU_TEXT_SIZE_SP.sp.toPx() } * drawing.fontScale
    val strokePx = with(density) { drawing.stroke.dp.toPx() }
    val area = drawing.area
    val speed = drawing.speed
    val subtitleGuard = drawing.subtitleGuard
    val portraitGuard = drawing.portraitGuard
    val typeface = remember { Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    val lineHeightPx = (baseTextPx * 1.9f).coerceAtLeast(1f)
    val heightPx = viewSize.height.toFloat()
    val lineCount = if (heightPx > 0f) {
        // 一页最多 9 行；行高加大后上下弹幕不会挤在一起。
        (((heightPx * area) / lineHeightPx).toInt()).coerceIn(1, 9)
    } else {
        1
    }
    val bottomMarginPx = with(density) {
        (64.dp + if (subtitleGuard) 22.dp else 0.dp).toPx()
    }
    // UP 自弹幕徽章取主题色；深色模式下把底色调暗 80%（保留品牌色相，不再刺眼）。
    val upBadgeColor = MiuixTheme.colorScheme.primary.let { primary ->
        val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        val argb = primary.toArgb()
        if (dark) {
            val f = 0.2f
            val a = android.graphics.Color.alpha(argb)
            val r = (android.graphics.Color.red(argb) * f).toInt()
            val g = (android.graphics.Color.green(argb) * f).toInt()
            val b = (android.graphics.Color.blue(argb) * f).toInt()
            android.graphics.Color.argb(a, r, g, b)
        } else {
            argb
        }
    }
    return DanmakuRenderConfig(
        alpha = 255,
        textSizePx = baseTextPx,
        typeface = typeface,
        strokeWidthPx = strokePx,
        strokeColor = 0xE6000000.toInt(),
        // 弹幕速度设置 + 视频倍速：引擎自己按真实时间走，时长要一起缩放。
        scrollDurationMs = (BASE_TRAVEL_MS / (speed * playbackSpeed.coerceAtLeast(0.1f)))
            .toLong()
            .coerceAtLeast(1L),
        lineHeightPx = lineHeightPx,
        lineMarginPx = 0f,
        lineCount = lineCount,
        // 行位置只由 lineCount / lineHeight 决定；计数让位通过引擎的 reservedTop 单独拦截，
        // 不能改 marginTop，否则会让屏上已有弹幕重新排版。
        topMarginPx = 0f,
        bottomMarginPx = bottomMarginPx,
        pinnedDurationMs = FIXED_SHOW_MS,
        playSpeedPercent = 100,
        maskEnabled = portraitGuard,
        upBadgeColor = upBadgeColor,
    )

}
