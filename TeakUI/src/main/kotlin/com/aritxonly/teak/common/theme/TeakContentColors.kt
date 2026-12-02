package com.aritxonly.teak.common.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** 平铺内容页使用中性底色，分组区域使用独立色阶，避免跟随卡片色阶。 */
data class TeakContentColors(val background: Color, val groupedBackground: Color, val glassHighlight: Color = Color.White)

internal fun teakContentColors(dark: Boolean) = if (dark) {
    TeakContentColors(Color(0xFF1E1E1E), Color(0xFF2A2A2A))
} else {
    TeakContentColors(Color.White, Color(0xFFF3F3F3))
}

val LocalTeakContentColors = staticCompositionLocalOf { teakContentColors(false) }

/** 黑白详情页只增强控件内容及柔光，不增加底色或外描边。 */
val LocalTeakControlEmphasis = staticCompositionLocalOf { false }
