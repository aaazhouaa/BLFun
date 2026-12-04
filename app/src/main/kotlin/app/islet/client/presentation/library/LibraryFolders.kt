package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import app.islet.client.feature.library.application.HistoryCategory
import com.aritxonly.teak.common.navigation.TeakChip
import com.aritxonly.teak.common.navigation.TeakSlidingChipRow

/** 历史页分类胶囊：滑动指示器只负责筛选当前已加载的历史条目。 */
@Composable
internal fun LibraryHistoryCategoryBar(
    selected: HistoryCategory,
    onSelect: (HistoryCategory) -> Unit,
) {
    val categories = HistoryCategory.entries
    val chips = remember { categories.map { TeakChip(it.name, it.label) } }
    TeakSlidingChipRow(
        chips = chips,
        selectedKey = selected.name,
        onSelect = { chip -> categories.firstOrNull { it.name == chip.key }?.let(onSelect) },
        bleed = 12.dp,
        verticalPadding = 6.dp,
    )
}
