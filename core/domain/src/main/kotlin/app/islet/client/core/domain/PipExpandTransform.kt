package app.islet.client.core.domain

/**
 * 画中画展开补间的一帧：把画面从 [from] 矩形（小窗在屏幕上的位置）
 * 变换到 [to] 矩形（页面里播放器的正常位置）只需要平移与等比缩放。
 *
 * 返回 `(offsetX, offsetY, scale)`：先按 scale 以自身中心缩放，再平移到目标左上角。
 * 两个矩形任一无效（未量到）时返回 null，调用方跳过补间直接正常布局。
 */
fun pipExpandTransform(
    from: List<Int>,
    to: List<Int>,
    fraction: Float,
): Triple<Float, Float, Float>? {
    if (from.size != 4 || to.size != 4) return null
    val fromWidth = (from[2] - from[0]).toFloat()
    val fromHeight = (from[3] - from[1]).toFloat()
    val toWidth = (to[2] - to[0]).toFloat()
    val toHeight = (to[3] - to[1]).toFloat()
    if (fromWidth <= 0f || fromHeight <= 0f || toWidth <= 0f || toHeight <= 0f) return null
    val eased = fraction.coerceIn(0f, 1f)
    // 宽高按同一比例插值：窗口与画面永远是同一个宽高比，分开插值会出现拉伸。
    val scale = (fromWidth / toWidth) + (1f - fromWidth / toWidth) * eased
    val left = from[0] + (to[0] - from[0]) * eased
    val top = from[1] + (to[1] - from[1]) * eased
    val centerX = to[0] + toWidth / 2f
    val centerY = to[1] + toHeight / 2f
    // graphicsLayer 的平移以缩放后的中心为基准，先把插值左上角换算回中心偏移。
    val offsetX = left + toWidth * scale / 2f - centerX
    val offsetY = top + toHeight * scale / 2f - centerY
    return Triple(offsetX, offsetY, scale)
}
