package app.islet.client.feature.video.presentation

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf

internal class FullscreenSeekBarUiStateHolder {
    val pressed = mutableStateOf(false)
    val dragRatio = mutableStateOf(-1f)
    val dragLook = mutableFloatStateOf(0f)
    /** 本次拖动已越过上滑取消阈值：松手时不 seek，进度条回到真实播放位置。 */
    val cancelArmed = mutableStateOf(false)
}
