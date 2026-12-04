package app.islet.client.core.domain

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

/**
 * 解码尺寸优先、播放元数据兜底的宽高。
 *
 * 解码器没出第一帧时 `videoWidth`/`videoHeight` 都是 0，此时若直接回退 16:9，
 * 竖屏视频会先被开成横窗、出帧后再改回来（肉眼就是「先横后竖」）。
 * 播放元数据在拿到播放地址时就有了，可以顶到解码尺寸落地之前。
 * 两者都没有时返回 null，由调用方按播放器已有尺寸或默认值处理。
 */
fun pictureInPictureVideoSize(
    decodedWidth: Int,
    decodedHeight: Int,
    metadataWidth: Int,
    metadataHeight: Int,
): Pair<Int, Int>? = when {
    decodedWidth > 0 && decodedHeight > 0 -> decodedWidth to decodedHeight
    metadataWidth > 0 && metadataHeight > 0 -> metadataWidth to metadataHeight
    else -> null
}
