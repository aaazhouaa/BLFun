package app.islet.client.ui
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.islet.client.feature.home.presentation.pullRefreshReveal
import com.aritxonly.teak.common.chrome.teakProgressiveBarBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 下拉刷新指示器：圆弧跟随下拉进度生长，松手刷新时整圈旋转。
 *
 * 故意挂在 App 层（不在顶栏内部）：顶栏背景是 `progressiveTextureBlur`，会给整层建
 * 离屏图层并按矩形裁剪，放里面的话探出顶栏的部分会被切掉。
 *
 * [fraction] / [refreshing] 用 lambda 传入，拖动过程中在绘制阶段读取，不触发整块顶栏重组。
 */
@Composable
fun HomePullIndicator(
    fraction: () -> Float,
    refreshing: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val spin = rememberInfiniteTransition(label = "pull_refresh_spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "pull_refresh_angle",
    )
    // 只在文案真正变化时重组（跨过阈值、开始/结束刷新），不随每一帧下拉进度重组。
    val label by remember {
        derivedStateOf {
            when {
                refreshing() -> "正在刷新"
                fraction() >= 1f -> "松开刷新"
                else -> "下拉刷新"
            }
        }
    }
    val reveal: () -> Float = {
        if (refreshing()) 1f else pullRefreshReveal(fraction())
    }
    Column(
        modifier = modifier.graphicsLayer {
            val value = reveal().coerceIn(0f, 1f)
            alpha = value
            translationY = (1f - value) * -18f
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(24.dp)) {
            val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            val progress = fraction().coerceIn(0f, 1f)
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            val topLeft = Offset(stroke.width / 2f, stroke.width / 2f)
            if (refreshing()) {
                drawArc(
                    color = colors.primary,
                    startAngle = spin.value,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
            } else if (progress > 0f) {
                drawArc(
                    color = colors.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = label, color = colors.primary, fontSize = 12.sp)
    }
}

/**
 * 顶栏渐变模糊：实现已抽到 TeakUI 的 `Modifier.teakProgressiveBarBlur()`。
 * 这里保留旧名字，避免首页 / 动态页的调用点到处改。
 */
@Composable
fun Modifier.teakBarBlur(): Modifier = teakProgressiveBarBlur()