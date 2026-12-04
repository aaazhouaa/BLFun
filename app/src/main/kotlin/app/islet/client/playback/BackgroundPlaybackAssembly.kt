package app.islet.client.playback
import app.islet.client.BuildConfig
import app.islet.client.core.domain.PlaybackSettings
import app.islet.client.data.BiliApi
import app.islet.client.data.FreezeWatchdog
import app.islet.client.data.LogCollector
import app.islet.client.infra.playback.BackgroundPlaybackPlatformPorts
import app.islet.client.ui.BackgroundPlaybackService

internal fun backgroundPlaybackPorts(settings: () -> PlaybackSettings) = BackgroundPlaybackPlatformPorts(
    BackgroundPlaybackService::class.java, BackgroundPlaybackService.ACTION_START, settings, BiliApi.UA,
    BuildConfig.DEBUG, LogCollector::record, FreezeWatchdog::log,
)
