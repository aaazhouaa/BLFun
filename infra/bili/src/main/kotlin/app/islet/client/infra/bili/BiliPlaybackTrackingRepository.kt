package app.islet.client.infra.bili

import app.islet.client.core.domain.PlaybackHistoryRepository
import app.islet.client.core.domain.SponsorRepository

class BiliPlaybackTrackingRepository(private val backend: BiliBackend) : PlaybackHistoryRepository, SponsorRepository {
    override suspend fun reportHistory(aid: Long, cid: Long, progressSec: Long) = biliOutcome {
        backend.reportHistory(aid, cid, progressSec); Unit
    }
    override suspend fun segments(bvid: String) = biliOutcome { backend.sponsorSegments(bvid) }
}
