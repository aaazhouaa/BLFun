package com.blfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule

@Composable
fun BoxScope.PlayerStatusOverlays(
    ui: VideoPlayerUiStateHolder,
    fullscreen: Boolean,
    durationMs: Long,
    playIcon: Int,
    buffering: @Composable (Modifier) -> Unit,
) {
    val showBuffering by ui.showBuffering
    // 超过 1.5s 仍缓冲才显示小电视；首帧前的封面由页面组装层显示。

    // 播放中加载：粉色矢量小电视 + 三点省略号 + 正在缓冲...
    if (showBuffering) {
        buffering(Modifier.align(Alignment.Center))
    }

    // 播放结束后不再压暗画面、也不再显示「播放完成 / 重新播放」：末帧保持原样，
    // 重播由双击、播放键或媒体键触发（Media3PlaybackController.play() 自带回 0 分支）。
    PlayerBoostOverlay(ui, fullscreen, playIcon)
    PlayerGestureTips(ui, durationMs)
}

@Composable
private fun BoxScope.PlayerBoostOverlay(ui: VideoPlayerUiStateHolder, fullscreen: Boolean, playIcon: Int) {
    val boosting by ui.boosting
    val boostSpeed by ui.boostSpeed
    if (boosting) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(if (fullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(top = 12.dp)
                .clip(Capsule())
                .background(Color.Black.copy(alpha = 0.50f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BoostTriangles(playIcon)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = String.format(
                        java.util.Locale.US,
                        "%.1f× 倍速播放中",
                        boostSpeed,
                    ),
                    color = Color.White,
                    fontSize = 12.sp,
                )
            }
        }
    }

}

@Composable
private fun BoxScope.PlayerGestureTips(ui: VideoPlayerUiStateHolder, durationMs: Long) {
    val brightnessTip by ui.brightnessTip
    val volumeTip by ui.volumeTip
    val seekPreviewMs by ui.seekPreviewMs
    val seekCancelArmed by ui.seekCancelArmed
    brightnessTip?.let { value ->
        GestureIconTip(
            brightness = true,
            value = value,
            modifier = Modifier.align(Alignment.Center),
        )
    }
    volumeTip?.let { value ->
        GestureIconTip(
            brightness = false,
            value = value,
            modifier = Modifier.align(Alignment.Center),
        )
    }
    if (seekPreviewMs >= 0L) {
        GestureTip(
            label = "${formatPlayTime(seekPreviewMs)} / ${formatPlayTime(durationMs)}",
            hint = if (seekCancelArmed) "松手取消" else null,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        )
    }

}
