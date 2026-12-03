package com.blfun.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.blfun.feature.library.application.*
import com.aritxonly.teak.common.chrome.TeakTopGlassButton
import com.aritxonly.teak.common.chrome.teakGlassGlyphColor
import com.aritxonly.teak.common.navigation.TeakBatchAction
import com.aritxonly.teak.common.navigation.TeakBatchActionBar
import com.aritxonly.teak.common.navigation.TeakMorphMenuAnchor
import com.aritxonly.teak.common.navigation.TeakMorphMenuState
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.ExpandMore
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Sort

/** 顶栏动作按钮的最小集合：搜索之后接二级页的正序/排序/筛选。 */
@Composable
internal fun LibraryTopActions(
    menuState: TeakMorphMenuState,
    folderOpen: Boolean = false,
    descending: Boolean = false,
    onToggleDescending: () -> Unit = {},
    onOpenFolderMenu: (LibraryFolderMenu, Rect) -> Unit = { _, _ -> },
) {
    val LibraryPageBus = LocalPageChromeState.current

    TeakTopGlassButton(onClick = { LibraryPageBus.requestSearch() }) {
        LibrarySearchGlyph()
    }
    if (folderOpen) {
        // 正序/倒序要一眼看懂方向：向上箭头=倒序（新的在上），向下箭头=正序。
        LibraryGlyphTopButton(
            icon = if (descending) MiuixIcons.ExpandLess else MiuixIcons.ExpandMore,
            description = if (descending) "倒序" else "正序",
            onClick = onToggleDescending,
        )
        LibraryMenuTopButton(MiuixIcons.Sort, "排序方式", LibraryFolderMenu.Sort, onOpenFolderMenu)
        LibraryMenuTopButton(MiuixIcons.Filter, "筛选内容类型", LibraryFolderMenu.Filter, onOpenFolderMenu)
    }
    // 省略号现在走 BiliPai 同款形变菜单：按钮被吸进玻璃，菜单从按钮位置长出来。
    TeakMorphMenuAnchor(menuState) { onClick ->
        TeakTopGlassButton(onClick = onClick) {
            LibraryThreeDotsGlyph()
        }
    }
}

@Composable
internal fun LibraryMorphMenuContent(
    dismiss: (after: () -> Unit) -> Unit,
    folderOpen: Boolean = false,
    canDeleteFolder: Boolean = false,
    onDeleteFolder: (() -> Unit)? = null,
) {
    val LibraryPageBus = LocalPageChromeState.current

    GlassPopupItem(
        text = "回到顶部",
        onClick = { dismiss { LibraryPageBus.requestScrollTop() } },
    )
    GlassPopupItem(
        text = "批量管理",
        onClick = { dismiss { LibraryPageBus.requestBatch() } },
    )
    // 删除文件夹只在二级收藏夹里给入口，且默认收藏夹不可删。
    if (folderOpen && canDeleteFolder && onDeleteFolder != null) {
        GlassPopupItem(
            text = "删除文件夹",
            onClick = { dismiss { onDeleteFolder() } },
            contentColor = Color(0xFFE5484D),
        )
    }
}

@Composable
internal fun LibraryBatchOverlay() {
    val LibraryPageBus = LocalPageChromeState.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd,
    ) {
        TeakBatchActionBar(
            visible = LibraryPageBus.batchVisible,
            selectedCount = LibraryPageBus.batchCount,
            actions = buildList {
                add(TeakBatchAction("all", "全选"))
                add(
                    TeakBatchAction(
                        "delete",
                        "删除",
                        enabled = LibraryPageBus.batchCount > 0,
                        danger = true,
                    ),
                )
                if (LibraryPageBus.batchCanTransfer) {
                    add(
                        TeakBatchAction(
                            "move",
                            "移动到",
                            enabled = LibraryPageBus.batchCount > 0,
                        ),
                    )
                    add(
                        TeakBatchAction(
                            "copy",
                            "复制到",
                            enabled = LibraryPageBus.batchCount > 0,
                        ),
                    )
                }
                add(TeakBatchAction("cancel", "取消"))
            },
            onAction = { LibraryPageBus.sendBatchAction(it.key) },
            modifier = Modifier
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 14.dp),
        )
    }
}

@Composable
internal fun LibrarySearchGlyph() {
    top.yukonga.miuix.kmp.basic.Icon(
        imageVector = top.yukonga.miuix.kmp.icon.MiuixIcons.Search,
        contentDescription = "搜索",
        tint = teakGlassGlyphColor(),
        modifier = Modifier.size(22.dp),
    )
}

@Composable
internal fun LibraryThreeDotsGlyph() {
    top.yukonga.miuix.kmp.basic.Icon(
        imageVector = top.yukonga.miuix.kmp.icon.MiuixIcons.More,
        contentDescription = "更多",
        tint = teakGlassGlyphColor(),
        modifier = Modifier.size(22.dp),
    )
}

/** 顶栏图标按钮：22dp 图形，与搜索 / 更多肉眼尺寸一致。 */
@Composable
private fun LibraryGlyphTopButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    TeakTopGlassButton(onClick = onClick) {
        top.yukonga.miuix.kmp.basic.Icon(
            imageVector = icon,
            contentDescription = description,
            tint = teakGlassGlyphColor(),
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * 点击时才换算锚点：`onGloballyPositioned` 在滚动时每帧回调，
 * 直接写快照状态会让按钮每帧重组。坐标存在普通字段里。
 */
@Composable
private fun LibraryMenuTopButton(
    icon: ImageVector,
    description: String,
    menu: LibraryFolderMenu,
    onOpenMenu: (LibraryFolderMenu, Rect) -> Unit,
) {
    val coordinates = remember { CoordinatesRef() }
    LibraryGlyphTopButton(icon, description) {
        coordinates.value?.takeIf { it.isAttached }?.let { coords -> onOpenMenu(menu, coords.boundsInWindow()) }
    }
    Box(modifier = Modifier.onGloballyPositioned { coordinates.value = it })
}

private class CoordinatesRef { var value: LayoutCoordinates? = null }
