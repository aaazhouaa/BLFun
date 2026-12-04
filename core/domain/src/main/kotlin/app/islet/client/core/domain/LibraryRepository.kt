package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.library.*
import app.islet.client.core.model.video.VideoItem

interface LibraryRepository {
    suspend fun folders(): Outcome<List<FavoriteFolder>>
    /**
     * 收藏夹内容分页。[order]、[type]、[keyword] 直接透传给接口，默认值与旧行为一致（最近收藏、全部类型、不搜索）。
     */
    suspend fun videos(
        folderId: Long,
        page: Int,
        order: FavoriteSort = FavoriteSort.Recent,
        type: FavoriteContentType = FavoriteContentType.All,
        keyword: String = "",
    ): Outcome<Pair<List<VideoItem>, Boolean>>
    suspend fun history(max: Long, viewAt: Long, business: String): Outcome<HistoryPage>
    suspend fun enrich(items: List<HistoryItem>): Outcome<List<HistoryItem>>
    suspend fun watchLater(): Outcome<List<HistoryItem>>
    suspend fun removeFavorite(aid: Long, folderId: Long): Outcome<Boolean>
    suspend fun addFavorite(aid: Long, folderId: Long): Outcome<Boolean>
    /** 新建收藏夹：返回 media_id；privacy 0 公开 / 1 私有。 */
    suspend fun createFolder(title: String, privacy: Int): Outcome<Long>
    /** 收藏夹最新一条收藏的封面（按 mtime 取第一页第一条）；空收藏夹返回空串。 */
    suspend fun latestFolderCover(folderId: Long): Outcome<String>
    suspend fun deleteFolder(folderId: Long): Outcome<Boolean>
    suspend fun deleteHistory(aid: Long): Outcome<Boolean>
    suspend fun deleteWatchLater(aid: Long): Outcome<Boolean>
}
