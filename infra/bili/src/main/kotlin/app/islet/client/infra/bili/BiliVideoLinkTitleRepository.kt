package app.islet.client.infra.bili

import app.islet.client.core.domain.videoTitleTarget
import app.islet.client.core.domain.VideoLinkTitleRepository
import app.islet.client.core.domain.VideoTitleTarget
import app.islet.client.core.model.video.ResolvedVideoLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BiliVideoLinkTitleRepository(
    private val loadTitle: suspend (String) -> String,
    private val resolveAid: suspend (Long) -> String,
    private val resolveShort: (String) -> String? = { resolveVideoLink(it) },
) : VideoLinkTitleRepository {
    override suspend fun resolve(token: String) = withContext(Dispatchers.IO) { biliOutcome {
        val bvid = when (val target = videoTitleTarget(token)) {
            is VideoTitleTarget.Bvid -> target.value
            is VideoTitleTarget.Aid -> resolveAid(target.value)
            is VideoTitleTarget.Short -> resolveShort(target.value)
            VideoTitleTarget.Unsupported -> null
        }
        if (bvid.isNullOrBlank()) null else {
            val title = loadTitle(bvid)
            if (title.isBlank()) null else ResolvedVideoLink(bvid, title)
        }
    } }
}
