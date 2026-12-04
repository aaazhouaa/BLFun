@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package app.islet.client.playback
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.view.LayoutInflater
import android.view.TextureView
import android.widget.FrameLayout
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.islet.client.R
import app.islet.client.core.application.PlaybackVideoOutputMode
import app.islet.client.feature.video.presentation.VideoOutput
import app.islet.client.infra.playback.Media3PlaybackController
import app.islet.client.infra.playback.Media3VideoHandoffOutput

internal class Media3VideoOutput(
    context: Context,
    private val controller: Media3PlaybackController,
) : VideoOutput, Media3VideoHandoffOutput {
    override val view = FrameLayout(context)
    private var visible: PlayerView? = null
    private var visibleMode = PlaybackVideoOutputMode.Standard

    override var resizeMode: Int = 0
        set(value) {
            field = value
            visible?.resizeMode = aspectMode()
        }

    init {
        // 宿主本身也要不透明底：PlayerView 在首帧/比例重建期间是透明的，
        // 这层不铺黑就会把 Activity 窗口背景（浅色主题为浅灰）透出来，
        // 小窗进入时先白一帧。SurfaceView 不透明，杜比视界路径不受影响。
        view.setBackgroundColor(Color.BLACK)
        controller.attachVideoOutput(this)
    }

    override fun show(player: Player, mode: PlaybackVideoOutputMode) {
        if (visible?.player === player && visibleMode == mode) return
        remove(visible)
        visibleMode = mode
        visible = newView(player, mode).also { view.addView(it, size()) }
    }

    override fun captureThirdSize(): Bitmap? {
        val texture = visible?.videoSurfaceView as? TextureView ?: return null
        if (texture.width <= 0 || texture.height <= 0) return null
        val width = (texture.width / 3).coerceAtLeast(1)
        val height = (texture.height / 3).coerceAtLeast(1)
        return runCatching { texture.getBitmap(width, height) }.getOrNull()
    }

    override fun release() {
        controller.detachVideoOutput(this)
        remove(visible)
        visible = null
    }

    private fun newView(player: Player, mode: PlaybackVideoOutputMode): PlayerView {
        // 杜比视界通过 SurfaceView 直通，普通画质保留纹理变换和抓帧。
        val layout = if (mode == PlaybackVideoOutputMode.DolbyVision) {
            R.layout.teak_player_view_surface
        } else R.layout.teak_player_view
        return (LayoutInflater.from(view.context).inflate(layout, view, false) as PlayerView).apply {
            keepScreenOn = false
            setKeepContentOnPlayerReset(true)
            useController = false
            resizeMode = aspectMode()
            setShutterBackgroundColor(Color.BLACK)
            if (mode != PlaybackVideoOutputMode.DolbyVision) setBackgroundColor(Color.BLACK)
            this.player = player
        }
    }

    private fun remove(playerView: PlayerView?) {
        if (playerView == null) return
        playerView.player = null
        view.removeView(playerView)
    }

    private fun size() = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
    )

    private fun aspectMode() = when (resizeMode) {
        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
}
