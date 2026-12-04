package app.islet.client.feature.library.presentation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import com.aritxonly.teak.common.modal.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 新建收藏夹对话框（PiliPlus fav_create 精简版）：名称 + 简介 + 公开开关。
 * PiliPlus 的封面选择/裁剪涉及相册与图片上传链路，暂不引入，创建后用默认封面。
 */
@Composable
internal fun CreateFolderDialog(
    show: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, intro: String, privacy: Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var title by remember { mutableStateOf(TextFieldValue("")) }
    var intro by remember { mutableStateOf(TextFieldValue("")) }
    var isPublic by remember { mutableStateOf(true) }
    AlertDialog(
        show = show,
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("新建收藏夹", fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onSurface) },
        text = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                TextField(
                    value = title,
                    onValueChange = { if (it.text.length <= 20) title = it },
                    label = "名称（必填）",
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = intro,
                    onValueChange = { if (it.text.length <= 200) intro = it },
                    label = "简介（可选）",
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("公开", fontSize = 14.sp, color = colors.onSurfaceContainer)
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = isPublic,
                        onCheckedChange = { isPublic = it },
                        enabled = !busy,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title.text, intro.text, if (isPublic) 0 else 1) },
                enabled = !busy && title.text.isNotBlank(),
                colors = ButtonDefaults.buttonColorsPrimary(),
                cornerRadius = 18.dp,
            ) { Text(if (busy) "创建中…" else "创建", color = colors.onPrimary) }
        },
        dismissButton = {
            Button(
                onClick = { if (!busy) onDismiss() },
                enabled = !busy,
                colors = ButtonDefaults.buttonColorsPrimary(),
                cornerRadius = 18.dp,
            ) { Text("取消", color = colors.onPrimary) }
        },
    )
}
