package app.islet.client.ui
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import coil.compose.AsyncImage
import app.islet.client.AppGraph
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsPage
import app.islet.client.core.common.Outcome
import app.islet.client.core.common.messageOr
import app.islet.client.core.model.user.AccountMyInfo
import app.islet.client.core.model.user.ProfileField
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「编辑资料」页：头像 / 昵称 / 性别 / 出生年月 / 个性签名。
 *
 * 接口与逻辑取自 PiliPlus：读取 `/x/v2/account/myinfo`，修改走 `/x/member/app/{field}/update`，
 * 头像走 `/x/member/web/face/update`。昵称修改一次扣 6 硬币，因此进入前先校验余额。
 */
@Composable
fun EditProfileScreen() {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = AppGraph.accountRepository

    var info by remember { mutableStateOf<AccountMyInfo?>(null) }
    var loading by remember { mutableStateOf(true) }

    fun reload() {
        scope.launch {
            loading = true
            when (val result = repo.myInfo()) {
                is Outcome.Success -> info = result.value
                is Outcome.Failure -> context.showToast(result.error.messageOr("资料加载失败"))
            }
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { reload() }

    fun submit(field: ProfileField, value: String) {
        scope.launch {
            when (val result = repo.updateProfile(field, value)) {
                is Outcome.Success -> {
                    info = result.value
                    // 通知会话与空间页刷新，否则回到主页还是旧资料。
                    AppGraph.notifyProfileChanged()
                    context.showToast("修改成功")
                }
                is Outcome.Failure -> context.showToast(result.error.messageOr("修改失败"))
            }
        }
    }

    // 选图后上传头像；GIF 不允许（与 PiliPlus 一致）。
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val mime = context.contentResolver.getType(uri) ?: ""
        if (mime == "image/gif") {
            context.showToast("不能选 GIF")
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            when (val result = repo.updateAvatar(uri.toString())) {
                is Outcome.Success -> {
                    context.showToast("修改成功")
                    // 头像变了：丢掉旧头像磁盘缓存，否则空间页依旧显示旧图。
                    info?.mid?.takeIf { it > 0L }?.let { ProfileImageCache(context).invalidateAvatar(it) }
                    AppGraph.notifyProfileChanged()
                    reload()
                }
                is Outcome.Failure -> context.showToast(result.error.messageOr("头像上传失败"))
            }
        }
    }

    var editDialog by remember { mutableStateOf<EditTarget?>(null) }

    TeakSettingsPage(title = "编辑资料") {
        val data = info
        if (loading || data == null) {
            item(key = "loading") {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    top.yukonga.miuix.kmp.basic.Text("加载中…", color = colors.onBackgroundVariant)
                }
            }
            return@TeakSettingsPage
        }
        item(key = "basic") {
            TeakSettingsCard {
                // 头像行
                BasicComponent(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    endActions = { Arrow() },
                ) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        teakRowText("头像")
                        Spacer(Modifier.weight(1f))
                        AsyncImage(
                            model = data.face,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.surfaceContainerHigh),
                        )
                    }
                }
                // 昵称
                ProfileRow("昵称", data.name) {
                    if (data.coins < 6) context.showToast("硬币不足")
                    else editDialog = EditTarget(ProfileField.Uname, "昵称", data.name, singleLine = true, maxLength = 16)
                }
                // 性别
                ProfileRow("性别", sexText(data.sex)) {
                    editDialog = EditTarget(ProfileField.Sex, "性别", data.sex.toString(), sexChooser = data.sex)
                }
                // 出生年月
                ProfileRow("出生年月", data.birthday) {
                    editDialog = EditTarget(ProfileField.Birthday, "出生年月", data.birthday, singleLine = true, maxLength = 10)
                }
                // 个性签名
                ProfileRow("个性签名", data.sign) {
                    editDialog = EditTarget(ProfileField.Sign, "个性签名", data.sign, singleLine = false, maxLength = 70)
                }
            }
        }
        item(key = "uid") {
            TeakSettingsCard {
                ProfileRow("UID", data.mid.toString(), arrow = false) {
                    context.showToast("UID：${data.mid}")
                }
            }
        }
    }

    editDialog?.let { target ->
        if (target.sexChooser != null) {
            SexDialog(
                current = target.sexChooser,
                onDismiss = { editDialog = null },
                onPick = { sex ->
                    editDialog = null
                    submit(ProfileField.Sex, sex.toString())
                },
            )
        } else {
            TextEditDialog(
                target = target,
                onDismiss = { editDialog = null },
                onConfirm = { value ->
                    editDialog = null
                    submit(target.field, value)
                },
            )
        }
    }
}

private data class EditTarget(
    val field: ProfileField,
    val title: String,
    val initial: String,
    val singleLine: Boolean = true,
    val maxLength: Int = 30,
    val sexChooser: Int? = null,
)

@Composable
private fun Arrow() {
    Icon(
        imageVector = MiuixIcons.Basic.ArrowRight,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
        modifier = Modifier.size(width = 10.dp, height = 16.dp),
    )
}

@Composable
private fun teakRowText(text: String) {
    top.yukonga.miuix.kmp.basic.Text(
        text = text,
        fontSize = MiuixTheme.textStyles.headline1.fontSize,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
        color = MiuixTheme.colorScheme.onBackground,
    )
}

@Composable
private fun ProfileRow(
    title: String,
    value: String,
    arrow: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    BasicComponent(
        onClick = onClick,
        endActions = if (arrow) ({ Arrow() }) else null,
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            teakRowText(title)
            Spacer(Modifier.weight(1f))
            Text(
                text = value.ifBlank { "未设置" },
                color = colors.onSurfaceVariantSummary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}

private fun sexText(sex: Int): String = when (sex) {
    1 -> "男"
    2 -> "女"
    else -> "保密"
}

@Composable
private fun SexDialog(current: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("性别") },
        text = {
            Column {
                listOf(1 to "男", 0 to "保密", 2 to "女").forEach { (value, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(value) }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, fontSize = 15.sp)
                        Spacer(Modifier.weight(1f))
                        if (value == current) {
                            Text("✓", color = MiuixTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun TextEditDialog(
    target: EditTarget,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(target.initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改${target.title}") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= target.maxLength) text = it },
                singleLine = target.singleLine,
                minLines = if (target.singleLine) 1 else 4,
                keyboardOptions = KeyboardOptions(
                    imeAction = if (target.singleLine) ImeAction.Done else ImeAction.Default,
                    keyboardType = KeyboardType.Text,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                if (text == target.initial) onDismiss() else onConfirm(text)
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
