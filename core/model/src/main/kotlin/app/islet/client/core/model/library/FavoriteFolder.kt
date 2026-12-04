package app.islet.client.core.model.library

/**
 * [attr] 语义取自 PiliPlus 的 `isDefaultFav`：`attr and 2 == 0` 是默认收藏夹（不可删）。
 * 接口没给 attr 时退回标题判断，宁可少给一个删除入口也不误删默认收藏夹。
 */
data class FavoriteFolder(
    val id: Long,
    val title: String,
    val count: Int,
    val cover: String,
    val intro: String = "",
    val attr: Int = -1,
) {
    val deletable: Boolean
        get() = if (attr >= 0) (attr and 2) != 0 else title != "默认收藏夹"
}
