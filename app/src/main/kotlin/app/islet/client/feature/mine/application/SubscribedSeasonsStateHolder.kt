package app.islet.client.feature.mine.application
import app.islet.client.core.common.AppError
import app.islet.client.core.common.Outcome
import app.islet.client.core.common.messageOr
import app.islet.client.core.domain.VideoRepository
import app.islet.client.core.model.video.SubscribedSeason
import app.islet.client.core.model.video.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 订阅合集列表与合集内视频各有一份分页游标，互不影响。 */
internal data class SubscribedSeasonsState(
    val seasons: List<SubscribedSeason> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: AppError? = null,
    val ready: Boolean = false,
)

internal data class SubscribedSeasonVideosState(
    val videos: List<VideoItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val loading: Boolean = true,
    val error: AppError? = null,
    val ready: Boolean = false,
)

/**
 * 「我的订阅」页面的状态容器。
 *
 * 订阅列表按 mid 拉取，账号切换后旧结果不能继续显示，因此每次加载都带上 [currentOwner] 判定；
 * 取消订阅先本地移除再请求，失败时把条目放回原位并回传提示文案。
 */
internal class SubscribedSeasonsStateHolder(
    private val repository: VideoRepository,
    private val currentOwner: () -> Boolean,
) {
    private val mutable = MutableStateFlow(SubscribedSeasonsState())
    val state = mutable.asStateFlow()
    private val videoMutable = MutableStateFlow(SubscribedSeasonVideosState())
    val videos = videoMutable.asStateFlow()
    private var closed = false
    private var seasonId = 0L

    fun close() {
        closed = true
        mutable.value = SubscribedSeasonsState(loading = false)
        videoMutable.value = SubscribedSeasonVideosState(loading = false)
    }

    private fun active() = !closed && currentOwner()

    /** 首屏与下拉刷新共用：重读第一页，重置分页游标。 */
    suspend fun load(mid: Long) {
        if (!active()) return
        mutable.update { it.copy(loading = true, error = null) }
        try {
            val result = repository.subscribedSeasons(mid, 1)
            currentCoroutineContext().ensureActive()
            if (!active()) return
            when (result) {
                is Outcome.Success -> mutable.update {
                    it.copy(
                        seasons = result.value.first,
                        page = 1,
                        hasMore = result.value.second,
                        loading = false,
                        error = null,
                        ready = true,
                    )
                }
                is Outcome.Failure -> mutable.update { it.copy(loading = false, error = result.error) }
            }
        } finally {
            if (active()) mutable.update { it.copy(loading = false) }
        }
    }

    suspend fun loadMore(mid: Long) {
        val current = mutable.value
        if (!active() || current.loading || current.loadingMore || !current.hasMore) return
        mutable.update { it.copy(loadingMore = true) }
        try {
            val next = current.page + 1
            val result = repository.subscribedSeasons(mid, next)
            currentCoroutineContext().ensureActive()
            if (!active()) return
            when (result) {
                is Outcome.Success -> mutable.update {
                    it.copy(
                        seasons = (it.seasons + result.value.first).distinctBy { season -> season.seasonId },
                        page = next,
                        hasMore = result.value.second,
                        loadingMore = false,
                    )
                }
                is Outcome.Failure -> mutable.update { it.copy(loadingMore = false) }
            }
        } finally {
            if (active()) mutable.update { it.copy(loadingMore = false) }
        }
    }

    /** 取消订阅：先移除本地条目，失败回滚并返回提示；成功返回空串。 */
    suspend fun unsubscribe(season: SubscribedSeason): String {
        val before = mutable.value.seasons
        mutable.update { it.copy(seasons = it.seasons.filterNot { item -> item.seasonId == season.seasonId }) }
        val result = try {
            repository.seasonFav(season.seasonId, false)
        } catch (cancelled: CancellationException) {
            mutable.update { it.copy(seasons = before) }
            throw cancelled
        }
        return when (result) {
            // 成功就保持乐观移除的结果；以前这里无条件回写 before，
            // 服务端已经退了订阅、界面却把条目放回来，必须重进页面才看得到变化。
            is Outcome.Success -> ""
            is Outcome.Failure -> {
                mutable.update { it.copy(seasons = before) }
                result.error.messageOr("取消订阅失败")
            }
        }
    }

    /** 进入某个合集：重置视频分页游标后拉第一页。 */
    suspend fun openSeason(id: Long) {
        if (!active()) return
        seasonId = id
        videoMutable.value = SubscribedSeasonVideosState()
        loadSeasonPage(id, 1)
    }

    suspend fun loadMoreSeasonVideos() {
        val current = videoMutable.value
        if (!active() || current.loading || !current.hasMore) return
        loadSeasonPage(seasonId, current.page + 1)
    }

    private suspend fun loadSeasonPage(id: Long, page: Int) {
        videoMutable.update { it.copy(loading = true, error = null) }
        try {
            val result = repository.subscribedSeasonVideos(id, page)
            currentCoroutineContext().ensureActive()
            // 期间切到了别的合集：丢掉这次结果，避免把 A 集的列表写进 B 集。
            if (!active() || id != seasonId) return
            when (result) {
                is Outcome.Success -> videoMutable.update {
                    it.copy(
                        videos = if (page == 1) result.value else (it.videos + result.value).distinctBy { video -> video.bvid },
                        page = page,
                        // 接口不返回 has_more：按「本页满 20 条」认为还有下一页，与 PiliPlus 的处理一致。
                        hasMore = result.value.size >= 20,
                        loading = false,
                        error = null,
                        ready = true,
                    )
                }
                is Outcome.Failure -> videoMutable.update { it.copy(loading = false, error = result.error) }
            }
        } finally {
            if (active() && id == seasonId) videoMutable.update { it.copy(loading = false) }
        }
    }
}
