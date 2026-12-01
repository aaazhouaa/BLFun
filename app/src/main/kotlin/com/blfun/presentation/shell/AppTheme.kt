package com.blfun


import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

/** HyperOS 色板：B 站主色 + Miuix 表面层级。 */
private val AcPink = Color(0xFFFB7299)
private val AcPinkDeep = Color(0xFFE45C82)
private val HyperBlue = Color(0xFF3482FF)
private val HyperBlueDeep = Color(0xFF1D63D8)

/**
 * 把自定义色压深成深色档，对齐 [AcPink]/[AcPinkDeep] 与 [HyperBlue]/[HyperBlueDeep]
 * 的「浅色档 + 深色档」成对用法：深色底上按钮/徽章底色更深，文字（primary）另按
 * [DarkBrightAlpha] 单独压低，不再依赖提亮自定义色。
 */
private fun Color.deepened(): Color {
    val f = 0.72f
    return Color(red = red * f, green = green * f, blue = blue * f, alpha = alpha)
}

/** 色板不再复制一份全局style；读取本容器的设置，Compose观察同一个来源。 */
internal class AppThemePalette(
    private val currentStyle: () -> Int,
    private val currentCustomColor: () -> Int,
) {
    val brand: Color get() = when (currentStyle()) {
        1 -> HyperBlue
        2 -> Color(currentCustomColor())
        else -> AcPink
    }
    val brandDeep: Color get() = when (currentStyle()) {
        1 -> HyperBlueDeep
        2 -> brand.deepened()
        else -> AcPinkDeep
    }
}

internal val BrandPink: Color get() = AppGraph.themePalette?.brand ?: AcPink
internal val BrandPinkDeep: Color get() = AppGraph.themePalette?.brandDeep ?: AcPinkDeep

/** 深色模式下亮色文字统一降到 69%：纯白在 OLED 黑底上过亮，长时间阅读刺眼。 */
private const val DarkBrightAlpha = 0.69f

internal fun hyperLightColors() = miuixLightColorScheme(
    primary = BrandPink,
    onPrimary = Color.White,
    primaryVariant = BrandPink,
    onPrimaryVariant = Color(0xFF5A2735),
    secondaryVariant = BrandPink,
    onSecondaryVariant = Color.White,
    background = Color(0xFFF3F3F3),
    onBackground = Color(0xFF191919),
    onBackgroundVariant = Color(0xFF6F6F6F),
    surface = Color(0xFFF3F3F3),
    onSurface = Color(0xFF191919),
    surfaceVariant = Color(0xFFECECEC),
    onSurfaceSecondary = Color(0xFF191919).copy(alpha = 0.8f),
    onSurfaceVariantSummary = Color(0xFF6F6F6F),
    disabledOnSurface = Color(0xFF6F6F6F).copy(alpha = 0.5f),
    surfaceContainer = Color(0xFFFFFFFF),
    onSurfaceContainer = Color(0xFF191919),
    onSurfaceContainerVariant = Color(0xFF6F6F6F),
    surfaceContainerHigh = Color(0xFFE8E8E8),
    onSurfaceContainerHigh = Color(0xFF191919),
    surfaceContainerHighest = Color(0xFFE8E8E8),
    onSurfaceContainerHighest = Color(0xFF191919),
    outline = Color(0xFFD9D9D9),
    dividerLine = Color(0xFFE0E0E0),
)

internal fun hyperDarkColors() = miuixDarkColorScheme(
    // primary 同时承担「主题色文字」与「主题色按钮背景」两种用途，统一按亮色处理
    primary = BrandPink.copy(alpha = DarkBrightAlpha),
    onPrimary = Color.White.copy(alpha = DarkBrightAlpha),
    primaryVariant = BrandPinkDeep,
    onPrimaryVariant = Color(0xFFFFD9E3).copy(alpha = DarkBrightAlpha),
    secondaryVariant = BrandPinkDeep,
    onSecondaryVariant = Color.White.copy(alpha = DarkBrightAlpha),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2).copy(alpha = DarkBrightAlpha),
    onBackgroundVariant = Color(0xFFA6A6A6),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F2F2).copy(alpha = DarkBrightAlpha),
    surfaceVariant = Color(0xFF333333),
    onSurfaceSecondary = Color(0xFFF2F2F2).copy(alpha = 0.8f),
    onSurfaceVariantSummary = Color(0xFFA6A6A6),
    disabledOnSurface = Color(0xFFA6A6A6).copy(alpha = 0.5f),
    surfaceContainer = Color(0xFF242424),
    onSurfaceContainer = Color(0xFFF2F2F2).copy(alpha = DarkBrightAlpha),
    onSurfaceContainerVariant = Color(0xFFA6A6A6),
    surfaceContainerHigh = Color(0xFF242424),
    onSurfaceContainerHigh = Color(0xFFF2F2F2).copy(alpha = DarkBrightAlpha),
    surfaceContainerHighest = Color(0xFF2D2D2D),
    onSurfaceContainerHighest = Color(0xFFF2F2F2).copy(alpha = DarkBrightAlpha),
    outline = Color(0xFF404040),
    dividerLine = Color(0xFF393939),
)

/** Material 控件与 Miuix 共用中性色，避免独立页面沿用旧色板。 */
internal fun appMaterialColors(dark: Boolean): androidx.compose.material3.ColorScheme {
    val colors = if (dark) hyperDarkColors() else hyperLightColors()
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = colors.primary,
        background = colors.background,
        onBackground = colors.onBackground,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.onBackgroundVariant,
        surfaceContainer = colors.surfaceContainer,
        surfaceContainerHigh = colors.surfaceContainerHigh,
        surfaceContainerHighest = colors.surfaceContainerHighest,
        outline = colors.outline,
        outlineVariant = colors.dividerLine,
    )
}
