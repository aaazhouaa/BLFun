package app.islet.client.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.islet.client.core.application.emojiCells
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InlineCommentEmoji(
    onPick: (String) -> Unit, modifier: Modifier = Modifier,
    backgroundColor: Color = MiuixTheme.colorScheme.background, topFade: Boolean = false,
) {
    val dependencies = LocalRichTextDependencies.current
    val scope = rememberCoroutineScope()
    val controller = remember(dependencies, scope) { dependencies.createEmojiPanel(scope) }
    val emotes by controller.state.collectAsState()
    DisposableEffect(controller) { onDispose { controller.close() } }
    LaunchedEffect(controller) { controller.load() }
    val packages = remember(emotes) { emotes.groupBy { it.packageId } }
    var selected by remember { mutableIntStateOf(0) }
    val selectedId = selected.takeIf { it in packages } ?: packages.keys.firstOrNull()
    val items = packages[selectedId].orEmpty()
    Column(modifier.fillMaxWidth().background(backgroundColor)) {
        if (packages.isNotEmpty()) {
            if (topFade) {
                MiuixTheme(colors = app.islet.client.hyperLightColors()) {
                    EmojiPackageTabs(packages, selectedId) { selected = it }
                }
            } else {
                EmojiPackageTabs(packages, selectedId) { selected = it }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val gap = 6.dp
            val columns = (((maxWidth - 20.dp) + gap) / (34.dp + gap)).toInt().coerceIn(2, 10)
            val cell = ((maxWidth - 20.dp) - gap * (columns - 1)) / columns
            val layout = EmojiGridLayout(
                10.dp, 8.dp, gap, columns, cell, maxHeight,
                remember(items) { emojiCells(items) },
                if (items.firstOrNull()?.size == 2) 48.dp else 40.dp,
                if (items.firstOrNull()?.size == 2) 36.dp else 28.dp,
            )
            EmojiGridContent(layout, onPick)
            if (topFade) EmojiGridTopFade(backgroundColor)
        }
    }
}