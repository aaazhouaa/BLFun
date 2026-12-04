package app.islet.client.feature.library.presentation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import app.islet.client.core.model.library.FavoriteFolder
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 删除收藏夹二次确认：默认收藏夹在列表里不给入口，这里再兜一层，防止误删。
 *
 * 弹窗强制居中（[AlertDialog] 的 centered）：手机竖屏窗口不到大屏阈值，
 * 不显式指定的话会贴着屏幕底部弹出，和「确认删除」的语气不搭。
 * 标题自绘居中并留出比正文更大的上间距；按钮用主题色实心 + 中性次按钮等宽排列。
 */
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
        centered = true,
        title = {
            Text(
                text = "删除收藏夹",
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = colors.onSurface,
            )
        },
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
            TextButton(onClick = onConfirm, miuixText = "删除", primary = true) { Text("删除") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, miuixText = "取消") { Text("取消") }
        },
    )
}
