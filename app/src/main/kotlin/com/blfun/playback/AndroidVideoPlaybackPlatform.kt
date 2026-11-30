@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.blfun.playback

import android.content.Context
import com.blfun.core.application.MediaControlsRegistry
import com.blfun.core.application.PlaybackController
import com.blfun.feature.video.presentation.VideoPlaybackPlatform
import com.blfun.infra.bili.BiliBackend
import com.blfun.infra.playback.Media3PlaybackController
import com.blfun.infra.playback.MediaPlaybackSession
import com.blfun.ui.MediaActionReceiver

/** 只在 app 装配平台实现；传输命令仍落到原来的单个控制器。 */
internal class AndroidVideoPlaybackPlatform(
    private val controller: Media3PlaybackController,
    private val registry: MediaControlsRegistry,
) : VideoPlaybackPlatform, PlaybackController by controller {
    override val userAgent = BiliBackend.UA
    override val videoOutputTarget = controller.videoOutputTarget
    override fun createOutput(context: Context) = Media3VideoOutput(context, controller)
    override fun setVideoEnabled(enabled: Boolean) = controller.setVideoEnabled(enabled)
    override fun createMediaSession(
        context: Context, title: String, artist: String, artworkUrl: String?, shareUrl: String,
        onQueueSelected: (Int) -> Unit,
    ) = MediaPlaybackSession(context, registry, MediaActionReceiver::class.java, this,
        title, artist, artworkUrl, shareUrl, onQueueSelected)
}
