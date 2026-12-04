package app.islet.client.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PictureInPictureAspectTest {
    @Test fun landscapeStaysAsEncoded() {
        assertEquals(1920 to 1080, pictureInPictureDisplaySize(1920, 1080))
    }

    @Test fun portraitVideoKeepsVerticalShape() {
        // Media3 交出来的已经是应用旋转后的显示尺寸，不能再交换宽高。
        assertEquals(1080 to 1920, pictureInPictureDisplaySize(1080, 1920))
    }

    @Test fun pixelRatioFoldsIntoDisplayedWidth() {
        assertEquals(1500 to 1600, pictureInPictureDisplaySize(1200, 1600, pixelWidthHeightRatio = 1.25f))
    }

    @Test fun unknownSizeIsReportedAsNull() {
        assertNull(pictureInPictureDisplaySize(0, 0))
        assertNull(pictureInPictureDisplaySize(1920, 0))
        assertNull(pictureInPictureDisplaySize(-1, 1080))
    }

    @Test fun decodedSizeWinsOverMetadata() {
        assertEquals(1080 to 1920, pictureInPictureVideoSize(1080, 1920, 720, 1280))
    }

    @Test fun metadataFillsInBeforeFirstFrame() {
        // 解码器还没出帧：用播放元数据，竖屏视频不会先开成 16:9。
        assertEquals(720 to 1280, pictureInPictureVideoSize(0, 0, 720, 1280))
    }

    @Test fun nothingKnownIsReportedAsNull() {
        assertNull(pictureInPictureVideoSize(0, 0, 0, 0))
        assertNull(pictureInPictureVideoSize(0, 0, 1280, 0))
    }
}
