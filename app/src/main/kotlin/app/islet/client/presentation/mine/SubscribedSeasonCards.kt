package app.islet.client.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.teak.common.icons.AppGlyph
import app.islet.client.core.model.video.SubscribedSeason
import app.islet.client.core.model.video.VideoItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 订阅合集行：与收藏夹行同一套布局——左边封面，右边文字区域。
 *
 * 取消订阅的入口放在文字区域右下角（垃圾桶图标），以前是封面右上角的「更多」，
 * 那个位置既容易误触整卡点击，也说不清楚点下去会做什么。
 */
@Composable
internal fun SubscribedSeasonRow(
    season: SubscribedSeason,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(132.dp)
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceContainerHigh),
        ) {
            if (season.cover.isNotBlank()) {
                AsyncImage(
                    model = rememberImageRequest(season.cover, size = 320),
                    contentDescription = season.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
                // 不再写死 82dp 高度：标题两行 + 数量 + UP 名 + 垃圾桶热区
                // 很可能超过 82dp，一旦超了，weight(1f) 的 Spacer 被压成 0，
                // 最后那个 32dp 的垃圾桶热区就被裁掉大半——屏幕上只剩 8×10 像素的一点。
                // 高度交给内容自然决定，封面自身 132×82.5dp，两者仍然齐平。
                .heightIn(min = 82.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = season.title,
                color = colors.onBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${season.count} 个视频",
                color = colors.onBackgroundVariant,
                fontSize = 12.sp,
                maxLines = 1,
            )
            if (season.upperName.isNotBlank()) {
                Text(
                    text = season.upperName,
                    color = colors.onBackgroundVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.weight(1f))
            // 取消订阅单独占一个点击热区，不能和整行点击混在一起，否则点垃圾桶会顺带打开合集。
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(interactionSource = null, indication = null, onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    AppGlyph(
                        MiuixIcons.Delete,
                        colors.onBackgroundVariant,
                        size = DeleteGlyphSize,
                        contentDescription = "取消订阅",
                    )
                }
            }
        }
    }
}

/** 垃圾桶图标尺寸。颜色直接用 onBackgroundVariant：它本身已是次要文字色，
 * 不需要再像旧实现那样在深色模式额外降到 80%。 */
private val DeleteGlyphSize = 22.dp

/** 合集内的视频行：封面 + 标题 + 时长，点进播放页。 */
@Composable
internal fun SubscribedSeasonVideoRow(video: VideoItem, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = rememberImageRequest(video.cover),
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = video.title,
                color = colors.onBackground,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatDuration(video.duration),
                color = colors.onBackgroundVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}
