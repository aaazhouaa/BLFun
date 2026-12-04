package app.islet.client
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.islet.client.ui.CommentEditorSheet
import app.islet.client.ui.ComposerIcon
import app.islet.client.ui.ComposerIconButton
import app.islet.client.ui.ComposerPublishButton
import app.islet.client.ui.InlineCommentEmoji
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.material.LocalTeakBackdrop
import com.aritxonly.teak.common.material.LocalTeakMaterialSpec
import com.aritxonly.teak.common.material.TeakGlassIconButton
import com.aritxonly.teak.common.material.TeakGlassRecipes
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.NewMessage
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 私信底部输入栏：收起时只留一个发言按钮，点开后是与评论区一致的编辑面板。 */
@Composable
internal fun PrivateChatComposer(content: PrivateChatComposerContent, actions: PrivateChatComposerActions) {
    val colors = MiuixTheme.colorScheme
    val recipe = TeakGlassRecipes.floatingNavigation(LocalTeakMaterialSpec.current.fineTuning)
    val backdrop = LocalTeakBackdrop.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val raise = if (AppGraph.settings.bottomBarRaise) TeakChromeDefaults.RaisedBottomBarExtra else 0.dp
    val closePanel: () -> Unit = {
        actions.onClosePanel()
        focusManager.clearFocus()
        keyboard?.hide()
    }
    // 首帧面板还没组合时 FocusRequester 未 attach，editing 变 true 后再补一次；
    // 面板收起（发送成功/返回键）时清掉焦点与键盘。
    LaunchedEffect(content.editing) {
        if (content.editing) {
            runCatching { focusRequester.requestFocus() }
            if (!content.showEmoji) keyboard?.show()
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    BackHandler(enabled = content.editing) { closePanel() }
    CommentEditorSheet(
        expanded = content.editing,
        showEmoji = content.showEmoji,
        bottomRaise = raise,
        modifier = Modifier.fillMaxWidth(),
        trigger = {},
        field = {
            // 与评论区一致：输入区固定上下限，打字时面板高度不来回抖。
            Box(Modifier.fillMaxWidth().heightIn(min = 116.dp, max = 160.dp)) {
                PrivateChatTextField(content, actions, focusRequester, expanded = true)
            }
        },
        collapsedAction = {
            TeakGlassIconButton(
                onClick = { actions.onSetEditing(true) },
                size = 52.dp,
                recipe = recipe,
                backdrop = backdrop,
            ) {
                AppGlyph(MiuixIcons.Glass.NewMessage, size = 24.dp, tint = colors.onBackgroundVariant)
            }
        },
        toolbar = {
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                ComposerIconButton(ComposerIcon.Emoji, colors.onBackgroundVariant, onClick = {
                    val willShow = !content.showEmoji
                    actions.onToggleEmoji()
                    if (willShow) keyboard?.hide() else keyboard?.show()
                })
                ComposerIconButton(ComposerIcon.Image, colors.onBackgroundVariant, actions.onPickImage)
                Spacer(Modifier.width(4.dp))
                ComposerPublishButton(
                    "发送",
                    (content.draft.isNotBlank() || content.pendingImage != null) &&
                        !content.sending && !content.uploading,
                    actions.onSend,
                )
            }
        },
        emojiPanel = { height ->
            InlineCommentEmoji(
                onPick = actions.onPickEmoji,
                modifier = Modifier.height(height),
                backgroundColor = Color.White,
                topFade = true,
            )
        },
        status = {
            if (content.uploading) {
                Text(
                    text = "图片上传中…",
                    color = colors.onBackgroundVariant,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 5.dp),
                )
            }
        },
    )
}
