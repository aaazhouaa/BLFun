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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.blfun.core.model.library.FavoriteFolder
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 收藏夹行（PiliPlus fav/video 风格）：封面 + 标题 + 内容数 + 简介 + 右侧「更多」。
 * 封面用该夹最近收藏的视频封面（由状态层并发补齐），不是接口里收藏夹自带的 cover。
 */
@Composable
internal fun LibraryFolderRow(
    folder: FavoriteFolder,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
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
        Spacer(Modifier.width(4.dp))
        LibraryFolderMoreButton(folder, onDelete)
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

/** 二级页顶部返回行：显示当前收藏夹标题与内容数，点左侧箭头回到文件夹列表。 */
@Composable
internal fun LibraryFolderBackRow(title: String, count: Int, onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        top.yukonga.miuix.kmp.basic.Icon(
            imageVector = MiuixIcons.ChevronBackward,
            contentDescription = "返回收藏夹列表",
            tint = colors.onBackgroundVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            color = colors.onBackground,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "$count 个内容",
            color = colors.onBackgroundVariant,
            fontSize = 12.sp,
        )
    }
}

/** 行尾「更多」：只有可删的收藏夹才给删除入口，默认收藏夹不显示。 */
@Composable
private fun LibraryFolderMoreButton(folder: FavoriteFolder, onDelete: () -> Unit) {
    var anchor by remember { mutableStateOf(Rect.Zero) }
    var expanded by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(enabled = folder.deletable) {
                if (anchor != Rect.Zero) expanded = true
            }
            .onGloballyPositioned { anchor = it.boundsInWindow() },
        contentAlignment = Alignment.Center,
    ) {
        top.yukonga.miuix.kmp.basic.Icon(
            imageVector = MiuixIcons.More,
            contentDescription = "更多",
            tint = if (folder.deletable) colors.onBackgroundVariant else colors.onBackgroundVariant.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp),
        )
    }
    TeakGlassMenu(visible = expanded, onDismiss = { expanded = false }, anchorInWindow = anchor) {
        GlassPopupItem(
            text = "删除收藏夹",
            onClick = { expanded = false; onDelete() },
            contentColor = androidx.compose.ui.graphics.Color(0xFFE5484D),
        )
    }
}
