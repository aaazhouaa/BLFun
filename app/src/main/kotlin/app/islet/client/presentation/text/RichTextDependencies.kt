package app.islet.client.ui
import androidx.compose.runtime.staticCompositionLocalOf
import app.islet.client.core.application.EmojiPanelStateHolder
import app.islet.client.core.application.VideoLinkTitleStore
import app.islet.client.presentation.EmotePresentationState

internal class RichTextDependencies(
    val emotes: EmotePresentationState, val titles: VideoLinkTitleStore,
    val createEmojiPanel: (kotlinx.coroutines.CoroutineScope) -> EmojiPanelStateHolder,
    val openVideo: (android.content.Context, String) -> Unit,
    val emoteImages: coil.ImageLoader? = null,
)
internal val LocalRichTextDependencies = staticCompositionLocalOf<RichTextDependencies> { error("富文本依赖尚未装配") }

@androidx.compose.runtime.Composable
internal fun emoteImageLoader(): coil.ImageLoader = LocalRichTextDependencies.current.emoteImages
    ?: coil.Coil.imageLoader(androidx.compose.ui.platform.LocalContext.current)
