package app.islet.client.infra.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceInputStream
import androidx.media3.datasource.DataSpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class PlaybackReplayCacheTest {
    @Test fun replayAndSeekReadBufferedBytesWithoutOpeningTheUpstream() {
        val payload = ByteArray(64) { it.toByte() }
        var upstreamOpens = 0
        val upstream = DataSource.Factory {
            val source = ByteArrayDataSource(payload)
            object : DataSource by source {
                override fun open(dataSpec: DataSpec): Long {
                    upstreamOpens++
                    return source.open(dataSpec)
                }
            }
        }
        // 文件索引不依赖 SQLite：容器内 Robolectric 没有 aarch64 的原生库。
        val factory = PlaybackReplayCache.wrap(RuntimeEnvironment.getApplication(), upstream, null)
        val uri = Uri.parse("https://example.invalid/replay-cache-test.m4s")
        val first = DataSpec.Builder().setUri(uri).build()
        val replay = first.buildUpon().setPosition(8).setLength(16).build()

        assertArrayEquals(payload, factory.read(first))
        assertArrayEquals(payload.copyOfRange(8, 24), factory.read(replay))
        assertEquals(1, upstreamOpens)
    }

    private fun DataSource.Factory.read(spec: DataSpec): ByteArray =
        DataSourceInputStream(createDataSource(), spec).use { it.readBytes() }
}