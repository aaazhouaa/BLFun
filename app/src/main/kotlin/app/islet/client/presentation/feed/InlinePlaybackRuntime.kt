package app.islet.client.ui
import android.view.TextureView
import app.islet.client.core.application.InlinePlaybackController

/** 原生绑定由 app 容器装配，展示层只保留 TextureView 的布局。 */
internal data class InlinePlaybackRuntime(
    val controller: InlinePlaybackController,
    val bindSurface: (TextureView) -> Unit,
)
