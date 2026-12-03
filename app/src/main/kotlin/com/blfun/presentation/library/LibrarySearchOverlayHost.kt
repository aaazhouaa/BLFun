package com.blfun.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.blfun.core.model.library.FavoriteContentType
import com.blfun.core.model.library.FavoriteSort

/**
 * 页面壳与页面内容之间的桥。
 *
 * 顶栏和下拉菜单都画在 Activity 层，页面内容只把状态同步过来：
 * 菜单开合只影响这一层的记账，懒网格不会随之重组或重测。
 */
internal class LibrarySearchOverlayHost {
    /** 当前页面的运行时；搜索页直接读它的 StateFlow，数据变化能即时刷新。 */
    var runtime: LibraryRuntime? by mutableStateOf(null)
    /** 搜索是否展开（不含退出动画），用于驱动底层退让和顶栏淡出。 */
    var searching by mutableStateOf(false)
    /** 已进入某个收藏夹：顶栏多出正序/排序/筛选三个按钮。 */
    var folderOpen by mutableStateOf(false)
    var descending by mutableStateOf(false)
    var folderSort by mutableStateOf(FavoriteSort.Recent)
    var folderContentType by mutableStateOf(FavoriteContentType.All)
    /** 是否允许删除当前收藏夹（默认收藏夹不可删）。 */
    var canDeleteFolder by mutableStateOf(false)
    /** 点击删除文件夹：由页面内容注册的实际动作。 */
    var deleteFolder by mutableStateOf<(() -> Unit)?>(null)
    /** 排序 / 筛选菜单：宿主与锚点都活在 Activity 层。 */
    val folderMenu = LibraryFolderMenuHandle()
}
