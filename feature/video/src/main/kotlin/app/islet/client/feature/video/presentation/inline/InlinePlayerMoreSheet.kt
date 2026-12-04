package app.islet.client.feature.video.presentation

import com.aritxonly.teak.common.modal.TeakActionSheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HalfScreenMoreSheet(
    visible: Boolean, onDismiss: () -> Unit,
    state: HalfMoreState, settings: HalfMoreSettingsActions,
    accentColor: androidx.compose.ui.graphics.Color,
    /** 播放器下边界给出的高度上限：面板不能盖住半屏画面。 */
    maxBodyHeight: androidx.compose.ui.unit.Dp? = null,
) {

    val now = System.currentTimeMillis()
    val timerMinutes = if (state.sleepAtMs > now) {
        ((state.sleepAtMs - now + 59_999L) / 60_000L).toInt()
    } else {
        0
    }
    TeakActionSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = "更多",
        maxBodyHeight = maxBodyHeight,
    ) {
        Column(
            // TeakActionSheet 的内容本身已是可滚动的，这里不能再套一层 verticalScroll：
            // 内层滚动会拿到无限高约束，直接抛 IllegalStateException。
            modifier = Modifier.fillMaxWidth(),
        ) {
            // 快捷行（稍后再看 / 缓存 / 小窗播放 / 投屏）已按入口重组搬走：
            // 前两项进详情页互动栏，小窗播放进播放器右上角，投屏本就在右上角。
            HalfMorePlaybackSettings(state, settings, timerMinutes, accentColor)
            HalfMoreExtraSettings(state, settings, accentColor)
        }
    }
}

@Composable
private fun HalfMorePlaybackSettings(state: HalfMoreState, settings: HalfMoreSettingsActions, timerMinutes: Int, accentColor: androidx.compose.ui.graphics.Color) {
    val colors = MiuixTheme.colorScheme
    HalfSpeedRow(
        speed = state.speed,
        accentColor = accentColor,
        onSelect = settings.onSpeed,
    )
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "自动连播",
        checked = state.autoPlayNext,
        glyph = { AutoPlayNextGlyph(colors.onBackground) },
        onToggle = settings.onAutoPlayNext,
    )
    HalfLoopRow(loopMode = state.loopMode, onSelect = settings.onLoopMode, accentColor = accentColor)
    HalfMoreChoiceRow(
        label = "定时关闭",
        value = if (timerMinutes > 0) "${timerMinutes}分钟" else "不开启",
        glyph = { TimerGlyph(colors.onBackground) },
    ) {
        val next = when {
            timerMinutes <= 0 -> 15
            timerMinutes <= 15 -> 30
            timerMinutes <= 30 -> 60
            else -> 0
        }
        settings.onSleepAt(if (next == 0) 0L else System.currentTimeMillis() + next * 60_000L)
    }
}

@Composable
private fun HalfMoreExtraSettings(
    state: HalfMoreState, settings: HalfMoreSettingsActions,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    val colors = MiuixTheme.colorScheme
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "后台听视频",
        checked = state.backgroundPlay,
        glyph = { BackgroundListenGlyph(colors.onBackground) },
        onToggle = settings.onBackgroundPlay,
    )
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "字幕",
        checked = state.subtitlesOn,
        glyph = { SubtitleGlyph(colors.onBackground) },
        onToggle = settings.onSubtitlesToggle,
    )
    HalfMoreChoiceRow(
        label = "修改当前画质(单次生效)",
        value = state.qualityLabel,
        glyph = { QualityGlyph(colors.onBackground) },
    ) {
        // 只改这一次播放的档位，画质偏好仍由设置页决定。
        settings.onQualitySettings()
    }
    HalfMoreChoiceRow(
        label = "弹幕设置",
        value = "",
        glyph = { DanmakuSettingGlyph(colors.onBackground) },
    ) {
        // 叠一层新的 sheet，「更多」先留在下面，关掉弹幕设置就回到这里。
        settings.onDanmakuSettings()
    }
    HalfMoreChoiceRow(
        label = "CDN 设置",
        value = "",
        glyph = { CdnSettingGlyph(colors.onBackground) },
    ) {
        // 只有点进来才会创建选择器并测速；「更多」展开时完全不发网络请求。
        settings.onCdnSettings()
    }
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "镜像翻转",
        checked = state.mirror,
        glyph = { MirrorGlyph(colors.onBackground) },
        onToggle = settings.onMirror,
    )
}
