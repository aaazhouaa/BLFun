package com.blfun.ui

import com.blfun.core.domain.SentHistoryRepository
import com.blfun.core.model.video.VideoDetail
import com.blfun.core.model.video.VideoItem

interface VideoDetailDanmakuHost {
    var aid: Long
    var cid: Long
    val danmakuProgressMs: Long
    var danmakuModeration: com.blfun.feature.video.application.DanmakuModerationStateHolder?
    var danmakuReporter: (suspend (Long, com.blfun.core.domain.DanmakuReportReason, String) -> com.blfun.core.common.Outcome<Unit>)?
    var danmakuVoteLoader: (suspend (List<Long>) -> Unit)?
    var danmakuVotes: kotlinx.coroutines.flow.StateFlow<Map<Pair<Long, Long>, com.blfun.core.domain.DanmakuVote>>?
    var danmakuLiker: (suspend (Long) -> com.blfun.core.common.Outcome<Boolean>)?
    var danmakuOwnerMid: Long
    var styledDanmakuSender: StyledDanmakuSender?
    var danmakuSender: (suspend (String, Int, Int, Int) -> Boolean)?
}

class VideoDetailEffectPorts(
    val danmaku: VideoDetailDanmakuHost,
    val sentHistory: () -> SentHistoryRepository,
    val publishFullscreen: (Boolean) -> Unit,
    val updateBackground: (VideoItem, VideoDetail?, Long, Int) -> Unit,
)
