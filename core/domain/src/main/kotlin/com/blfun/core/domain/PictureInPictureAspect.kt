package com.blfun.core.domain

import kotlin.math.roundToInt

/**
 * 小窗要用的显示宽高。
 *
 * Media3 给的 width/height 已经是应用过旋转的显示尺寸，竖屏视频本来就是「高 > 宽」；
 * 唯一还需要折算的是像素宽高比（非方形像素的视频），否则窗口会窄一截或宽一截。
 * 任一侧无效时返回 null，由调用方决定回退值。
 */
fun pictureInPictureDisplaySize(
    width: Int,
    height: Int,
    pixelWidthHeightRatio: Float = 1f,
): Pair<Int, Int>? {
    if (width <= 0 || height <= 0) return null
    val ratio = if (pixelWidthHeightRatio > 0f) pixelWidthHeightRatio else 1f
    if (ratio == 1f) return width to height
    return (width * ratio).roundToInt().coerceAtLeast(1) to height
}
