package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.user.*
import app.islet.client.core.model.feed.FeedPage
import app.islet.client.core.model.video.VideoItem

interface SpaceRepository {
    suspend fun searchVideos(mid: Long, keyword: String, page: Int): Outcome<List<VideoItem>>
    suspend fun block(mid: Long): Outcome<Boolean>
    suspend fun profile(mid: Long): Outcome<SpaceInfo>
    suspend fun seasons(mid: Long): Outcome<List<SpaceSeason>>
    suspend fun dynamics(mid: Long, offset: String): Outcome<FeedPage>
    suspend fun relation(mid: Long): Outcome<Int?>
    suspend fun videos(mid: Long, page: Int): Outcome<List<VideoItem>>
    suspend fun articles(mid: Long, page: Int): Outcome<List<SpaceArticle>>
    suspend fun bangumi(mid: Long, page: Int): Outcome<List<SpaceBangumi>>
    suspend fun shop(mid: Long): Outcome<List<SpaceShopItem>>
    suspend fun collection(mid: Long, collection: SpaceSeason): Outcome<List<VideoItem>>
    suspend fun follow(mid: Long, followed: Boolean): Outcome<Boolean>
}
