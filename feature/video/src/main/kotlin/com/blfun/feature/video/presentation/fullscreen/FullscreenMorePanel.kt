package com.blfun.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun MorePanel(
    info: FullscreenPlayerInfo,
    playback: FullscreenPlaybackState,
    actions: FullscreenActions,
    onClose: () -> Unit,
    accentColor: Color,
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        PanelHeader("更多", onClose)
        Spacer(Modifier.height(14.dp))
        // 听视频/稍后再看/小窗播放/投屏四个快捷项已移出本面板：
        // 前三项落到视频右上角与全屏顶部互动条下方，投屏在视频右上角本来就有入口。
        FullscreenMoreSettings(playback, actions, accentColor)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun FullscreenMoreSettings(playback: FullscreenPlaybackState, actions: FullscreenActions, accentColor: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        MoreIconSwitchRow(
            label = "自动连播",
            accentColor = accentColor,
            checked = playback.autoPlayNext,
            glyph = { AutoPlayNextGlyph() },
        ) {
            actions.onAutoPlayNextChanged(!playback.autoPlayNext)
        }
        MoreLoopRow(
            loopMode = playback.loopMode,
            accentColor = accentColor,
            onSelect = { actions.onLoopModeChanged(it) },
        )
        MoreIconSwitchRow(
            label = "镜像翻转",
            accentColor = accentColor,
            checked = playback.mirror,
            glyph = { MirrorGlyph() },
        ) {
            actions.onMirrorChanged(!playback.mirror)
        }
        MoreIconSwitchRow(
            label = "后台听视频",
            accentColor = accentColor,
            checked = playback.backgroundPlay,
            glyph = { BackgroundListenGlyph() },
        ) {
            actions.onBackgroundPlayChanged(!playback.backgroundPlay)
        }
        MoreIconChoiceRow(
            label = "画面尺寸",
            value = when (playback.resizeMode) {
                1 -> "填充"
                2 -> "裁剪"
                else -> "适应"
            },
            glyph = { ResizeGlyph() },
        ) {
            actions.onResizeModeChanged((playback.resizeMode + 1) % 3)
        }
        MoreIconChoiceRow(
            label = "色觉辅助",
            value = when (playback.colorAssist) {
                1 -> "灰度"
                2 -> "高对比"
                else -> "不开启"
            },
            glyph = { ColorAssistGlyph() },
        ) {
            actions.onColorAssistChanged((playback.colorAssist + 1) % 3)
        }
    }
}
