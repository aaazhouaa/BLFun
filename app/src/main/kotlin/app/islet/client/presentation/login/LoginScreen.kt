package app.islet.client.ui
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.islet.client.core.model.user.UserProfile
import kotlinx.coroutines.launch

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import app.islet.client.feature.login.application.QrLoginStateHolder
import app.islet.client.feature.login.application.PasswordLoginStateHolder
import app.islet.client.feature.login.application.SmsLoginStateHolder

@Composable
internal fun LoginScreen(
    controller: QrLoginStateHolder,
    passwordController: PasswordLoginStateHolder,
    smsController: SmsLoginStateHolder,
    onBack: () -> Unit,
    onSuccess: (UserProfile?) -> Unit,
) {
    val context = LocalContext.current
    val state by controller.state.collectAsState()
    // 二维码编码 + 480×480 像素遍历放到后台，别卡登录页首帧。
    var bitmap by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Bitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(state.displayQr) {
        val url = state.displayQr?.url
        bitmap = if (url == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching { qrBitmap(url, 480) }.getOrNull()
        }
    }
    val scope = rememberCoroutineScope()
    DisposableEffect(controller) { onDispose { controller.close() } }
    val smsState by smsController.state.collectAsState()
    val passwordState by passwordController.state.collectAsState()
    // 密码 / 短信登录成功后这里统一跳转；扫码登录在轮询回调里跳。
    // profile 可能为 null（服务端未返回用户信息），done 即登录成功。
    LaunchedEffect(passwordState.done, smsState.done) {
        if (passwordState.done || smsState.done) {
            onSuccess(passwordState.profile ?: smsState.profile)
        }
    }
    BackHandler(onBack = onBack)
    // 登录方式切换：0 扫码 / 1 密码 / 2 短信；只有扫码页需要轮询。
    var mode by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    if (mode == 0) {
        LaunchedEffect(controller) { controller.generate() }
        LaunchedEffect(controller, state.qr?.key) {
            state.qr?.key?.let { key -> controller.poll(key)?.let { onSuccess(it.profile) } }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LoginHeader()
        LoginModeTabs(mode) { mode = it }
        when (mode) {
            0 -> {
                LoginQrCard(bitmap, state.loading) { saveLoginQr(context, bitmap, scope) }
                OfficialAppLoginButton(enabled = controller.officialAppLoginLink() != null) {
                    controller.officialAppLoginLink()?.let { openOfficialAppLogin(context, it) }
                        ?: context.showToast("请先刷新并获取有效二维码")
                }
                LoginStatus(state) { scope.launch { controller.generate() } }
            }
            1 -> PasswordLoginForm(passwordController)
            else -> SmsLoginForm(smsController)
        }
    }
}

/** 登录方式分段切换：扫码 / 密码 / 短信验证码。 */
@Composable
internal fun LoginModeTabs(mode: Int, onSelect: (Int) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val labels = listOf("扫码登录", "密码登录", "短信登录")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (mode == index) colors.primary else colors.onBackgroundVariant.copy(alpha = 0.12f))
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    color = if (mode == index) colors.onPrimary else colors.onBackground,
                )
            }
        }
    }
}
private fun saveLoginQr(
    context: android.content.Context,
    bitmap: Bitmap?,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    if (bitmap == null) {
        context.showToast("二维码还没准备好")
        return
    }
    // 相册写入 + PNG 压缩放后台，避免点保存时卡住。
    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val ok = saveQrToGallery(context, bitmap)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            context.showToast(if (ok) "成功保存二维码" else "保存失败")
        }
    }
}
