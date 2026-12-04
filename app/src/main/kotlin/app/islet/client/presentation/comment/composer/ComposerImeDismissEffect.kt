package app.islet.client.ui
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComposerImeDismissEffect(
    editing: Boolean, auxiliary: Boolean, pickerActive: Boolean = false, dismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val docked = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
    val reportedVisible = WindowInsets.isImeVisible
    val onDismiss by rememberUpdatedState(dismiss)
    var wasDocked by remember { mutableStateOf(docked) }
    var hadDockedHeight by remember { mutableStateOf(docked) }
    var wasReportedVisible by remember { mutableStateOf(reportedVisible) }
    // 刚打开面板的 350ms 内忽略 IME 收起边沿：上一次收键盘的动画可能还没结束，
    // 否则快速重开时会被误判成“用户刚把键盘收起来”，面板立刻退出。
    var editingSettled by remember { mutableStateOf(false) }
    // 选择器刚关闭的一小段时间内忽略 IME 收起：系统图库返回时键盘会重新弹起/收起一次，
    // 连续取消选图时容易被误判成用户主动收键盘。
    var pickerCooling by remember { mutableStateOf(false) }
    LaunchedEffect(editing) {
        if (editing) {
            editingSettled = false
            delay(350)
            editingSettled = true
        } else {
            editingSettled = true
        }
    }
    // 系统图片选择器会改变 IME 可见性：进出选择器时重置基线，
    // 避免把选择器收起当成用户收起键盘而退出整个编辑面板。
    LaunchedEffect(pickerActive) {
        if (pickerActive) {
            pickerCooling = true
        } else if (pickerCooling) {
            delay(800)
            pickerCooling = false
        }
        wasDocked = docked
        hadDockedHeight = docked || reportedVisible
        wasReportedVisible = reportedVisible
    }
    LaunchedEffect(docked, reportedVisible, editing, auxiliary, pickerActive) {
        // 部分系统会在键盘已经滑完后才更新可见性，浮动键盘则从一开始就没有底部高度。
        val floatingClosed = !hadDockedHeight && wasReportedVisible && !reportedVisible
        val closed = !docked && (wasDocked || floatingClosed)
        wasDocked = docked
        hadDockedHeight = docked || (reportedVisible && hadDockedHeight)
        wasReportedVisible = reportedVisible
        if (closed && editing && !auxiliary && !pickerActive && !pickerCooling && editingSettled) onDismiss()
    }
}