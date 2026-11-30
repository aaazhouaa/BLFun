package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.video.VideoItem
import com.blfun.core.model.feed.FeedPage

interface FeedRepository {
    suspend fun recommend(page: Int): Outcome<List<VideoItem>>
    suspend fun dynamics(offset: String): Outcome<FeedPage>
}
