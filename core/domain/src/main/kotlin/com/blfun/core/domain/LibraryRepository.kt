package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.library.*
import com.blfun.core.model.video.VideoItem

interface LibraryRepository {
    suspend fun folders(): Outcome<List<FavoriteFolder>>
    suspend fun videos(folderId: Long, page: Int): Outcome<Pair<List<VideoItem>, Boolean>>
    suspend fun history(max: Long, viewAt: Long, business: String): Outcome<HistoryPage>
    suspend fun enrich(items: List<HistoryItem>): Outcome<List<HistoryItem>>
    suspend fun watchLater(): Outcome<List<HistoryItem>>
    suspend fun removeFavorite(aid: Long, folderId: Long): Outcome<Boolean>
    suspend fun addFavorite(aid: Long, folderId: Long): Outcome<Boolean>
    /** 新建收藏夹：返回 media_id；privacy 0 公开 / 1 私有。 */
    suspend fun createFolder(title: String, privacy: Int): Outcome<Long>
    suspend fun deleteHistory(aid: Long): Outcome<Boolean>
    suspend fun deleteWatchLater(aid: Long): Outcome<Boolean>
}
