package app.islet.client.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.chrome.TeakComposerBackground

/** 固定底部触发器，编辑面板跟随系统输入法 inset 展开收起。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CommentEditorSheet(
    expanded: Boolean, showEmoji: Boolean, bottomRaise: Dp, modifier: Modifier = Modifier,
    trigger: @Composable () -> Unit,
    field: @Composable () -> Unit,
    collapsedAction: @Composable () -> Unit,
    toolbar: @Composable () -> Unit,
    emojiPanel: @Composable (Dp) -> Unit,
    status: @Composable () -> Unit,
    /** 收起态的固定触发器条；没有收起态内容的调用方（常驻组合的面板）传 false 免得留下空条。 */
    bottomChrome: Boolean = true,
) {
    val density = LocalDensity.current
    val ime = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val target = with(density) { WindowInsets.imeAnimationTarget.getBottom(density).toDp() }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var keyboardHeight by remember { mutableStateOf(260.dp) }
    var retained by remember { mutableStateOf(false) }
    var hadDockedIme by remember { mutableStateOf(false) }
    var editorHeight by remember { mutableIntStateOf(0) }
    SideEffect {
        if (expanded) retained = true else if (ime <= nav) retained = false
        // 收起动画没播完就重新打开时，ime 还很高但 target 已是收起态；
        // 两个都过了导航栏才算「本次真的弹出过键盘」，否则面板展开一帧就被推下去。
        if (!expanded || showEmoji) hadDockedIme = false
        else if (ime > nav && target > nav) hadDockedIme = true
        if (!showEmoji && target > nav + 40.dp) keyboardHeight = target
    }
    // 展开不主动位移：面板按 IME inset 贴在键盘上方，跟着键盘一起升起；
    // 只有收起（或键盘要收回）时，才按 IME 进度把面板随键盘一起推下去。
    val progress = if (showEmoji && expanded) 1f else
        ((ime - nav) / (keyboardHeight - nav).coerceAtLeast(1.dp)).coerceIn(0f, 1f)
    val closing = !expanded || (!showEmoji && hadDockedIme && target <= nav)
    Box(modifier.fillMaxWidth()) {
        if (bottomChrome) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                TeakComposerBackground()
                Row(
                    Modifier.fillMaxWidth().padding(bottom = nav + bottomRaise, start = 12.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) { trigger() }
                    Spacer(Modifier.width(8.dp))
                    collapsedAction()
                }
            }
        }
        if (expanded || (retained && ime > nav)) {
            Column(
                Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                    .graphicsLayer { if (closing) translationY = editorHeight * (1f - progress) }
                    .background(Color.White, TopContinuousCornerShape(22.dp))
                    .clickable(interactionSource = null, indication = null) {}
                    .padding(bottom = if (showEmoji && expanded) nav else maxOf(ime, nav)),
            ) {
                Column(
                    Modifier.fillMaxWidth().onSizeChanged { editorHeight = it.height }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    field()
                    toolbar()
                    status()
                }
                if (showEmoji && expanded) {
                    emojiPanel((maxOf(keyboardHeight, ime) - nav).coerceAtLeast(160.dp))
                }
            }
        }
    }
}
