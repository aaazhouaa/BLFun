package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.video.VideoItem

/** 缓存只用于首屏兜底，更新失败不能清空已有列表。 */
interface HomeFeedCache {
    suspend fun read(): Outcome<List<VideoItem>>
    suspend fun write(items: List<VideoItem>): Outcome<Unit>
}
