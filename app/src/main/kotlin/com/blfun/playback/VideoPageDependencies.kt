package com.blfun.ui

import android.content.Context
import com.blfun.core.application.DownloadQueueStateHolder
import com.blfun.core.application.PlaybackQueueStateHolder
import com.blfun.core.domain.PlaybackProgressRepository
import com.blfun.core.domain.SentHistoryRepository
import com.blfun.feature.video.application.VideoStateFactory
import com.blfun.feature.video.presentation.VideoPlaybackPlatform

/** 原生接缝由app组装，页面只使用当前显式依赖；延迟读取保持原初始化时机。 */
internal class VideoPageDependencies(
    val controllers: VideoStateFactory,
    val progress: PlaybackProgressRepository,
    private val downloadsProvider: () -> DownloadQueueStateHolder,
    private val sentHistoryProvider: () -> SentHistoryRepository,
    val background: BackgroundPlaybackStateHolder,
    val queue: PlaybackQueueStateHolder,
    val localCollection: com.blfun.core.application.LocalVideoCollectionStateHolder,
    val createPlayback: (Context, Int) -> VideoPlaybackPlatform,
    val log: (String, String) -> Unit,
    val comments: CommentDependencies,
    /** 分段弹幕窗口：播放推进时按需补齐当前段前后。 */
    val danmakuFeed: com.blfun.core.application.DanmakuSegmentFeed,
) {
    val downloads get() = downloadsProvider()
    val sentHistory get() = sentHistoryProvider()
}
