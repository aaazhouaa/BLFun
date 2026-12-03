package com.blfun.di

import com.blfun.navigateToVideoByBvid
import android.content.Context
import com.blfun.feature.feed.application.FeedStateHolder
import com.blfun.feature.feed.presentation.FeedState
import com.blfun.infra.bili.BiliFeedPageRepository
import com.blfun.infra.bili.BiliRecommendationActionsRepository
import com.blfun.feature.home.presentation.HomeFeedState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.map
import com.blfun.core.domain.*
import com.blfun.core.application.SessionResourceSlot
import com.blfun.core.application.identity
import com.blfun.infra.bili.BiliAccountRepository
import com.blfun.infra.bili.BiliCommentRepository
import com.blfun.infra.bili.BiliFeedRepository
import com.blfun.infra.bili.BiliVideoRepository
import com.blfun.BuildConfig
import com.blfun.AppThemePalette
import com.blfun.data.*
import com.aritxonly.teak.common.settings.TeakDebugLog

/** 使用 applicationContext，避免进程级依赖持有 Activity。 */
internal class AppContainer(
    val api: BiliApi,
    val settings: SettingsStore,
    context: Context?,
) {
    val themePalette = AppThemePalette({ settings.customColor })
    private var closed = false
    private val presentationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val videoCache = context?.let { app ->
        com.blfun.core.application.DownloadQueueStateHolder(
            com.blfun.infra.storage.AndroidVideoCacheStorage(app),
            com.blfun.infra.bili.BiliVideoCacheTransfer(),
            CoroutineScope(SupervisorJob() + Dispatchers.IO), Dispatchers.Main.immediate,
            { CacheService.start(app) }).also { it.initialize() }
    }
    val loginStatus: LoginStatus = LoginStatus { api.isLoggedIn }
    /** 视频页「回到首页」需要跨 Activity 通知主壳切回推荐页。 */
    val mainTabRequests = com.blfun.MainTabRequestStateHolder()
    val videoLinkResolver: VideoLinkResolver = com.blfun.infra.bili.BiliVideoLinkResolver()
    val liveReads by lazy {
        com.blfun.feature.live.application.LiveReadAccess(
            com.blfun.infra.bili.BiliLiveRepository(api), loginStatus,
            com.blfun.infra.bili.mapper.BiliLiveMessageDecoder())
    }
    fun liveDanmakuConnection(scope: CoroutineScope): LiveDanmakuConnection =
        com.blfun.infra.bili.live.BiliLiveConnection(
            com.blfun.infra.bili.live.LiveDanmakuClient(scope, webSocketFactory = api.webSocketClient))
    fun createLivePlayback(context: Context): com.blfun.feature.live.presentation.LivePlaybackRuntime =
        com.blfun.playback.AndroidLivePlaybackRuntime(
            com.blfun.infra.playback.Media3LivePlayback(
                context.applicationContext,
                com.blfun.R.layout.teak_player_view,
                // 直播 CDN 要 Cookie/Referer，否则有地址也黑屏。
                api.cookieHeader(),
            ))
    fun liveRoomState(id: Long, scope: CoroutineScope, connection: LiveDanmakuConnection, playback: LivePlayback) =
        com.blfun.feature.live.application.LiveRoomStateHolder(id, liveFallbackRoom(),
            liveReads, connection, playback, scope,
            { if (loginStatus.isLoggedIn()) session.value?.mid ?: 0L else 0L }, log = { LogCollector.record("LIVE", it) })
    val accountRepository: AccountRepository = BiliAccountRepository(
        api::nav, api::qrGenerate, api::qrPoll, api::logout,
        api::myInfo, api::updateProfile,
        // 头像上传需要 Uri，仓储契约用 String（避免 domain 层依赖 Android Uri）。
        { uri -> api.updateAvatar(android.net.Uri.parse(uri)) },
    )
    fun relationFeedStateHolder(mid: Long, fans: Boolean, frequent: Boolean): com.blfun.feature.relations.application.RelationFeedStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.relations.application.RelationFeedStateHolder(
            com.blfun.infra.bili.BiliRelationRepository(api), mid, fans, frequent,
            identity.mid, { sessionController.state.value.user?.mid }, { api.isLoggedIn },
            { !closed && sessionController.identity == identity })
    }
    fun createQrLogin() = com.blfun.feature.login.application.QrLoginStateHolder(
        com.blfun.infra.bili.BiliQrLoginRepository(api::qrGenerate, api::qrPoll))
    fun createPasswordLogin() = com.blfun.feature.login.application.PasswordLoginStateHolder(
        api.passwordLoginRepository())
    fun createSmsLogin() = com.blfun.feature.login.application.SmsLoginStateHolder(
        api.smsLoginRepository())
    val sessionController = com.blfun.core.application.SessionStateHolder(accountRepository)
    val session = com.blfun.presentation.SessionPresentationStateHolder(sessionController, presentationScope)

    /** 「资料已变更」信号：编辑资料成功后递增，空间页据此重拉自己的资料。 */
    private val profileRevision = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val profileChanges: kotlinx.coroutines.flow.StateFlow<Long> = profileRevision
    fun notifyProfileChanged() {
        profileRevision.value += 1
        presentationScope.launch { runCatching { sessionController.refresh() } }
    }
    val videoReadCache = com.blfun.feature.video.application.VideoReadCache {
        sessionController.state.value.let {
            com.blfun.feature.video.application.VideoReadCacheOwner(it.user?.mid, it.revision)
        }
    }
    // 同一实例供自动选档与「默认清晰度按网络类型二选一」复用，避免两处各造一份网络读取逻辑。
    val networkBandwidthSource = com.blfun.infra.playback.AndroidNetworkBandwidthSource(context)
    val automaticVideoQuality = AutomaticVideoQualitySelector(networkBandwidthSource, networkBandwidthSource)
    val playbackProgress: PlaybackProgressRepository = com.blfun.infra.storage.AndroidPlaybackProgressRepository(context)
    val playbackTrackingRepository = com.blfun.infra.bili.BiliPlaybackTrackingRepository(api)
    val videoEntryRepository: VideoEntryRepository = com.blfun.infra.bili.BiliVideoEntryRepository(api::view, api::viewByAid)
    val videoRepository: VideoRepository = BiliVideoRepository(
        api::view, api::related, api::pgcVideoDetail, api::seasonFavState, api::setSeasonFav,
        // 带默认参数的函数引用无法适配二参回调，显式用 lambda 绑定 pageSize。
        { mid, page -> api.subscribedSeasons(mid, page) },
        { seasonId, page -> api.subscribedSeasonVideos(seasonId, page) },
    )
    val videoMetadataRepository: VideoMetadataRepository = com.blfun.infra.bili.BiliVideoMetadataRepository(api)
    val videoActionsRepository: VideoActionsRepository = com.blfun.infra.bili.BiliVideoActionsRepository(api)
    val videoPlaybackRepository: VideoPlaybackRepository = com.blfun.infra.bili.BiliVideoPlaybackRepository(
        { request -> api.playInfo(request.detail, request.quality, request.cid, request.durationSec,
            request.codecPreference, request.cdnService) },
        api::danmaku,
        { detail -> api.cloudResumePositionMs(detail.aid, detail.cid, detail.duration) },
    )
    private val bufferHistory by lazy {
        com.blfun.infra.storage.AndroidBufferHistoryStore(requireNotNull(context))
    }
    fun createPlaybackController(context: Context, decoderMode: Int): com.blfun.feature.video.presentation.VideoPlaybackPlatform =
        com.blfun.playback.AndroidVideoPlaybackPlatform(
            com.blfun.infra.playback.Media3PlaybackController(context.applicationContext, decoderMode,
                com.blfun.core.domain.buffering.BufferSession(bufferHistory),
                { (sessionController.identity.mid?.takeIf { it > 0 }?.toString().orEmpty()) to settings.adaptiveBuffering },
                settings.loudnessEq,
                if (BuildConfig.DEBUG) { message -> LogCollector.record("PLAYBACK_TRACE", message) } else null), mediaControls)
    val recommendationOptimizer = createRecommendationOptimizer(context, presentationScope) {
        val identity = sessionController.identity
        (identity.mid?.takeIf { it > 0 }?.toString().orEmpty()) to identity.revision
    }
    private val playbackSession = com.blfun.core.application.PlaybackSessionStateHolder(presentationScope)
    val backgroundPlayback by lazy {
        com.blfun.ui.BackgroundPlaybackStateHolder(playbackSession, presentationScope,
            com.blfun.core.application.BackgroundQueueLoader(videoRepository, videoPlaybackRepository),
            com.blfun.playback.backgroundPlaybackPorts { settings })
    }
    val discDependencies by lazy {
        com.blfun.ui.DiscDependencies(backgroundPlayback, com.blfun.ui.DiscDiagnostics(
            { if (BuildConfig.DEBUG) LiveCounters.discInstances++ },
            { if (BuildConfig.DEBUG) LiveCounters.discInstances-- },
            { message -> FreezeWatchdog.log("DISC", message) },
        ))
    }
    val playbackQueue = com.blfun.core.application.PlaybackQueueStateHolder()
    val localVideoCollection = com.blfun.core.application.LocalVideoCollectionStateHolder()
    val mediaControls = com.blfun.core.application.MediaControlsRegistry()
    val playbackPauses = com.blfun.core.application.PlaybackPauseRegistry()
    val pictureInPicturePages = com.blfun.core.application.PictureInPicturePageRegistry()
    private val emoteImages by lazy { context?.let(::createEmoteImageLoader) }
    private val emoteStore = com.blfun.core.application.EmoteStore(
        com.blfun.infra.bili.BiliEmoteRepository(api),
        context?.let { com.blfun.infra.storage.FileEmoteCache(java.io.File(it.filesDir, "emote_panels")) },
        { sessionController.state.value.user?.mid ?: 0L })
    val emotes = com.blfun.presentation.EmotePresentationState(emoteStore, presentationScope)
    private val linkTitles = com.blfun.core.application.VideoLinkTitleStore(
        com.blfun.infra.bili.BiliVideoLinkTitleRepository({ api.view(it).title }, { api.viewByAid(it).bvid }),
    )
    val richTextDependencies by lazy {
        com.blfun.ui.RichTextDependencies(emotes, linkTitles,
            { scope -> com.blfun.core.application.EmojiPanelStateHolder(emoteStore, scope) },
            { context, bvid -> navigateToVideoByBvid(context, bvid) }, emoteImages)
    }
    val commentLikesStore = com.blfun.core.application.CommentLikeStore()
    val commentLikes = com.blfun.presentation.CommentLikePresentationState(commentLikesStore, presentationScope)
    val commentContentRepository: CommentContentRepository = com.blfun.infra.bili.BiliCommentContentRepository(api)
    val commentRepository: CommentRepository = BiliCommentRepository(
        { oid, type, page -> api.commentsByOid(oid, type, page) },
        { oid, type, root, page -> api.repliesByOid(oid, type, root, page) },
    )
    val feedRepository: FeedRepository = BiliFeedRepository(
        { page -> api.recommend(page, settings.recommendWeb) },
        { offset -> api.dynamicPage("all", offset) },
    )
    private data class HomeSlot(val job: Job, val view: HomeFeedState)
    /** 首页推荐与视频页「相关推荐」共用同一份反馈实现。 */
    val recommendationActions: com.blfun.core.domain.RecommendationActionsRepository =
        BiliRecommendationActionsRepository(
        api::addWatchLater, api::dislikeRecommendation, api::cancelDislikeRecommendation,
    )
    private val homeSlot = SessionResourceSlot({ sessionController.identity }, {
        val job = SupervisorJob(presentationScope.coroutineContext[Job])
        val scope = CoroutineScope(presentationScope.coroutineContext + job)
        val view = com.blfun.feature.home.presentation.createHomeFeedState(
            feedRepository, videoRepository,
            recommendationActions, scope,
            optimizer = recommendationOptimizer,
            cache = context?.let { createHomeRecommendationCache(it, sessionController.state.value.user?.mid ?: 0L,
                settings.recommendWeb, recommendationOptimizer) },
            blockUser = { mid -> commentContentRepository.block(mid) })
        HomeSlot(job, view)
    }, { it.view.close(); it.job.cancel() })
    val homeFeedState: HomeFeedState get() = homeSlot.get().view
    // 首页「直播」「番剧」两段：与推荐页同一套壳，状态在各自 feature 下，接口走 infra 仓储。
    val livePageState by lazy {
        com.blfun.presentation.live.LivePageStateHolder(
            com.blfun.infra.bili.BiliLiveDiscoverRepository(api))
    }
    val bangumiPageState by lazy {
        com.blfun.presentation.pgc.BangumiPageStateHolder(
            com.blfun.infra.bili.BiliPgcDiscoverRepository(api))
    }
    // 首页「热门」段：单列表分页，接口与 PiliPlus 热门页一致。
    val popularPageState by lazy {
        com.blfun.presentation.popular.PopularPageStateHolder(
            com.blfun.infra.bili.BiliPopularRepository(api))
    }
    val bangumiRankState by lazy {
        com.blfun.feature.pgc.application.BangumiRankStateHolder(
            com.blfun.infra.bili.BiliPgcRankRepository(api))
    }
    // 首页「影视」段：界面与番剧页完全同构，只是数据换成电影/电视剧/纪录片/综艺。
    val cinemaPageState by lazy {
        com.blfun.presentation.pgc.BangumiPageStateHolder(
            com.blfun.infra.bili.BiliCinemaDiscoverRepository(api))
    }
    val cinemaRankState by lazy {
        com.blfun.feature.pgc.application.BangumiRankStateHolder(
            com.blfun.infra.bili.BiliPgcRankRepository(api),
            indexIds = listOf(2, 5, 3, 7),
            seasonTypes = listOf(2, 5, 3, 7),
            mergedTitle = "热门影视榜",
            sectionSpecs = listOf(
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("电影榜", 2),
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("动画榜", 2, "动画"),
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("喜剧榜", 2, "喜剧"),
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("动作榜", 2, "动作"),
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("电视剧榜", 5),
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("纪录片榜", 3),
                com.blfun.feature.pgc.application.BangumiRankSectionSpec("综艺榜", 7),
            ),
        )
    }
    /** 单榜全量页用：每次进页面建一个，退出即丢，不占进程缓存。 */
    fun bangumiRankBoardState(rankId: Long, oid: String, title: String) =
        com.blfun.feature.pgc.application.BangumiRankBoardStateHolder(
            com.blfun.infra.bili.BiliPgcRankRepository(api),
            com.blfun.core.model.pgc.BangumiRankTab(rankId, title, oid))

    private val dynamicRepository by lazy {
        BiliFeedPageRepository({ type, offset, mid -> api.dynamicPage(type, offset, mid) }, api::dynamicPortal, api::dynamicUpList, api::likeFeed, api::reportDynamic)
    }
    private val dynamicFeedSlots by lazy {
        DynamicFeedSlots(
            dynamicRepository,
            { sessionController.identity },
            { sessionController.identity.mid != null },
            presentationScope,
        )
    }
    /** 动态页每个 Tab 独立列表状态；UP/直播 portal 只在「全部」加载后共享。 */
    fun dynamicFeedStateFor(type: String): FeedState = dynamicFeedSlots.stateFor(type)
    val dynamicFeedState: FeedState get() = dynamicFeedSlots.stateFor("all")
    private val commentImageRepository by lazy { com.blfun.infra.bili.BiliCommentImageRepository(api) }
    private val inlineVideoRepository by lazy {
        com.blfun.infra.bili.BiliInlineVideoRepository(api::view) { detail, preferences ->
            api.playInfo(detail, preferences.quality, codecPreference = preferences.codecPreference,
                cdnService = preferences.cdnService)
        }
    }
    fun inlineVideoStateHolder(bvid: String, quality: Int = settings.dynamicAutoPlayQuality) =
        com.blfun.feature.feed.application.InlineVideoStateHolder(inlineVideoRepository, bvid) {
            InlineVideoPreferences(quality, settings.codecPreference, settings.cdnService)
        }
    fun createInlinePlayback(context: Context, bvid: String, muted: Boolean): com.blfun.ui.InlinePlaybackRuntime {
        val controller = com.blfun.infra.playback.Media3InlinePlaybackController(context, muted, BiliApi.UA,
            mapOf("Referer" to "https://www.bilibili.com/video/$bvid/"))
        return com.blfun.ui.InlinePlaybackRuntime(controller, controller::bindSurface)
    }
    private val dynamicDetailRepository by lazy {
        com.blfun.infra.bili.BiliFeedDetailRepository(api::dynamicDetail, api::userIpLocation, api::likeFeed)
    }
    fun dynamicDetailStateHolder(initial: com.blfun.data.FeedItem) =
        com.blfun.feature.feed.application.FeedDetailStateHolder(dynamicDetailRepository, initial)
    private val privateChatRepository = com.blfun.infra.bili.BiliPrivateChatRepository(api)
    fun privateChatStateHolder(session: MessageSession): com.blfun.feature.message.application.PrivateChatStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.message.application.PrivateChatStateHolder(privateChatRepository, session,
            isCurrentOwner = { !closed && sessionController.identity == identity })
    }
    private val searchRepository = com.blfun.infra.bili.BiliSearchRepository(api)
    fun searchStateHolder() = com.blfun.feature.search.application.SearchStateHolder(searchRepository)
    fun messageSessionsStateHolder(pageType: Int = 1): com.blfun.feature.message.application.MessageSessionsStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.message.application.MessageSessionsStateHolder(
            com.blfun.infra.bili.BiliMessageSessionsRepository(api),
            { !closed && sessionController.identity == identity }, pageType)
    }
    fun messageToolsStateHolder(tool: com.blfun.feature.message.application.MessageTool):
        com.blfun.feature.message.application.MessageToolsStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.message.application.MessageToolsStateHolder(
            com.blfun.infra.bili.BiliMessageManagementRepository(api), tool,
            { !closed && sessionController.identity == identity })
    }
    private val messageBadgeRepository = com.blfun.infra.bili.BiliMessageBadgeRepository(api::messageUnreadCount)
    fun messageBadgeStateHolder(owner: Long?) = com.blfun.feature.message.application.MessageBadgeStateHolder(
        messageBadgeRepository, owner,
    )
    fun messageFeedStateHolder(kind: com.blfun.feature.message.application.MessageFeedKind):
        com.blfun.feature.message.application.MessageFeedStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.message.application.MessageFeedStateHolder(
            com.blfun.infra.bili.BiliMessageFeedRepository(api), kind,
            { !closed && sessionController.identity == identity })
    }
    val automaticCdn = com.blfun.infra.bili.AutoCdnSelector(api::cdnSampleUrl,
        context?.let { com.blfun.infra.storage.AndroidAutoCdnCache(it) }, LogCollector::record)
    fun settingsCdnStateHolder() = com.blfun.feature.settings.application.CdnSettingsStateHolder(automaticCdn)
    val mineLayout = com.blfun.core.application.MineLayoutStateHolder(
        context?.let { com.blfun.infra.storage.AndroidMineLayoutPreferences(it) }
            ?: object : MineLayoutPreferences {
                private var layout = com.blfun.core.model.settings.MineLayout()
                override fun read() = layout
                override fun write(layout: com.blfun.core.model.settings.MineLayout) { this.layout = layout }
            })
    private val mineProfileStore = com.blfun.feature.mine.application.MineProfileStore(System::currentTimeMillis)
    private val mineRepository = com.blfun.infra.bili.BiliMineRepository(api)
    val mineDependencies by lazy {
        com.blfun.ui.MineDependencies({ profile ->
            val identity = sessionController.identity
            com.blfun.feature.mine.application.MineStateHolder(profile, mineRepository, mineProfileStore,
                { sessionController.identity == identity && identity.mid == profile?.mid })
        }, { sentHistory?.all()?.take(3).orEmpty() }, mineLayout, { profile ->
            val identity = sessionController.identity
            com.blfun.feature.mine.application.MinePreviewStateHolder(
                com.blfun.infra.bili.BiliLibraryRepository(api),
                { !closed && sessionController.identity == identity && identity.mid == profile?.mid })
        }, playbackQueue)
    }
    val libraryDependencies by lazy {
        com.blfun.ui.LibraryDependencies(::libraryStateHolder, { scope, historyScope ->
            com.blfun.feature.library.application.LibraryInteractionStateHolder(
                settings.repository.general, settings.state.map { Unit }, scope, historyScope,
            )
        }, playbackQueue, localVideoCollection)
    }
    fun libraryStateHolder(): com.blfun.feature.library.application.LibraryStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.library.application.LibraryStateHolder(
            com.blfun.infra.bili.BiliLibraryRepository(api), { sessionController.identity == identity },
        )
    }
    /** 「我的订阅」页：跟账号身份绑定，切号后旧请求结果不再发布。 */
    fun subscribedSeasonsStateHolder(): com.blfun.feature.mine.application.SubscribedSeasonsStateHolder {
        val identity = sessionController.identity
        return com.blfun.feature.mine.application.SubscribedSeasonsStateHolder(
            videoRepository, { !closed && sessionController.identity == identity },
        )
    }
    fun spacePageResources(mid: Long) = SessionResourceSlot({ sessionController.identity }, {
        val identity = sessionController.identity
        com.blfun.feature.space.application.SpaceStateHolder(
            mid, com.blfun.infra.bili.BiliSpaceRepository(api),
            { !closed && sessionController.identity == identity })
    }, { it.close() })
    fun onboardingStateHolder() =
        com.blfun.feature.onboarding.application.OnboardingStateHolder(settings.repository.general)
    val videoStateFactory by lazy {
        com.blfun.feature.video.application.VideoStateFactory(
            videoEntryRepository, videoRepository, videoPlaybackRepository, videoMetadataRepository,
            videoActionsRepository, playbackTrackingRepository, playbackTrackingRepository)
    }
    val danmakuSegmentFeed by lazy {
        com.blfun.core.application.DanmakuSegmentFeed { cid, index -> api.danmakuSegment(cid, index) }
    }
    val videoPageDependencies by lazy {
        com.blfun.ui.VideoPageDependencies(videoStateFactory, playbackProgress,
            { checkNotNull(videoCache) { "视频下载存储尚未初始化" } },
            { checkNotNull(sentHistory) { "发送记录存储尚未初始化" } },
            backgroundPlayback, playbackQueue, localVideoCollection, ::createPlaybackController, LogCollector::record,
            com.blfun.ui.CommentDependencies(
                com.blfun.feature.comment.application.CommentStateFactory(
                    commentContentRepository, commentImageRepository, commentLikesStore, ::commentAiBlockConfig),
                session, commentLikes, commentLikesStore.generationState),
            danmakuSegmentFeed)
    }
    fun close() { closed = true; homeSlot.close(); dynamicFeedSlots.close(); videoReadCache.close(); settings.close(); presentationScope.cancel() }
    /** 评论屏蔽设置每次拉取时现读，用户改完下一次刷新/翻页就生效。 */
    private fun commentAiBlockConfig() = com.blfun.core.domain.CommentAiBlockConfig(
        enabled = settings.repository.message.commentAiBlockEnabled,
        strength = settings.repository.message.commentAiBlockStrength,
        replyMode = settings.repository.message.commentAiBlockReplyMode,
    )
    val sentHistory: SentHistoryStore? = context?.let { SentHistoryStore(it.applicationContext) }

    init {
        com.blfun.core.application.observeRecommendationPlayback(
            recommendationOptimizer, playbackSession, presentationScope, android.os.SystemClock::elapsedRealtime)
        presentationScope.launch {
            var previousIdentity = sessionController.identity
            sessionController.state.collect { state ->
                if (state.identity != previousIdentity) {
                    recommendationOptimizer.accountChanged()
                    mineProfileStore.clear()
                    commentLikesStore.clear()
                    emoteStore.clear()
                    linkTitles.clear()
                    playbackQueue.clear()
                    dynamicFeedSlots.clearStale()
                    homeSlot.clearStale()
                    previousIdentity = state.identity
                }
            }
        }
        TeakDebugLog.enabled = BuildConfig.DEBUG
        TeakDebugLog.sink = if (BuildConfig.DEBUG) { tag, message ->
            LogCollector.record(tag, message)
            if (tag == "MENU") LogCollector.flushSync()
        } else null
        context?.applicationContext?.let { app ->
            if (BuildConfig.DEBUG) FreezeWatchdog.start(app)
        }
    }

    companion object {
        fun create(context: Context): AppContainer {
            val app = context.applicationContext
            return AppContainer(BiliApi(app), SettingsStore(app), app)
        }
    }
}
