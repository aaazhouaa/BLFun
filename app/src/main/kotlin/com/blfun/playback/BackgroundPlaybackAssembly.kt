package com.blfun.playback

import com.blfun.BuildConfig
import com.blfun.core.domain.PlaybackSettings
import com.blfun.data.BiliApi
import com.blfun.data.FreezeWatchdog
import com.blfun.data.LogCollector
import com.blfun.infra.playback.BackgroundPlaybackPlatformPorts
import com.blfun.ui.BackgroundPlaybackService

internal fun backgroundPlaybackPorts(settings: () -> PlaybackSettings) = BackgroundPlaybackPlatformPorts(
    BackgroundPlaybackService::class.java, BackgroundPlaybackService.ACTION_START, settings, BiliApi.UA,
    BuildConfig.DEBUG, LogCollector::record, FreezeWatchdog::log,
)
