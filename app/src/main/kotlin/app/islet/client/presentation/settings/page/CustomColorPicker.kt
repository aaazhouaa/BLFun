package app.islet.client.ui
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** 取色盘里一键点选的常用色：先定个大概，再到板子上微调。 */
private val PickerSwatches = listOf(
    Color(0xFF0D9488),
    Color(0xFF2563EB),
    Color(0xFF7C3AED),
    Color(0xFFDB2777),
    Color(0xFFFB7299),
    Color(0xFFEA580C),
    Color(0xFF16A34A),
    Color(0xFF475569),
)

/** 取色盘的色相条渐变：每 10 度一个色标、饱和度拉满，色标太少会刷出可见色带。 */
private val HueSweep = List(37) { Color.hsv(it * 10f, 1f, 1f) }

/**
 * 自定义主题色取色盘，窗口级弹层。
 *
 * 照 MTF 的自绘取色器：上面是饱和度/明度板，下面是色相条，均可点按或拖动；
 * 底部一排常用色快捷块，确认后回传所选颜色。
 */
@Composable
internal fun CustomColorPicker(
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val hsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1]) }
    var brightness by remember { mutableFloatStateOf(hsv[2]) }
    val current = Color.hsv(hue, saturation, brightness)
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    var hueBarSize by remember { mutableStateOf(IntSize.Zero) }

    fun pickSatValue(position: Offset) {
        if (padSize.width == 0 || padSize.height == 0) return
        saturation = (position.x / padSize.width).coerceIn(0f, 1f)
        brightness = 1f - (position.y / padSize.height).coerceIn(0f, 1f)
    }

    fun pickHue(position: Offset) {
        if (hueBarSize.width == 0) return
        hue = (position.x / hueBarSize.width * 360f).coerceIn(0f, 360f)
    }

    fun pickSwatch(swatch: Color) {
        FloatArray(3).also { AndroidColor.colorToHSV(swatch.toArgb(), it) }.let {
            hue = it[0]
            saturation = it[1]
            brightness = it[2]
        }
    }

    WindowDialog(
        show = true,
        title = "自定义主题色",
        summary = "点按或拖动取色，确认后立即生效",
        onDismissRequest = onDismiss,
        largeScreen = true,
    ) {
        val colors = MiuixTheme.colorScheme
        Column(Modifier.fillMaxWidth()) {
            // 饱和度/明度板：横向白到纯色相，纵向透明到黑；光标就是落点
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .onSizeChanged { padSize = it }
                    .onPickGesture { pickSatValue(it) },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                }
                if (padSize.width > 0) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (saturation * padSize.width).roundToInt() - 11.dp.roundToPx(),
                                    ((1f - brightness) * padSize.height).roundToInt() - 11.dp.roundToPx(),
                                )
                            }
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(current),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 色相条：滑块是带白边的当前色圆点，位置按色相占比连续算
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .onSizeChanged { hueBarSize = it }
                    .onPickGesture { pickHue(it) },
                contentAlignment = Alignment.CenterStart,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.horizontalGradient(HueSweep))
                }
                if (hueBarSize.width > 0) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (hue / 360f * hueBarSize.width).roundToInt() - 12.dp.roundToPx(),
                                    0,
                                )
                            }
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(current),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 当前色预览与色值
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(current),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "#%06X".format(current.toArgb() and 0xFFFFFF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }

            Spacer(Modifier.height(14.dp))

            // 常用色：一格一个，点一下整套换过去，省得每次从板子上捞
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PickerSwatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(swatch)
                            .clickable { pickSwatch(swatch) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceContainerHigh)
                        .clickable(onClick = onDismiss),
                ) {
                    Text(
                        text = "取消",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(current)
                        .clickable { onConfirm(current) },
                ) {
                    Text(
                        text = "确定",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        // 底色可能是接近白色的亮色：白字会整个看不见，按明度换黑字
                        color = if (current.luminance() > 0.5f) Color.Black else Color.White,
                    )
                }
            }
        }
    }
}

/**
 * 点按取落点、按住拖动连续取色。
 *
 * 单用 detectDragGestures 不吃轻点（要先走过 slop 才算拖动），单用 detectTapGestures
 * 又会把按下消费掉、拖动收不到；故自己合成：按下即取，之后跟随拖动。
 */
@Composable
private fun Modifier.onPickGesture(pick: (Offset) -> Unit): Modifier {
    val current by rememberUpdatedState(pick)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            current(down.position)
            drag(down.id) { change -> current(change.position) }
        }
    }
}
