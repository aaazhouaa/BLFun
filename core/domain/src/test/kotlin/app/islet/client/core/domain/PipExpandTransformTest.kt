package app.islet.client.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PipExpandTransformTest {
    // 小窗与播放器位置保持同一宽高比：270/152 == 1080/608。
    private val from = listOf(60, 900, 330, 1052)
    private val to = listOf(0, 0, 1080, 608)

    /**
     * 起点是「画面还是小窗大小、且落在小窗位置上」。
     * 返回的平移量以画面自身中心为基准（graphicsLayer 的默认变换原点）。
     */
    @Test fun startFrameMatchesPipWindow() {
        val (x, y, scale) = pipExpandTransform(from, to, 0f)!!
        assertEquals(0.25f, scale, 0.0001f)
        // 缩放后宽 270：中心要落在小窗中心 (195, 976)，而画面中心是 (540, 304)。
        assertEquals(195f - 540f, x, 0.01f)
        assertEquals(976f - 304f, y, 0.01f)
    }

    @Test fun endFrameIsIdentity() {
        val (x, y, scale) = pipExpandTransform(from, to, 1f)!!
        assertEquals(0f, x, 0.01f)
        assertEquals(0f, y, 0.01f)
        assertEquals(1f, scale, 0.0001f)
    }

    @Test fun fractionIsClampedAndInvalidRectsSkipped() {
        assertEquals(pipExpandTransform(from, to, 1f), pipExpandTransform(from, to, 2f))
        assertNull(pipExpandTransform(emptyList(), to, 0.5f))
        assertNull(pipExpandTransform(listOf(10, 10, 10, 10), to, 0.5f))
    }
}