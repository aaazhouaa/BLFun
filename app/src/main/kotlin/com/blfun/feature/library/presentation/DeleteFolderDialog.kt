package com.blfun.feature.library.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.modal.AlertDialog
import com.blfun.core.model.library.FavoriteFolder
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 删除收藏夹二次确认：默认收藏夹在列表里不给入口，这里再兜一层，防止误删。 */
@Composable
internal fun DeleteFolderDialog(
    folder: FavoriteFolder,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = { Text("删除收藏夹", fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onSurface) },
        text = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Text(
                    text = "确定删除「${folder.title}」？夹内 ${folder.count} 个内容会一并移除。",
                    fontSize = 14.sp,
                    color = colors.onSurfaceContainer,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColorsPrimary(),
                cornerRadius = 18.dp,
            ) { Text("删除", color = colors.onPrimary) }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColorsPrimary(),
                cornerRadius = 18.dp,
            ) { Text("取消", color = colors.onPrimary) }
        },
    )
}
