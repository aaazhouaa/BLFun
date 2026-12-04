package app.islet.client.feature.video.presentation

data class HalfMoreState(
    val speed: Float,
    val autoPlayNext: Boolean,
    val loopMode: Int,
    val mirror: Boolean,
    val backgroundPlay: Boolean,
    val subtitlesOn: Boolean,
    val sleepAtMs: Long,
    /** 「修改当前画质」行尾展示的档位名；来自播放器当前投影，不读画质偏好。 */
    val qualityLabel: String,
)

data class HalfMoreSettingsActions(
    val onSpeed: (Float) -> Unit,
    val onAutoPlayNext: () -> Unit,
    val onLoopMode: (Int) -> Unit,
    val onMirror: () -> Unit,
    val onBackgroundPlay: () -> Unit,
    val onSubtitlesToggle: () -> Unit,
    /** 关闭「更多」并打开独立的画质选择 sheet；只切本次播放，不写画质偏好。 */
    val onQualitySettings: () -> Unit,
    /** 关闭「更多」并打开独立的弹幕设置 sheet。 */
    val onDanmakuSettings: () -> Unit,
    /** 关闭「更多」并打开 CDN 设置：只有这一刻才允许测速。 */
    val onCdnSettings: () -> Unit = {},
    val onSleepAt: (Long) -> Unit,
)
