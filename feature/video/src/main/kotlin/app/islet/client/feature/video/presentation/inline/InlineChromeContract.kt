package app.islet.client.feature.video.presentation

data class InlineChromeState(
    val playing: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val bufferedMs: Long,
    val scrubbing: Boolean,
    val seekLook: Float,
    val immersiveStatusBar: Boolean,
)

data class InlineChromeActions(
    val onBack: () -> Unit,
    val onHome: () -> Unit,
    val onPlayPause: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onScrubStart: () -> Unit,
    val onScrubEnd: () -> Unit,
    val onScrubLook: (Float) -> Unit,
    /** 拖动中的预览位置（ms），-1 表示未拖动；用于居中时间浮层。 */
    val onScrubPreview: (Long) -> Unit,
    /** 上滑越过取消阈值；为 true 时松手不 seek。 */
    val onScrubCancel: (Boolean) -> Unit,
    val onFullscreen: () -> Unit,
    val onListen: () -> Unit,
    val onPictureInPicture: () -> Unit,
    val onCast: () -> Unit,
    val onMore: () -> Unit,
)
