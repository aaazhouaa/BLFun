package app.islet.client
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.islet.client.ui.ComposerTextStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PrivateChatTextField(
    content: PrivateChatComposerContent, actions: PrivateChatComposerActions,
    focusRequester: FocusRequester, expanded: Boolean = false,
) {
    val draft = content.draft
    val colors = MiuixTheme.colorScheme
    val textColor = if (expanded) Color(0xFF202020) else colors.onBackground
    val placeholderColor = if (expanded) Color(0xFF777777) else colors.onBackgroundVariant
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 13.dp, bottom = 13.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = draft,
            onValueChange = actions.onDraftChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            singleLine = false,
            maxLines = 5,
            textStyle = ComposerTextStyle.copy(color = textColor),
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) {
                        Text(
                            text = "发个消息聊聊呗",
                            color = placeholderColor,
                            style = ComposerTextStyle,
                            maxLines = 1,
                        )
                    }
                    inner()
                }
            },
        )
    }
}
