package com.blfun.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blfun.BrandPink
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

@Composable
internal fun CommentComposerTextField(
    content: CommentComposerContent, actions: CommentComposerActions, expanded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val inputStyle = if (expanded) ComposerTextStyle.copy(fontSize = 14.sp, lineHeight = 20.sp) else ComposerTextStyle
    val draft = content.snapshot.draft
    val pendingPreview = content.pendingPreview
    val focusRequester = content.focusRequester
    // 文字被整体替换（切成回复对象带入草稿、插表情/@、发送后清空）时快速淡出淡入；
    // 逐字输入只变一个字符，不触发，否则打字会一直闪。
    val fade = remember { Animatable(1f) }
    var lastText by remember { mutableStateOf(draft) }
    LaunchedEffect(draft, content.replyName) {
        val previous = lastText
        lastText = draft
        val bulk = abs(draft.length - previous.length) > 1 ||
            (draft.isNotEmpty() && previous.isNotEmpty() &&
                !draft.startsWith(previous) && !previous.startsWith(draft))
        if (bulk) {
            fade.animateTo(0f, tween(60))
            fade.animateTo(1f, tween(90))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (expanded) 12.dp else 13.dp, bottom = 13.dp,
                start = 16.dp,
                end = if (expanded) 16.dp else (8f + 64f +
                    (if (pendingPreview != null) 30f else 0f)).dp,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = draft,
            onValueChange = actions::setDraft,
            singleLine = false,
            maxLines = 5,
            textStyle = inputStyle.copy(
                color = if (expanded) androidx.compose.ui.graphics.Color(0xFF202020) else colors.onBackground,
            ),
            cursorBrush = SolidColor(BrandPink),
            modifier = Modifier
                .fillMaxWidth()
                // 只给文字做淡入淡出；不要再套 fillMaxSize 包裹层，那会把输入框撑到最大高度。
                .graphicsLayer { alpha = fade.value }
                .focusRequester(focusRequester)
                .onFocusChanged { actions.focusChanged(it.isFocused) },

            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) {
                        val placeholderColor =
                            if (expanded) androidx.compose.ui.graphics.Color(0xFF777777)
                            else if (com.aritxonly.teak.common.theme.LocalTeakControlEmphasis.current) {
                                colors.onBackground.copy(alpha = 0.78f)
                            } else colors.onBackgroundVariant
                        val replyName = content.replyName
                        if (replyName == null) {
                            Text(
                                text = "发一条友善的评论",
                                color = placeholderColor,
                                // 和输入态使用同一套字体度量，避免一输入文字就像换了个更细的输入框。
                                style = inputStyle,
                                maxLines = if (expanded) 3 else 1,
                            )
                        } else {
                            // 「回复 @某人：」里的用户名用主题色（深色模式 primary 自身已降到 80%）。
                            Text(
                                text = androidx.compose.ui.text.buildAnnotatedString {
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = placeholderColor)) {
                                        append("回复 @")
                                    }
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = colors.primary)) {
                                        append(replyName)
                                    }
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = placeholderColor)) {
                                        append("：")
                                    }
                                },
                                style = inputStyle,
                                maxLines = if (expanded) 3 else 1,
                            )
                        }
                    }
                    inner()
                }
            },
        )
    }
}
