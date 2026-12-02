package com.blfun.ui

import com.blfun.core.application.DownloadQueueStateHolder
import com.blfun.core.domain.PlaybackProgressRepository
import com.blfun.core.domain.PlaybackSettings
import com.blfun.feature.video.application.VideoReadCacheScope
import com.blfun.feature.video.application.VideoStateFactory

/** 保留下载延迟取值和设置的事件时读取，由app提供原实例。 */
class VideoDetailLoadPorts(
    val downloads: () -> DownloadQueueStateHolder,
    val settings: PlaybackSettings,
    val log: (String, String) -> Unit,
)

class VideoDetailStatePorts(
    val controllers: VideoStateFactory,
    val readCache: VideoReadCacheScope,
    val progress: PlaybackProgressRepository,
    val settings: PlaybackSettings,
    /** 小窗进出会重建页面子树，全屏态得从页面级状态取，不能每重建一次就回到半屏。 */
    val initialFullscreen: () -> Boolean = { false },
)
