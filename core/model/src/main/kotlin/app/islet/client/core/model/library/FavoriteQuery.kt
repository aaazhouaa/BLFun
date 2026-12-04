package app.islet.client.core.model.library

/**
 * 收藏夹内容接口 `/x/v3/fav/resource/list` 的 `order` 参数，取值对齐 PiliPlus 的 `FavOrderType`。
 */
enum class FavoriteSort(val value: String) {
    Recent("mtime"),
    MostPlayed("view"),
    RecentPublish("pubtime"),
}

/**
 * 收藏夹内容的 `type` 参数：接口按内容类型过滤，0 全部 / 2 视频 / 12 音频 / 21 合集。
 *
 * 不用 `tid`：`tid` 是稿件分区（动画/音乐等），和「音频/合集」不是同一维度；
 * PiliPlus 的收藏夹详情也只用 `type`，`tid` 恒为 0。
 */
enum class FavoriteContentType(val value: Int) {
    All(0),
    Video(2),
    Audio(12),
    Season(21),
}
