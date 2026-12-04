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

/** 固定底部触发器，编辑面板单独跟随系统输入法 inset。 */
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
) {
    val density = LocalDensity.current
    val ime = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val target = with(density) { WindowInsets.imeAnimationTarget.getBottom(density).toDp() }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var keyboardHeight by remember { mutableStateOf(260.dp) }
    var retained by remember { mutableStateOf(false) }
    var editorHeight by remember { mutableIntStateOf(0) }
    // 面板完整打开后保持不动：切换表情/键盘时不再让 IME 进度把整块面板收回去。
    var heldOpen by remember { mutableStateOf(false) }
    SideEffect {
        if (expanded) retained = true else if (ime <= nav) retained = false
        if (!showEmoji && target > nav + 40.dp) keyboardHeight = target
        if (expanded && (showEmoji || (target > nav && ime >= target - 1.dp))) heldOpen = true
        if (!expanded) heldOpen = false
    }
    val progress = if (expanded && heldOpen) 1f else
        ((ime - nav) / (keyboardHeight - nav).coerceAtLeast(1.dp)).coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth()) {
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
        if (expanded || (retained && ime > nav)) {
            Column(
                Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                    .graphicsLayer { translationY = editorHeight * (1f - progress) }
                    .background(Color.White, TopContinuousCornerShape(22.dp))
                    .clickable(interactionSource = null, indication = null) {}
                    // 展开期间底部占位固定按键盘高度：表情与键盘共用同一块区域，
                    // 切换时只换内容，面板高度和输入区位置不变。
                    .padding(
                        bottom = when {
                            showEmoji && expanded -> nav
                            expanded -> maxOf(ime, keyboardHeight)
                            else -> maxOf(ime, nav)
                        },
                    ),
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