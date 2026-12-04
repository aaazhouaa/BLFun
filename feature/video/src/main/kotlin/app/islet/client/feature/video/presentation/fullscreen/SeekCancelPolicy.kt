package app.islet.client.feature.video.presentation

/**
 * 进度条拖动时的「上滑取消」判定。
 *
 * 为什么用回差：手指停在阈值线上会来回抖几像素，若只看一条线，触感反馈会被连续触发成震动风暴，
 * 提示文案也会闪烁。所以进入要越过 [SEEK_CANCEL_ENTER_DP]，退出要退到更靠内的一侧才解除。
 */
internal const val SEEK_CANCEL_ENTER_DP = 50f
internal const val SEEK_CANCEL_EXIT_HYSTERESIS_DP = 8f

/**
 * @param upDyPx 相对按下点的上移距离（向下为负，上滑为正）
 * @param enterPx 进入取消态的阈值像素
 * @param exitPx 解除取消态的阈值像素，需小于 [enterPx]
 * @param wasArmed 上一个事件里是否已处于取消态
 */
internal fun seekCancelArmed(upDyPx: Float, enterPx: Float, exitPx: Float, wasArmed: Boolean): Boolean =
    if (wasArmed) upDyPx > exitPx else upDyPx >= enterPx
