package com.blfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.blfun.core.model.library.FavoriteContentType
import com.blfun.core.model.library.FavoriteFolder
import com.blfun.core.model.library.FavoriteSort
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.ExpandMore
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 收藏夹行（PiliPlus fav/video 风格）：封面 + 标题 + 内容数 + 简介。
 * 封面用该夹最近收藏的视频封面（由状态层并发补齐），不是接口里收藏夹自带的 cover。
 * 收藏夹级操作（搜索/排序/筛选/删除）在二级页的 [LibraryFolderToolbar]。
 */
@Composable
internal fun LibraryFolderRow(
    folder: FavoriteFolder,
    onOpen: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(132.dp)
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceContainerHigh),
        ) {
            AsyncImage(
                model = rememberImageRequest(folder.cover, size = 320),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f).height(82.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = folder.title,
                color = colors.onBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (folder.intro.isNotBlank()) {
                Text(
                    text = folder.intro,
                    color = colors.onBackgroundVariant,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${folder.count} 个内容",
                color = colors.onBackgroundVariant,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
    }
}

/** 「新建收藏夹」入口：与列表行同高，放在列表最上方。 */
@Composable
internal fun LibraryCreateFolderRow(onCreate: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onCreate)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("＋", color = colors.primary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(10.dp))
        Text("新建收藏夹", color = colors.primary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** 二级页操作栏会弹出的菜单种类。 */
internal enum class LibraryFolderMenu { Sort, Filter, More }

/**
 * 操作栏按钮的布局坐标。
 *
 * 用普通字段而不是快照状态：`onGloballyPositioned` 滚动时每帧都会回调，
 * 写进快照状态会让所在 item 每帧重组。坐标只在点击那一刻换算成窗口矩形。
 */
private class WindowAnchor(var coordinates: LayoutCoordinates? = null)

/**
 * 操作栏菜单的状态容器。菜单与锚点必须活在懒网格之外，
 * 否则展开/收起会重建 item、重测列表，就是抖动本身。
 */
internal class LibraryFolderMenuHandle {
    var menu by mutableStateOf<LibraryFolderMenu?>(null)
        private set
    var anchor by mutableStateOf(Rect.Zero)
        private set

    fun open(menu: LibraryFolderMenu, anchor: Rect) {
        this.anchor = anchor
        this.menu = menu
    }

    fun dismiss() { menu = null }
}

/**
 * 收藏夹二级页操作栏：返回 + 标题 + 搜索 / 正倒序 / 排序 / 筛选 / 更多。
 *
 * 菜单本体不在这里画：它由 [LibraryModePage] 挂在懒网格之外，
 * 这里只把按钮自身的窗口坐标报上去，锚点始终跟着操作栏，不跟着列表项。
 */
@Composable
internal fun LibraryFolderToolbar(
    folder: FavoriteFolder?,
    descending: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onToggleDescending: () -> Unit,
    onOpenMenu: (LibraryFolderMenu, Rect) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarButton(MiuixIcons.ChevronBackward, "返回收藏夹列表", colors.onBackgroundVariant, onBack)
        Text(
            text = folder?.title.orEmpty(),
            color = colors.onBackground,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(start = 2.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${folder?.count ?: 0} 个内容",
            color = colors.onBackgroundVariant,
            fontSize = 12.sp,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        ToolbarButton(MiuixIcons.Search, "搜索收藏夹内容", colors.onBackgroundVariant, onSearch)
        ToolbarButton(
            if (descending) MiuixIcons.ExpandMore else MiuixIcons.ExpandLess,
            if (descending) "倒序" else "正序",
            colors.onBackgroundVariant,
            onToggleDescending,
        )
        MenuToolbarButton(MiuixIcons.Sort, "排序方式", colors.onBackgroundVariant, LibraryFolderMenu.Sort, onOpenMenu)
        MenuToolbarButton(MiuixIcons.Filter, "筛选内容类型", colors.onBackgroundVariant, LibraryFolderMenu.Filter, onOpenMenu)
        // 默认收藏夹不能删：入口直接不显示，和列表期「不可删就不给菜单」保持一致。
        if (folder?.deletable == true) {
            MenuToolbarButton(MiuixIcons.More, "更多", colors.onBackgroundVariant, LibraryFolderMenu.More, onOpenMenu)
        }
    }
}

/** 操作栏菜单：排序、筛选与删除收藏夹。挂在懒网格之外，锚点来自操作栏按钮。 */
@Composable
internal fun LibraryFolderMenuHost(
    handle: LibraryFolderMenuHandle,
    sort: FavoriteSort,
    contentType: FavoriteContentType,
    onSort: (FavoriteSort) -> Unit,
    onContentType: (FavoriteContentType) -> Unit,
    onDelete: () -> Unit,
) {
    val menu = handle.menu
    // 收起后的 480ms 退场动画期间菜单仍要画出内容，否则弹簧会从一张空面板上播放、看起来像闪一下。
    var lastMenu by remember { mutableStateOf<LibraryFolderMenu?>(null) }
    val shown = menu ?: lastMenu
    androidx.compose.runtime.SideEffect { if (menu != null) lastMenu = menu }
    // 菜单收起后仍要留在组合里：TeakGlassMenu 靠 visible 从 true 变 false 播退场弹簧，
    // 直接卸载会让菜单瞬间消失。
    TeakGlassMenu(visible = menu != null, onDismiss = handle::dismiss, anchorInWindow = handle.anchor) {
        when (shown) {
            LibraryFolderMenu.Sort -> FavoriteSort.entries.forEach { option ->
                GlassPopupItem(
                    text = option.label,
                    selected = option == sort,
                    onClick = { handle.dismiss(); onSort(option) },
                )
            }
            LibraryFolderMenu.Filter -> FavoriteContentType.entries.forEach { option ->
                GlassPopupItem(
                    text = option.label,
                    selected = option == contentType,
                    onClick = { handle.dismiss(); onContentType(option) },
                )
            }
            LibraryFolderMenu.More -> GlassPopupItem(
                text = "删除收藏夹",
                onClick = { handle.dismiss(); onDelete() },
                contentColor = Color(0xFFE5484D),
            )
            null -> Unit
        }
    }
}

private val FavoriteSort.label: String
    get() = when (this) {
        FavoriteSort.Recent -> "最近收藏"
        FavoriteSort.MostPlayed -> "最多播放"
        FavoriteSort.RecentPublish -> "最近投稿"
    }

private val FavoriteContentType.label: String
    get() = when (this) {
        FavoriteContentType.All -> "全部"
        FavoriteContentType.Video -> "视频"
        FavoriteContentType.Audio -> "音频"
        FavoriteContentType.Season -> "合集"
    }

/** 带下拉菜单的操作栏按钮：点击时才把自身位置换算成窗口矩形上报给菜单宿主。 */
@Composable
private fun MenuToolbarButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    menu: LibraryFolderMenu,
    onOpenMenu: (LibraryFolderMenu, Rect) -> Unit,
) {
    val anchor = remember { WindowAnchor() }
    ToolbarButton(
        icon = icon,
        description = description,
        tint = tint,
        // item 滚出屏幕后布局坐标会分离，这时不能用它算锚点。
        onClick = { anchor.coordinates?.takeIf { it.isAttached }?.boundsInWindow()?.let { onOpenMenu(menu, it) } },
        onPlaced = { anchor.coordinates = it },
    )
}

/** 操作栏按钮：热区 32dp（≥30dp），图标统一 20dp，保证同一栏内图标尺寸一致。 */
@Composable
private fun ToolbarButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    onPlaced: (LayoutCoordinates) -> Unit = {},
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .onGloballyPositioned { onPlaced(it) },
        contentAlignment = Alignment.Center,
    ) {
        top.yukonga.miuix.kmp.basic.Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
