package app.islet.client.playback
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.util.Rational
import app.islet.client.R
import app.islet.client.core.application.PlaybackSnapshot
import app.islet.client.core.domain.pictureInPictureVideoSize
import app.islet.client.core.domain.playbackIntentIsPlaying
import app.islet.client.infra.playback.MediaPlaybackSession
import app.islet.client.ui.MediaActionReceiver

/** 解码尺寸还没出来时 `videoWidth`/`videoHeight` 都是 0，此时按横屏给窗口。 */
private val DefaultAspectRatio = Rational(16, 9)

/**
 * Android 对 PiP 宽高比有硬性上限（`PictureInPictureParams.build()` 越界直接抛 IllegalArgumentException）：
 * 2.39:1 与 1:2.39。超宽视频（如 32:9）也要先夹进这个区间才能交给系统。
 */
private const val MaxAspectNum = 239
private const val MaxAspectDen = 100

internal fun pictureInPictureAspectRatio(width: Int, height: Int): Rational {
    if (width <= 0 || height <= 0) return DefaultAspectRatio
    val aspect = width.toDouble() / height
    return when {
        aspect > MaxAspectNum.toDouble() / MaxAspectDen -> Rational(MaxAspectNum, MaxAspectDen)
        aspect < MaxAspectDen.toDouble() / MaxAspectNum -> Rational(MaxAspectDen, MaxAspectNum)
        else -> Rational(width, height)
    }
}

internal fun buildPictureInPictureParams(
    width: Int,
    height: Int,
    actions: List<RemoteAction> = emptyList(),
    sourceRect: Rect? = null,
): PictureInPictureParams {
    val builder = PictureInPictureParams.Builder()
        .setAspectRatio(pictureInPictureAspectRatio(width, height))
    if (actions.isNotEmpty()) builder.setActions(actions)
    // 转场从视频矩形开始/回到它，而不是拿整个窗口缩放。坐标必须是窗口坐标。
    if (sourceRect != null && sourceRect.width() > 0 && sourceRect.height() > 0) {
        runCatching { builder.setSourceRectHint(sourceRect) }
    }
    // 不关 seamless resize：小窗只渲染播放器子树，逐帧 resize 的重排开销已经很小；
    // 关掉反而让系统先按旧窗口硬切一帧再改比例，看起来就是「先闪一下再变」。
    return builder.build()
}

/** 页面发布的视频矩形（left, top, right, bottom）转成窗口坐标的 `Rect`；未量到时为 null。 */
internal fun List<Int>.toSourceRectHint(): Rect? =
    if (size == 4) Rect(this[0], this[1], this[2], this[3]) else null

/** 小窗参数按真实尺寸（解码优先、播放元数据兜底）与当前播放状态组装。 */
internal fun Context.pictureInPictureParamsFor(
    snapshot: PlaybackSnapshot,
    sourceRect: Rect? = null,
): PictureInPictureParams {
    // 解码尺寸还没出来时用播放元数据：否则竖屏视频会先被开成 16:9 横窗、出帧后再改回来。
    // 两者都没有时退回 16:9。
    val (width, height) = pictureInPictureVideoSize(
        snapshot.videoWidth, snapshot.videoHeight,
        snapshot.sourceVideoWidth, snapshot.sourceVideoHeight,
    ) ?: (16 to 9)
    return buildPictureInPictureParams(
        width,
        height,
        pictureInPictureActions(playbackIntentIsPlaying(snapshot.ended, snapshot.playWhenReady)),
        sourceRect,
    )
}

/** 小窗按钮：±10 秒与播放/暂停，转发到通知栏同一个 receiver。 */
internal fun Context.pictureInPictureActions(playing: Boolean): List<RemoteAction> = listOf(
    remoteAction(R.drawable.ic_pip_rewind, "后退 10 秒", MediaPlaybackSession.ACTION_REWIND, 21),
    remoteAction(
        if (playing) R.drawable.ic_pip_pause else R.drawable.ic_pip_play,
        if (playing) "暂停" else "播放",
        MediaPlaybackSession.ACTION_TOGGLE,
        22,
    ),
    remoteAction(R.drawable.ic_pip_forward, "前进 10 秒", MediaPlaybackSession.ACTION_FORWARD, 23),
)

private fun Context.remoteAction(
    iconRes: Int,
    title: String,
    action: String,
    requestCode: Int,
): RemoteAction = RemoteAction(
    Icon.createWithResource(this, iconRes),
    title,
    title,
    PendingIntent.getBroadcast(
        this,
        requestCode,
        Intent(this, MediaActionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    ),
)