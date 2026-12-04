package app.islet.client.core.model.video

/**
 * 已订阅的 UGC 合集。
 *
 * 字段名对齐 PiliPlus 的 `SubItemModel`：`id` 即合集 season_id（`/x/v3/fav/folder/collected/list`
 * 在 type=21 时给出合集本体），取消订阅时原样回传这个 id。
 */
data class SubscribedSeason(
    val seasonId: Long,
    val title: String,
    val cover: String,
    val count: Int,
    val upperName: String,
    val upperMid: Long,
)
