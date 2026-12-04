package app.islet.client.infra.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/** 进程内共用有界缓存，重播时可以读取之前已下载的媒体片段。 */
@OptIn(UnstableApi::class)
internal object PlaybackReplayCache {
    private const val MAX_BYTES = 512L * 1024 * 1024
    @Volatile private var cache: SimpleCache? = null

    fun wrap(context: Context, upstream: DataSource.Factory): DataSource.Factory =
        wrap(context, upstream, StandaloneDatabaseProvider(context.applicationContext))

    /**
     * [databaseProvider] 为 null 时退回文件索引；不依赖 SQLite 的环境（测试、容器）也能使用。
     */
    fun wrap(context: Context, upstream: DataSource.Factory, databaseProvider: DatabaseProvider?): DataSource.Factory {
        val instance = runCatching { getCache(context.applicationContext, databaseProvider) }.getOrNull()
            ?: return upstream
        return CacheDataSource.Factory()
            .setCache(instance)
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun getCache(context: Context, databaseProvider: DatabaseProvider?): SimpleCache =
        cache ?: synchronized(this) {
            cache ?: buildCache(context, databaseProvider).also { cache = it }
        }

    private fun buildCache(context: Context, databaseProvider: DatabaseProvider?): SimpleCache {
        val dir = File(context.cacheDir, "playback_replay")
        val evictor = LeastRecentlyUsedCacheEvictor(MAX_BYTES)
        return if (databaseProvider == null) SimpleCache(dir, evictor)
        else SimpleCache(dir, evictor, databaseProvider)
    }
}