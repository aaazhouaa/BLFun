package app.islet.client.feature.library.application
/** 返回键要消费的动作；[None] 表示交还给页面导航。 */
enum class LibraryBackAction { Search, Batch, Folder, None }

/**
 * 收藏页返回优先级。
 *
 * 批量管理是浮起来的临时状态，必须先退出；否则在收藏夹里开批量后按返回会直接把整页退掉，
 * 用户会以为「返回到上一页」而不是「取消选择」。
 */
fun libraryBackAction(searching: Boolean, batchMode: Boolean, folderOpen: Boolean): LibraryBackAction = when {
    searching -> LibraryBackAction.Search
    batchMode -> LibraryBackAction.Batch
    folderOpen -> LibraryBackAction.Folder
    else -> LibraryBackAction.None
}
