package app.islet.client.ui
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import app.islet.client.BrandPink
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun androidx.compose.foundation.layout.RowScope.HomeSearchEditor(search: HomeTopBarSearch, actions: HomeTopBarActions) {
    val searchResultsVisible = search.resultsVisible
    val searchQuery = search.query
    val onQueryChange = actions.onQueryChange
    val onSubmitSearch = actions.onSubmitSearch
    // 输入框用 TextFieldValue 驱动：只给 String 时，文本被外部改写（点历史记录回填、
    // 从结果页退回搜索页）会按新文本重建选区，光标落在开头。
    var fieldValue by remember { mutableStateOf(TextFieldValue(searchQuery, TextRange(searchQuery.length))) }
    // 外部回填统一把光标放到末尾；输入法自己的编辑不改写它，否则打字中途光标会跳位。
    LaunchedEffect(searchQuery) {
        if (fieldValue.text != searchQuery) {
            fieldValue = TextFieldValue(searchQuery, TextRange(searchQuery.length))
        }
    }
    val focusRequester = remember { FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(searchResultsVisible) {
        if (searchResultsVisible) {
            // 提交搜索后进入结果页：主动退出输入框并收起输入法。
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            // 从结果页回到搜索页时，自动聚焦并弹出输入法；光标放到末尾继续编辑。
            if (fieldValue.text.isNotEmpty() && fieldValue.selection != TextRange(fieldValue.text.length)) {
                fieldValue = fieldValue.copy(selection = TextRange(fieldValue.text.length))
            }
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }
    BasicTextField(
        value = fieldValue,
        onValueChange = {
            fieldValue = it
            onQueryChange(it.text)
        },
        singleLine = true,
        textStyle = ComposerTextStyle.copy(
            color = MiuixTheme.colorScheme.onBackground,
        ),
        cursorBrush = SolidColor(BrandPink),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
        modifier = Modifier.weight(1f).focusRequester(focusRequester),
        decorationBox = { innerTextField ->
            if (searchQuery.isEmpty()) {
                Text(
                    text = search.placeholder,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    style = ComposerTextStyle,
                    maxLines = 1,
                )
            }
            innerTextField()
        },
    )
}
