package app.islet.client.feature.video.application

import app.islet.client.core.model.video.VideoDetailOwner

import app.islet.client.core.model.video.VideoDetailInfo

import app.islet.client.core.model.video.VideoDetailCounts

import app.islet.client.core.common.*
import app.islet.client.core.domain.*
import app.islet.client.core.model.video.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class VideoDetailStateHolderTest {
    private val video = VideoItem("one", 42, "one", "", "UP", "", 7, 0, 0, 0, 0)
    private val playback = object : VideoPlaybackRepository {
        override suspend fun playInfo(request: VideoStreamRequest): Outcome<PlayInfo> = Outcome.Failure(AppError.Network("offline"))
        override suspend fun danmaku(cid: Long, durationSec: Int): Outcome<List<DanmakuItem>> = Outcome.Success(emptyList())
        override suspend fun resumePosition(detail: VideoDetail): Outcome<Long> = Outcome.Success(0L)
    }
    private fun holder(repository: VideoRepository, related: List<VideoItem> = emptyList()) =
        VideoDetailStateHolder(repository, related, playback)
    private class Fake : VideoRepository {
        var relatedResult: Outcome<List<VideoItem>> = Outcome.Success(emptyList())
        var detailResult: Outcome<VideoDetail> = Outcome.Failure(AppError.Network("offline"))
        var pgcResult: Outcome<VideoDetail> = Outcome.Failure(AppError.Network("offline"))
        var favState: Outcome<Boolean> = Outcome.Failure(AppError.Network("offline"))
        var favResult: Outcome<Unit> = Outcome.Failure(AppError.Network("offline"))
        var cancel = false
        val requests = mutableListOf<String>()
        val pgcRequests = mutableListOf<Pair<Long, Long>>()
        val favStateRequests = mutableListOf<Pair<String, Long>>()
        val favRequests = mutableListOf<Pair<Long, Boolean>>()
        override suspend fun videoDetail(bvid: String): Outcome<VideoDetail> {
            requests += bvid
            if (cancel) throw CancellationException()
            return detailResult
        }
        override suspend fun related(bvid: String): Outcome<List<VideoItem>> {
            requests += bvid
            if (cancel) throw CancellationException()
            return relatedResult
        }
        override suspend fun pgcEpisode(epId: Long, seasonId: Long): Outcome<VideoDetail> {
            pgcRequests += epId to seasonId
            if (cancel) throw CancellationException()
            return pgcResult
        }
        override suspend fun seasonFavState(bvid: String, aid: Long): Outcome<Boolean> {
            favStateRequests += bvid to aid
            return favState
        }
        override suspend fun seasonFav(seasonId: Long, fav: Boolean): Outcome<Unit> {
            favRequests += seasonId to fav
            return favResult
        }
    }

    private fun ugcDetail(seasonId: Long = 88L) = VideoDetail(
        bvid = "one", aid = 42, title = "标题", cover = "", desc = "",
        owner = VideoDetailOwner("UP", "", 7, ""),
        counts = VideoDetailCounts(0, 0, 0, 0, 0, 0, 0),
        info = VideoDetailInfo(0, 10, 12, "", pages = emptyList(),
            episodes = listOf(
                VideoEpisode("one", 42, 12, "第一集", "", 10, 0, 0, 0),
                VideoEpisode("two", 43, 13, "第二集", "", 10, 0, 0, 0),
            ), seasonTitle = "合集", seasonId = seasonId),
    )

    @Test fun cachedRecommendationsAreAvailableBeforeNetwork() {
        val items = mutableListOf(video)
        val holder = holder(Fake(), items)
        items.clear()
        assertEquals(listOf(video), holder.state.value.related)
    }

    @Test fun failedRefreshDoesNotEraseCachedRecommendations() = runBlocking {
        val repository = Fake().apply { relatedResult = Outcome.Failure(AppError.Network("offline")) }
        val holder = holder(repository, listOf(video))
        assertTrue(holder.fetchRelated("one").isEmpty())
        assertEquals(listOf(video), holder.state.value.related)
    }

    @Test fun offlineRestoreCanClearRecommendationsWithoutNetwork() {
        val repository = Fake()
        val holder = holder(repository, listOf(video))
        holder.restoreRelated(emptyList())
        assertTrue(holder.state.value.related.isEmpty())
        assertTrue(repository.requests.isEmpty())
    }

    @Test fun detailErrorAndRequestedEpisodeArePreserved() = runBlocking {
        val repository = Fake()
        assertEquals(repository.detailResult, holder(repository).fetchDetail("episode"))
        assertEquals(listOf("episode"), repository.requests)
    }

    @Test fun restoringDetailKeepsRecommendationsAndSupportsEpisodeReplacement() {
        val holder = holder(Fake(), listOf(video))
        val detail = VideoDetail(
            bvid = "one",
            aid = 42,
            title = "标题",
            cover = "",
            desc = "简介",
            owner = VideoDetailOwner(
                ownerName = "UP",
                ownerFace = "",
                ownerMid = 7,
                ownerSign = "",
            ),
            counts = VideoDetailCounts(
                play = 0,
                danmaku = 0,
                like = 0,
                coin = 0,
                favorite = 0,
                share = 0,
                reply = 0,
            ),
            info = VideoDetailInfo(
                pubdate = 0,
                duration = 10,
                cid = 12,
                tname = "分区",
                pages = emptyList(),
            ),
        )
        holder.restoreDetail(detail)
        assertEquals(detail, holder.state.value.detail)
        holder.restoreDetail(detail.copy(
            bvid = "episode",
            info = detail.info.copy(
                cid = 13,
            ),
        ))
        assertEquals("episode", holder.state.value.detail?.bvid)
        assertEquals(listOf(video), holder.state.value.related)
    }

    @Test fun cancellationPropagatesForBothReads() = runBlocking {
        val holder = holder(Fake().apply { cancel = true })
        try { holder.fetchDetail("one"); fail("取消必须传播") } catch (_: CancellationException) { }
        try { holder.fetchRelated("one"); fail("取消必须传播") } catch (_: CancellationException) { }
    }

    /** 番剧卡片只带 season_id 进页面：必须走 PGC 读取，而不是拿空 bvid 查普通稿件。 */
    @Test fun seasonOnlyEntryLoadsPgcDetailAndPublishesEpisodeCid() = runBlocking {
        val detail = VideoDetail(
            bvid = "BV1KN4y1w784",
            aid = 901628511L,
            title = "不止考古",
            cover = "",
            desc = "",
            owner = VideoDetailOwner("UP", "", 7, ""),
            counts = VideoDetailCounts(0, 0, 0, 0, 0, 0, 0),
            info = VideoDetailInfo(1_666_260_000L, 2747, 1_146_763_843L, "纪录片",
                pages = emptyList(), epId = 689147L, seasonId = 43161L),
        )
        val repository = Fake().apply { pgcResult = Outcome.Success(detail) }
        val selected = mutableListOf<Long>()
        val holder = holder(repository)
        val ok = holder.load("", 80, "auto", "base", resume = { false },
            onPartSelected = { selected += it }, onReady = {}, seasonId = 43161L)
        assertTrue(ok)
        assertEquals(listOf(0L to 43161L), repository.pgcRequests)
        assertEquals(listOf(1_146_763_843L), selected)
        assertEquals(detail, holder.state.value.detail)
        // 详情本身有 bvid，仍会补一次相关推荐；不应再按空 bvid 查详情。
        assertEquals(listOf(detail.bvid), repository.requests)
    }

    /** 合集订阅只读一次：换集（season_id 不变）时重复触发也不重复请求。 */
    @Test fun seasonFavStateIsRequestedOncePerCollection() = runBlocking {
        val repository = Fake().apply { favState = Outcome.Success(true) }
        val holder = holder(repository)
        holder.restoreDetail(ugcDetail())
        holder.loadSeasonFav(loggedIn = true)
        assertEquals(true, holder.state.value.seasonFav)
        assertEquals(listOf("one" to 42L), repository.favStateRequests)
        holder.loadSeasonFav(loggedIn = true)
        assertEquals(1, repository.favStateRequests.size)
    }

    /** 未登录或不是 UGC 合集都不发请求，界面上也就不会出现订阅按钮。 */
    @Test fun seasonFavStateIsSkippedWithoutLoginOrSeason() = runBlocking {
        val repository = Fake().apply { favState = Outcome.Success(true) }
        val holder = holder(repository)
        holder.restoreDetail(ugcDetail())
        holder.loadSeasonFav(loggedIn = false)
        holder.restoreDetail(ugcDetail(seasonId = 0L))
        holder.loadSeasonFav(loggedIn = true)
        assertTrue(repository.favStateRequests.isEmpty())
        assertNull(holder.state.value.seasonFav)
    }

    /** 订阅成功：本地状态立即翻转，提示按操作前状态给文案。 */
    @Test fun toggleSeasonFavFlipsStateAndReports() = runBlocking {
        val repository = Fake().apply { favState = Outcome.Success(false); favResult = Outcome.Success(Unit) }
        val holder = holder(repository)
        holder.restoreDetail(ugcDetail())
        holder.loadSeasonFav(loggedIn = true)
        assertEquals("订阅成功", holder.toggleSeasonFav())
        assertEquals(true, holder.state.value.seasonFav)
        assertEquals(listOf(88L to true), repository.favRequests)
        assertEquals("取消订阅成功", holder.toggleSeasonFav())
        assertEquals(false, holder.state.value.seasonFav)
        assertTrue(repository.favRequests.last() == (88L to false))
    }

    /** 订阅失败要回滚，不能把失败当成已订阅留在界面上。 */
    @Test fun failedSeasonFavRollsBack() = runBlocking {
        val repository = Fake().apply { favState = Outcome.Success(false) }
        val holder = holder(repository)
        holder.restoreDetail(ugcDetail())
        holder.loadSeasonFav(loggedIn = true)
        assertNotNull(holder.toggleSeasonFav())
        assertEquals(false, holder.state.value.seasonFav)
        assertFalse(holder.state.value.seasonFavBusy)
    }
}
