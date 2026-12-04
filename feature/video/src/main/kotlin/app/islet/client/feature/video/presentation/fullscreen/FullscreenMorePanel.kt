package app.islet.client.feature.video.presentation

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
    /** 顶栏快捷图标是否显示；关掉时这四项没有任何其它入口，只能回收到这里。 */
    showQuickActions: Boolean = true,
    /** 面板之间的跳转：画质行直接复用已有的 [FullscreenPanel.Quality] 面板。 */
    onPanelChanged: (FullscreenPanel) -> Unit = {},
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        PanelHeader("更多", onClose)
        Spacer(Modifier.height(14.dp))
        // 小窗播放/听视频/稍后再看/投屏只在顶栏快捷图标关掉时回收到这里：
        // 顶栏还显示着的时候重复挂一份只是噪音。
        if (quickActionsNeedMorePanelFallback(showQuickActions)) {
            FullscreenMoreQuickActions(actions, onClose)
            Spacer(Modifier.height(14.dp))
        }
        FullscreenMoreSettings(playback, actions, accentColor, info, onPanelChanged)
        Spacer(Modifier.height(10.dp))
    }
}

/** 顶栏快捷图标隐藏后的兜底入口；图标与顶栏同源，点击行为也保持同一条路径。 */
@Composable
private fun FullscreenMoreQuickActions(actions: FullscreenActions, onClose: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        MoreIconRow(label = "小窗播放", glyph = { PipGlyph() }) {
            actions.onPictureInPicture()
            onClose()
        }
        MoreIconRow(label = "听视频", glyph = { HeadphoneGlyph() }) {
            // 和顶栏一致：进入听视频时顺便打开后台播放。
            actions.onBackgroundPlayChanged(true)
            actions.onAudioOnlyChanged(true)
            onClose()
        }
        MoreIconRow(label = "稍后再看", glyph = { WatchLaterGlyph() }) {
            actions.onAddWatchLater()
            onClose()
        }
        MoreIconRow(label = "投屏", glyph = { CastGlyph() }) {
            actions.onCast()
            onClose()
        }
    }
}

@Composable
private fun FullscreenMoreSettings(
    playback: FullscreenPlaybackState, actions: FullscreenActions, accentColor: Color,
    info: FullscreenPlayerInfo, onPanelChanged: (FullscreenPanel) -> Unit,
) {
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
        MoreIconChoiceRow(
            label = "修改当前画质(单次生效)",
            value = qualityMenuLabel(info.qualityLabel),
            glyph = { QualityGlyph() },
        ) {
            // 复用已有画质面板：切换只改本次播放，画质偏好仍由设置页决定。
            onPanelChanged(FullscreenPanel.Quality)
        }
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
