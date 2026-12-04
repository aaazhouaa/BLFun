package app.islet.client.ui
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.islet.client.feature.video.presentation.PlayerSurfaceSlots

@Composable
internal fun rememberPlayerSurfaceSlots(): PlayerSurfaceSlots = remember {
    PlayerSurfaceSlots { items, position, playing, speed, modifier, fullscreen, hotPresentation, hit, ownedCid ->
        DanmakuLayer(items = items, positionMs = position, playing = playing,
            playbackSpeed = speed, modifier = modifier, fullscreen = fullscreen,
            hotPresentation = hotPresentation, hit = hit, ownedCid = ownedCid)
    }
}
