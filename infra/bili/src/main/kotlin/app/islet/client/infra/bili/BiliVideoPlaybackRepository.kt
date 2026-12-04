package app.islet.client.infra.bili

import app.islet.client.core.domain.VideoPlaybackRepository
import app.islet.client.core.domain.VideoStreamRequest
import app.islet.client.core.model.video.*

class BiliVideoPlaybackRepository(
    private val loadPlayInfo: suspend (VideoStreamRequest) -> PlayInfo,
    private val loadDanmaku: suspend (Long, Int) -> List<DanmakuItem>,
    private val loadResumePosition: suspend (VideoDetail) -> Long,
) : VideoPlaybackRepository {
    override suspend fun playInfo(request: VideoStreamRequest) = biliOutcome { loadPlayInfo(request) }
    override suspend fun danmaku(cid: Long, durationSec: Int) = biliOutcome { loadDanmaku(cid, durationSec) }
    override suspend fun resumePosition(detail: VideoDetail) = biliOutcome { loadResumePosition(detail) }
}
