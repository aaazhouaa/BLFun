package com.blfun.ui

import android.app.Activity
import com.blfun.core.application.PlaybackController
import com.blfun.core.application.PlaybackPhase
import com.blfun.core.domain.playbackIntentIsPlaying
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

@Composable
fun BindPlayerLifecycle(
    playback: PlaybackController,
    page: PlayerPageHost,
    backgroundPlay: () -> Boolean,
    continueAfterVideoExit: () -> Boolean,
) {
    val activity = LocalContext.current as? Activity
    DisposableEffect(playback) {
        val pauseHook: (Boolean) -> Unit = { allowResume ->
            // 相关推荐/个人主页跳转前会同步 pauseAll；记住原本正在播，
            // 回到旧页面时再恢复，而不是停在暂停态。
            // 播完时 playWhenReady 仍是 true，但那并不算“在播”，不能登记续播，否则回来会莫名重播。
            val tick = playback.refresh()
            val wasPlaying = playbackIntentIsPlaying(tick.ended, tick.playWhenReady) &&
                tick.phase != PlaybackPhase.Idle
            page.setPendingResume(if (allowResume && wasPlaying) ({
                if (!playback.refresh().ended) playback.play()
            }) else null)
            playback.pause()
        }
        page.registerPause(activity, pauseHook)
        onDispose {
            page.unregisterPause(pauseHook)
            page.setPendingResume(null)
        }
    }
    // 关闭「后台播放」后，App 退到后台立即暂停；回到前台只恢复自动暂停的那次。
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            handlePlayerLifecycleEvent(event, playback, page, activity, backgroundPlay, continueAfterVideoExit)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

private fun handlePlayerLifecycleEvent(
    event: androidx.lifecycle.Lifecycle.Event,
    playback: PlaybackController,
    page: PlayerPageHost,
    activity: Activity?,
    backgroundPlay: () -> Boolean,
    continueAfterVideoExit: () -> Boolean,
) {
    when (event) {
        androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
            val tick = playback.refresh()
            if (playbackIntentIsPlaying(tick.ended, tick.playWhenReady)) {
                page.setPendingResume {
                    val current = playback.refresh()
                    if (!current.ended) playback.play()
                }
            } else {
                page.setPendingResume(null)
            }
        }
        androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
            val tick = playback.refresh()
            val leavingPage = activity?.isFinishing == true
            val inPip = activity?.isInPictureInPictureMode == true
            val keepBackground = backgroundPlay() || (leavingPage && continueAfterVideoExit())
            if (!keepBackground && !inPip) {
                if (playbackIntentIsPlaying(tick.ended, tick.playWhenReady)) {
                    page.setPendingResume {
                        val current = playback.refresh()
                        if (!current.ended) playback.play()
                    }
                } else {
                    page.setPendingResume(null)
                }
                playback.pause()
            } else {
                if (playbackIntentIsPlaying(tick.ended, tick.playWhenReady)) {
                    page.setPendingResume {
                        val current = playback.refresh()
                        if (!current.ended && current.playWhenReady) playback.play()
                    }
                } else {
                    page.setPendingResume(null)
                }
            }
        }
        androidx.lifecycle.Lifecycle.Event.ON_RESUME -> page.resumeIfPending()
        else -> Unit
    }
}
