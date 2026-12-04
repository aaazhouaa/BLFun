package app.islet.client.ui
import androidx.compose.ui.unit.sp

/**
 * 主评论、楼中楼及折叠预览共用的正文度量。
 *
 * 字号统一 14sp（正文 / 用户名 / 折叠预览，含楼中楼），行高统一 23sp。
 * 用户名不再单独小一档：和正文同号后，名字行与正文行的左边缘视觉重量才一致。
 */
internal object CommentTypography {
    /** 主评论正文 + 楼中楼回复正文。 */
    val bodySize = 14.sp
    val bodyLineHeight = 23.sp

    /** 主评论行与楼中楼回复行的用户名。 */
    val authorSize = 14.sp

    /** 折叠预览：字号与行高与主评论同档，不再单独缩小。 */
    val previewBodySize = bodySize
    val previewLineHeight = bodyLineHeight
    val previewNameSize = bodySize
}
