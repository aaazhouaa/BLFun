package app.islet.client.feature.home.application

import app.islet.client.core.model.video.VideoItemExtras

import app.islet.client.core.common.*
import app.islet.client.core.domain.*
import app.islet.client.core.model.feed.FeedPage
import app.islet.client.core.model.video.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class HomeFeedStateHolderTest {
    private fun item(id: String, owner: Long = 1, category: String = "游戏") =
        VideoItem(
            bvid = id,
            aid = 1,
            title = id,
            cover = "",
            ownerName = "",
            ownerFace = "",
            ownerMid = owner,
            play = 0,
            danmaku = 0,
            duration = 0,
            pubdate = 0,
            extras = VideoItemExtras(
                categoryName = category,
            ),
        )
    private class Feed : FeedRepository {
        val requests = mutableListOf<Int>()
        var load: suspend (Int) -> Outcome<List<VideoItem>> = { Outcome.Success(emptyList()) }
        override suspend fun recommend(page: Int): Outcome<List<VideoItem>> { requests += page; return load(page) }
        override suspend fun dynamics(offset: String): Outcome<FeedPage> = error("unused")
    }
    private val videoRepository = object : VideoRepository {
        override suspend fun videoDetail(bvid: String): Outcome<VideoDetail> = Outcome.Failure(AppError.Network("offline"))
        override suspend fun related(bvid: String): Outcome<List<VideoItem>> = Outcome.Success(emptyList())
    }

    @Test fun firstPageDeduplicatesAndReturningDoesNotRefetch() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded(); state.ensureLoaded()
        assertEquals(listOf(1), feed.requests)
        assertEquals(listOf("a", "b"), state.state.value.videos.map { it.bvid })
        assertFalse(state.state.value.loading)
    }
    @Test fun concurrentInitialRequestsShareOneLoad() = runBlocking {
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        val feed = Feed().apply { load = { pending.await() } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        val first = launch(start = CoroutineStart.UNDISPATCHED) { state.ensureLoaded() }
        val second = launch(start = CoroutineStart.UNDISPATCHED) { state.ensureLoaded() }
        pending.complete(Outcome.Success(listOf(item("a"))))
        joinAll(first, second)
        assertEquals(listOf(1), feed.requests)
    }
    @Test fun refreshPrependsNewVideosRetainsOldOrderAndRequestsScroll() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"), item("d"))) }
        state.refresh()
        assertEquals(listOf("c", "d", "a", "b"), state.state.value.videos.map { it.bvid })
        assertEquals(1L, state.state.value.scrollRevision)
        assertFalse(state.state.value.refreshing)
    }
    @Test fun paginationDeduplicatesAndRawEmptyPageEnds() = runBlocking {
        val feed = Feed().apply { load = { page -> Outcome.Success(when (page) {
            1 -> listOf(item("a"), item("b")); 2 -> listOf(item("b"), item("c")); else -> emptyList()
        }) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded(); state.loadMore(); state.loadMore(); state.loadMore()
        assertEquals(listOf(1, 2, 3), feed.requests)
        assertEquals(listOf("a", "b", "c"), state.state.value.videos.map { it.bvid })
        assertTrue(state.state.value.endReached)
    }
    @Test fun failedPaginationCanRetryTheSamePage() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Failure(AppError.Network("offline")) }
        state.loadMore()
        assertFalse(state.state.value.endReached)
        assertEquals(AppError.Network("offline"), state.state.value.loadMoreError)
        feed.load = { Outcome.Success(listOf(item("b"))) }
        state.loadMore()
        assertEquals(listOf(1, 2, 2), feed.requests)
        assertEquals(listOf("a", "b"), state.state.value.videos.map { it.bvid })
    }
    @Test fun excludedOnlyPageDoesNotHideLaterPages() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        state.dismissRecommendation(item("a"), creator = true)
        // 撤销窗口结束后才把本地过滤规则落盘；后续分页仍按旧行为拦截。
        state.commitDismissed()
        feed.load = { page -> Outcome.Success(listOf(item(if (page == 2) "blocked" else "visible", if (page == 2) 1 else 2))) }
        state.loadMore()
        assertFalse(state.state.value.endReached)
        assertTrue(state.state.value.filteredPage)
        state.loadMore()
        assertEquals(listOf("visible"), state.state.value.videos.map { it.bvid })
    }
    @Test fun failedCategoryResolutionKeepsUnrelatedUnknownVideoVisible() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        state.dismissRecommendation(item("a"), category = "游戏")
        state.commitDismissed()
        feed.load = { Outcome.Success(listOf(item("unknown", 2, ""))) }
        state.loadMore()
        assertEquals("unknown", state.state.value.videos.single().bvid)
    }

    @Test fun categoryResolutionRequestsOnlyMissingCategoriesAndPreservesOrder() = runBlocking {
        val requested = mutableListOf<String>()
        val repository = object : VideoRepository by videoRepository {
            override suspend fun videoDetail(bvid: String): Outcome<VideoDetail> {
                requested += bvid
                val category = if (bvid == "hidden") "游戏" else "音乐"
                return Outcome.Success(VideoDetail(
                    bvid = bvid, aid = 1, title = "", cover = "", desc = "",
                    owner = VideoDetailOwner("", "", 1, ""),
                    counts = VideoDetailCounts(0, 0, 0, 0, 0, 0, 0),
                    info = VideoDetailInfo(0, 0, 0, category, emptyList()),
                ))
            }
        }
        val seed = item("seed", category = "")
        val feed = Feed().apply { load = { Outcome.Success(listOf(seed)) } }
        val state = HomeFeedStateHolder(feed, repository)
        state.ensureLoaded()
        assertTrue(requested.isEmpty())
        state.dismissRecommendation(seed, category = "游戏")
        state.commitDismissed()
        feed.load = {
            Outcome.Success(listOf(item("known", category = "音乐"), item("hidden", category = ""),
                item("resolved", category = ""), item("last", category = "生活")))
        }
        state.loadMore()
        assertEquals(setOf("hidden", "resolved"), requested.toSet())
        assertEquals(2, requested.size)
        assertEquals(listOf("known", "resolved", "last"), state.state.value.videos.map { it.bvid })
        assertEquals("音乐", state.state.value.videos[1].categoryName)
    }
    @Test fun refreshDiscardsLatePaginationWithoutLosingCurrentItems() = runBlocking {
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        val feed = Feed().apply { load = { page -> if (page == 1) Outcome.Success(listOf(item("old"))) else pending.await() } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        val loading = launch(start = CoroutineStart.UNDISPATCHED) { state.loadMore() }
        feed.load = { Outcome.Success(listOf(item("new"))) }
        state.refresh()
        pending.complete(Outcome.Success(listOf(item("stale"))))
        loading.join()
        assertEquals(listOf("new", "old"), state.state.value.videos.map { it.bvid })
        assertFalse(state.state.value.loadingMore)
    }
    @Test fun cancellationClearsLoadingAndAllowsNextAttempt() = runBlocking {
        val feed = Feed().apply { load = { awaitCancellation() } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        val loading = launch(start = CoroutineStart.UNDISPATCHED) { state.ensureLoaded() }
        loading.cancelAndJoin()
        assertFalse(state.state.value.loading)
        assertNull(state.state.value.error)
        feed.load = { Outcome.Success(listOf(item("retry"))) }
        state.ensureLoaded()
        assertEquals("retry", state.state.value.videos.single().bvid)
    }
    @Test fun emptySuccessfulPageHasAnExplicitEmptyState() = runBlocking {
        val feed = Feed()
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        assertTrue(state.state.value.empty)
        assertFalse(state.state.value.loading)
        assertNull(state.state.value.error)
    }

    @Test fun closeInvalidatesPendingFirstLoadAndBlocksFutureCommands() = runBlocking {
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        val feed = Feed().apply { load = { pending.await() } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        val request = launch(start = CoroutineStart.UNDISPATCHED) { state.ensureLoaded() }
        state.close(); state.close(); pending.complete(Outcome.Success(listOf(item("old")))); request.join()
        state.ensureLoaded(); state.refresh(); state.loadMore(); state.requestRefresh()
        assertEquals(listOf(1), feed.requests); assertTrue(state.state.value.videos.isEmpty())
        assertFalse(state.state.value.loading); assertEquals(0, state.state.value.refreshRequest)
    }
    @Test fun closeInvalidatesPendingRefreshWithoutScrollingOrPublishingError() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("kept"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository); state.ensureLoaded()
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        feed.load = { pending.await() }
        val request = launch(start = CoroutineStart.UNDISPATCHED) { state.refresh() }
        state.close(); pending.complete(Outcome.Failure(AppError.Network("late"))); request.join()
        assertEquals(listOf("kept"), state.state.value.videos.map { it.bvid })
        assertNull(state.state.value.error); assertFalse(state.state.value.refreshing)
        assertEquals(0L, state.state.value.scrollRevision)
    }
    @Test fun closeInvalidatesPaginationAndLateDismissal() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("kept"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository); state.ensureLoaded()
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        feed.load = { pending.await() }
        val request = launch(start = CoroutineStart.UNDISPATCHED) { state.loadMore() }
        state.close(); pending.complete(Outcome.Success(listOf(item("late")))); request.join()
        state.dismissRecommendation(item("kept"))
        assertEquals(listOf("kept"), state.state.value.videos.map { it.bvid })
        assertFalse(state.state.value.loadingMore)
    }
    @Test fun cachedFirstScreenIsVisibleWhileNetworkWaitsAndSurvivesTimeout() = runBlocking {
        val saved = item("cached")
        val cache = object : HomeFeedCache {
            override suspend fun read() = Outcome.Success(listOf(saved))
            override suspend fun write(items: List<VideoItem>) = Outcome.Success(Unit)
        }
        val gate = CompletableDeferred<Unit>()
        val feed = Feed().apply { load = { gate.complete(Unit); awaitCancellation() } }
        val holder = HomeFeedStateHolder(feed, videoRepository, cache = cache, requestTimeoutMs = 50)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { holder.ensureLoaded() }
        gate.await()
        assertEquals(listOf(saved), holder.state.value.videos)
        assertFalse(holder.state.value.loading)
        job.join()
        assertNotNull(holder.state.value.error)
        assertEquals(listOf(saved), holder.state.value.videos)
    }

    // ---- 「上次浏览到这里」分割线锚点 ----

    @Test fun firstLoadDoesNotCreateRefreshMarker() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        // 首屏没有「旧内容」，不该画分割线。
        assertNull(state.state.value.refreshMarker)
    }

    @Test fun refreshMarksLastItemOfFreshBlock() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"), item("d"))) }
        state.refresh()
        assertEquals("d", state.state.value.refreshMarker)
        assertEquals(listOf("c", "d", "a", "b"), state.state.value.videos.map { it.bvid })
    }

    @Test fun secondRefreshReplacesMarkerWithTheNewerBlock() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"), item("d"))) }
        state.refresh()
        assertEquals("d", state.state.value.refreshMarker)
        feed.load = { Outcome.Success(listOf(item("e"), item("f"))) }
        state.refresh()
        assertEquals("f", state.state.value.refreshMarker)
        // 只保留最新一次刷新的分割线：旧锚点不能再被界面命中。
        assertNotEquals("d", state.state.value.refreshMarker)
        assertEquals(listOf("e", "f", "c", "d", "a", "b"), state.state.value.videos.map { it.bvid })
    }

    @Test fun refreshWithoutNewItemsClearsMarker() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"))) }
        state.refresh()
        assertEquals("c", state.state.value.refreshMarker)
        // 返回内容全是已存在的条目：没有新块，分割线失去意义。
        feed.load = { Outcome.Success(listOf(item("c"), item("a"))) }
        state.refresh()
        assertNull(state.state.value.refreshMarker)
        assertEquals(listOf("c", "a", "b"), state.state.value.videos.map { it.bvid })
    }

    @Test fun emptyRefreshResultClearsMarker() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"))) }
        state.refresh()
        assertEquals("c", state.state.value.refreshMarker)
        feed.load = { Outcome.Success(emptyList()) }
        state.refresh()
        assertNull(state.state.value.refreshMarker)
        assertEquals(listOf("c", "a", "b"), state.state.value.videos.map { it.bvid })
    }

    @Test fun failedRefreshKeepsThePreviousMarker() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"))) }
        state.refresh()
        feed.load = { Outcome.Failure(AppError.Network("offline")) }
        state.refresh()
        // 刷新失败没有新内容，旧分割线保留（用户仍看到上次分界）。
        assertEquals("c", state.state.value.refreshMarker)
        assertNotNull(state.state.value.error)
    }

    @Test fun loadMoreDoesNotTouchRefreshMarker() = runBlocking {
        val feed = Feed().apply { load = { page -> Outcome.Success(if (page == 1) listOf(item("a"), item("b"))
            else listOf(item("x"), item("y"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { page -> Outcome.Success(if (page == 1) listOf(item("b"), item("c"))
            else listOf(item("x"), item("y"))) }
        state.refresh()
        assertEquals("c", state.state.value.refreshMarker)
        state.loadMore()
        // 翻页只在尾部追加，不产生新的分割线。
        assertEquals("c", state.state.value.refreshMarker)
        assertEquals(listOf("c", "a", "b", "x", "y"), state.state.value.videos.map { it.bvid })
    }

    @Test fun dismissingTheMarkerCardKeepsMarkerButHidesTheDivider() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"))) }
        state.refresh()
        assertEquals("c", state.state.value.refreshMarker)
        state.dismissRecommendation(item("c"))
        // 撤销窗口结束后才真正把卡片从列表里排除（和现有过滤逻辑一致）。
        state.commitDismissed()
        // 状态层不清 marker：卡片没了，界面按 bvid 找不到锚点，分割线自然不画。
        assertEquals("c", state.state.value.refreshMarker)
        assertTrue(state.state.value.videos.none { it.bvid == "c" })
    }

    @Test fun modeChangeClearsRefreshMarker() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"))) }
        state.refresh()
        assertEquals("c", state.state.value.refreshMarker)
        // 排序依据变了，旧的「这次新增到哪里」不再有意义。
        state.modeChanged()
        assertNull(state.state.value.refreshMarker)
    }

    @Test fun refreshAfterModeChangeReplacesWholeListWithoutMarker() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("a"), item("b"))) } }
        val state = HomeFeedStateHolder(feed, videoRepository)
        state.ensureLoaded()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"))) }
        state.refresh()
        assertEquals("c", state.state.value.refreshMarker)
        state.modeChanged()
        feed.load = { Outcome.Success(listOf(item("b"), item("c"), item("d"))) }
        state.refresh()
        // 整表替换后没有旧内容，整表都是「新」的，不画线。
        assertNull(state.state.value.refreshMarker)
        assertEquals(listOf("b", "c", "d"), state.state.value.videos.map { it.bvid })
    }

}
