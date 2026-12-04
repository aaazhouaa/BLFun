package app.islet.client.feature.library.presentation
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
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 媒体库里删除选中内容的二次确认。
 *
 * 收藏 tab 的删除语义是「取消收藏」，历史/稍后再看是「删除记录」，
 * 文案按 [cancelFavorite] 区分，其余样式与 [DeleteFolderDialog] 保持一致。
 */
@Composable
internal fun DeleteVideosDialog(
    count: Int,
    cancelFavorite: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val title = if (cancelFavorite) "取消收藏" else "删除"
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        centered = true,
        title = {
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = colors.onSurface,
            )
        },
        text = {
            Text(
                text = if (cancelFavorite) {
                    if (count == 1) "确定取消收藏这个视频？" else "确定取消收藏选中的 $count 个视频？"
                } else {
                    if (count == 1) "确定删除这条记录？" else "确定删除选中的 $count 条记录？"
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                fontSize = 14.sp,
                color = colors.onSurfaceContainer,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, miuixText = title, primary = true) { Text(title) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, miuixText = "取消") { Text("取消") }
        },
    )
}
