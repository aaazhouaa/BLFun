package app.islet.client.feature.video.presentation

import com.aritxonly.teak.common.player.PixelIcon

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule

@Composable
internal fun TopBarIconAction(
    icon: Int,
    onClick: () -> Unit,
    active: Boolean = false,
    accentColor: Color = Color.White,
) {

    // 触点盒 30dp、图标 22dp，与快捷项、「更多」完全一致。
    Box(
        modifier = Modifier
            .size(TopBarSlotSize)
            .clickable(interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(
            res = icon,
            tint = if (active) accentColor else Color.White,
            modifier = Modifier.size(TopBarIconSize),
        )
    }
}

/** 全屏顶栏所有图标统一这个尺寸；互动、快捷、「更多」共用，不再各写一套。 */
internal val TopBarIconSize = 22.dp

/** 与图标配套的触点盒：30dp，保证点按区域不小于图标本身且各项留白一致。 */
internal val TopBarSlotSize = 30.dp

@Composable
internal fun PlayerIconButton(
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
internal fun PlayerTextAction(
    text: String,
    accentColor: Color,
    active: Boolean = false,
    muted: Boolean = false,
    onClick: () -> Unit,
) {

    Text(
        text = text,
        color = when {
            active -> accentColor
            muted -> Color.White.copy(alpha = 0.35f)
            else -> Color.White
        },
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        modifier = Modifier
            .clip(Capsule())
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
    )
}
