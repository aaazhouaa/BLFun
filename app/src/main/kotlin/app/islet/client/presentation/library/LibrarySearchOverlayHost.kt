package app.islet.client.ui
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.islet.client.core.model.library.FavoriteContentType
import app.islet.client.core.model.library.FavoriteFolder
import app.islet.client.core.model.library.FavoriteSort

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
    /** 已进入某个收藏夹：顶栏多出升序降序/排序/筛选三个按钮。 */
    var folderOpen by mutableStateOf(false)
    var descending by mutableStateOf(false)
    var folderSort by mutableStateOf(FavoriteSort.Recent)
    var folderContentType by mutableStateOf(FavoriteContentType.All)
    /** 是否允许删除当前收藏夹（默认收藏夹不可删）。 */
    var canDeleteFolder by mutableStateOf(false)
    /** 当前打开的收藏夹：删除菜单需要把具体对象交给确认框。 */
    var currentFolder by mutableStateOf<FavoriteFolder?>(null)
    /** 点击「删除文件夹」后待确认的目标：非空时由页面弹二次确认。 */
    var pendingDeleteFolder by mutableStateOf<FavoriteFolder?>(null)
    /** 排序 / 筛选菜单：状态与宿主都活在 Activity 层。 */
    val folderMenus = LibraryFolderMenus()
}
