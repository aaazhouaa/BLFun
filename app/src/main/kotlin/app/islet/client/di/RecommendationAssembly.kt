package app.islet.client.di
import android.content.Context
import app.islet.client.core.application.RecommendationOptimizer
import app.islet.client.core.domain.RecommendationStorage
import app.islet.client.core.model.feed.RecommendationArchive
import app.islet.client.infra.storage.FileRecommendationStorage
import kotlinx.coroutines.CoroutineScope
import java.io.File
import java.security.MessageDigest

internal fun createRecommendationOptimizer(
    context: Context?, scope: CoroutineScope, owner: () -> Pair<String, Long>,
): RecommendationOptimizer {
    val storage = context?.let { FileRecommendationStorage(File(it.filesDir, "recommendation")) }
        ?: object : RecommendationStorage {
            override fun read() = RecommendationArchive()
            override fun write(archive: RecommendationArchive) = Unit
        }
    return RecommendationOptimizer(storage, scope, {
        val (account, revision) = owner()
        val key = if (account.isEmpty()) "" else MessageDigest.getInstance("SHA-256")
            .digest(account.toByteArray()).joinToString("") { "%02x".format(it) }
        key to revision
    }, log = { app.islet.client.data.LogCollector.record("RECOMMENDATION", it) })
}

/** 两种排序的兜底快照分开保存，关闭优化不会读到优化后缓存的顺序。 */
internal fun createHomeRecommendationCache(
    context: Context, account: Long, web: Boolean, optimizer: RecommendationOptimizer,
): app.islet.client.core.domain.HomeFeedCache {
    fun delegate(): app.islet.client.core.domain.HomeFeedCache {
        val suffix = if (optimizer.state.value.enabled) "_optimized" else ""
        return app.islet.client.infra.storage.FileHomeFeedCache(
            File(context.cacheDir, "home_feed/${account}_${web}$suffix.json"))
    }
    return object : app.islet.client.core.domain.HomeFeedCache {
        override suspend fun read() = delegate().read()
        override suspend fun write(items: List<app.islet.client.core.model.video.VideoItem>) = delegate().write(items)
    }
}
