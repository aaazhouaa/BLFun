package com.blfun.ui

import androidx.compose.ui.unit.sp

/**
 * 主评论、楼中楼及折叠预览共用的正文度量。
 *
 * 字号统一比原来小 1sp；行高反而 +1sp，因为正文变窄后挤在一起更难读。
 * 用户名单独一个常量：[authorSize] 给主评论与楼中楼回复行用，
 * [previewNameSize] 给折叠预览用，两者不再共用一个值。
 */
internal object CommentTypography {
    /** 主评论正文 + 楼中楼回复正文。 */
    val bodySize = 13.85.sp
    val bodyLineHeight = 22.8.sp

    /** 主评论行与楼中楼回复行的用户名。 */
    val authorSize = 12.85.sp

    /** 折叠预览：正文比主评论小 1sp，用户名与正文同号。 */
    val previewBodySize = (bodySize.value - 1).sp
    val previewLineHeight = (bodyLineHeight.value - 1).sp
    val previewNameSize = previewBodySize
}
