package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import app.islet.client.core.model.comment.EmoteItem
import com.aritxonly.teak.common.navigation.TeakChip
import com.aritxonly.teak.common.navigation.TeakSlidingChipRow

@Composable
internal fun EmojiPackageTabs(
    packages: Map<Int, List<EmoteItem>>, selected: Int?,
    onSelect: (Int) -> Unit,
) {
    val chips = remember(packages) {
        packages.entries.mapIndexed { index, (id, _) ->
            TeakChip(id, "表情 ${index + 1}")
        }
    }
    TeakSlidingChipRow(
        chips = chips,
        selectedKey = selected ?: 0,
        onSelect = { onSelect(it.key as Int) },
        horizontalPadding = 10.dp,
        verticalPadding = 4.dp,
    )
}