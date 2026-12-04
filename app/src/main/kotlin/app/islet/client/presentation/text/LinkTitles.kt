package app.islet.client.ui
import app.islet.client.core.application.videoTextTokens
import app.islet.client.core.application.displayVideoTextToken
import androidx.compose.runtime.*
import app.islet.client.core.application.LinkTitlesStateHolder
import app.islet.client.core.model.video.ResolvedVideoLink

@Composable
internal fun rememberBiliLinkTitles(text: String): Map<String, ResolvedVideoLink> =
    rememberBiliLinkTitles(remember(text) { videoTextTokens(text) })

@Composable
internal fun rememberBiliLinkTitles(tokens: List<String>): Map<String, ResolvedVideoLink> {
    if (tokens.isEmpty()) return emptyMap()
    val store = LocalRichTextDependencies.current.titles
    val generation by store.generation.collectAsState()
    val controller = remember(tokens, store, generation) { LinkTitlesStateHolder(tokens, store) }
    val state by key(controller) { controller.state.collectAsState() }
    DisposableEffect(controller) { onDispose { controller.close() } }
    LaunchedEffect(controller) { controller.load() }
    return state
}

internal fun biliDisplayText(token: String, resolved: Map<String, ResolvedVideoLink>) = displayVideoTextToken(token, resolved)
