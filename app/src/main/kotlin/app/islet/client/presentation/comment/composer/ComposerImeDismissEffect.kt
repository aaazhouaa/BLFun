package app.islet.client.ui
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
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
    // 系统正在申请/收起的键盘高度：打开面板时它仍是收起态，说明上一轮的收键盘动画还在播。
    val imeTarget = WindowInsets.imeAnimationTarget.getBottom(density) >
        WindowInsets.navigationBars.getBottom(density)
    val reportedVisible = WindowInsets.isImeVisible
    val onDismiss by rememberUpdatedState(dismiss)
    var wasDocked by remember { mutableStateOf(docked) }
    var hadDockedHeight by remember { mutableStateOf(docked) }
    var wasReportedVisible by remember { mutableStateOf(reportedVisible) }
    // 本次编辑期内键盘真的弹起过：没有这个标记的话，收起动画还没播完时重新打开面板，
    // 动画尾巴会被当成「用户刚把键盘收起来」，面板展开一半就把自己关掉。
    var shownThisEdit by remember { mutableStateOf(false) }
    var visibleThisEdit by remember { mutableStateOf(false) }
    // 刚打开面板的 350ms 内忽略 IME 收起边沿：上一次收键盘的动画可能还没结束，
    // 否则快速重开时会被误判成“用户刚把键盘收起来”，面板立刻退出。
    var editingSettled by remember { mutableStateOf(false) }
    // 选择器刚关闭的一小段时间内忽略 IME 收起：系统图库返回时键盘会重新弹起/收起一次，
    // 连续取消选图时容易被误判成用户主动收键盘。
    var pickerCooling by remember { mutableStateOf(false) }
    LaunchedEffect(editing) {
        if (editing) {
            // 以上一轮的 IME 状态做基线，会把「还在收的键盘」直接当成刚弹起。
            // 这里对齐到当前状态，只有本次编辑期内出现新的弹起/可见才算数。
            wasDocked = docked
            wasReportedVisible = reportedVisible
            shownThisEdit = docked && imeTarget
            visibleThisEdit = false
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
        if (editing) {
            if (docked && !wasDocked) shownThisEdit = true
            if (reportedVisible && !wasReportedVisible) visibleThisEdit = true
        }
        // 部分系统会在键盘已经滑完后才更新可见性，浮动键盘则从一开始就没有底部高度。
        val floatingClosed = visibleThisEdit && !hadDockedHeight && wasReportedVisible && !reportedVisible
        val closed = (shownThisEdit && !docked && wasDocked) || floatingClosed
        wasDocked = docked
        hadDockedHeight = docked || (reportedVisible && hadDockedHeight)
        wasReportedVisible = reportedVisible
        if (closed && editing && !auxiliary && !pickerActive && !pickerCooling && editingSettled) onDismiss()
    }
}
