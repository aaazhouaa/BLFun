package app.islet.client.ui
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.modal.TeakActionSheet
import app.islet.client.core.model.video.Quality
import app.islet.client.feature.video.presentation.qualityMenuLabel

/**
 * 缓存画质 / 选集面板：互动栏「下载」与播放器内的缓存入口共用同一套底部 ActionSheet。
 *
 * 多 P / 合集可以切换“只缓存当前集”与“缓存全部”，因此 [cacheAll] 由调用方持有。
 */
@Composable
internal fun VideoCacheQualitySheet(
    visible: Boolean,
    cacheQualities: List<Quality>,
    episodeCount: Int,
    cacheAll: Boolean,
    onToggleAll: () -> Unit,
    onDismiss: () -> Unit,
    onPick: (Quality, Boolean) -> Unit,
) {
    TeakActionSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = if (cacheAll) "缓存全部 $episodeCount 集" else "选择缓存画质",
    ) {
        if (episodeCount > 1) {
            ActionSheetRow(
                label = if (cacheAll) "改为只缓存当前集" else "改为缓存全部 $episodeCount 集",
            ) { onToggleAll() }
        }
        if (cacheQualities.isEmpty()) {
            androidx.compose.material3.Text(
                "暂无可用清晰度",
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            )
        }
        cacheQualities.forEach { item ->
            ActionSheetRow(label = qualityMenuLabel(item.label)) { onPick(item, cacheAll) }
        }
    }
}
