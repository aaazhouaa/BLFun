package app.islet.client.infra.bili

import app.islet.client.core.domain.VideoEntryRepository
import app.islet.client.core.model.video.VideoDetail

class BiliVideoEntryRepository(
    private val loadBvid: suspend (String) -> VideoDetail,
    private val loadAid: suspend (Long) -> VideoDetail,
) : VideoEntryRepository {
    override suspend fun byBvid(bvid: String) = biliOutcome { loadBvid(bvid) }
    override suspend fun byAid(aid: Long) = biliOutcome { loadAid(aid) }
}
