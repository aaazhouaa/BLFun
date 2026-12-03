package com.blfun.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** 编辑面板底部工具行：表情 / 图片 / 发布。 */
@Composable
internal fun CommentComposerToolbar(content: CommentComposerContent, actions: CommentComposerActions) {
    val foreground = Color(0xFF666666)
    val enabled = (content.snapshot.draft.isNotBlank() || content.snapshot.pendingPictures != null) &&
        !content.snapshot.sending && !content.snapshot.uploading
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        ComposerIconButton(ComposerIcon.Emoji, foreground, actions::toggleEmoji)
        ComposerIconButton(ComposerIcon.Image, foreground, actions.pickImage)
        Spacer(Modifier.width(4.dp))
        ComposerPublishButton("发布", enabled, actions::send)
    }
}