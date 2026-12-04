package app.islet.client.core.domain

interface PlaybackProgressRepository {
    fun resumeFor(bvid: String): Long
    fun resumeFor(bvid: String, cid: Long): Long = resumeFor(playbackProgressKey(bvid, cid))
    /** 分 P 未知时不写：退化的 bvid 键会被所有 cid 未知的入口读走，把分 P 进度串掉。 */
    fun save(bvid: String, cid: Long, positionMs: Long, durationMs: Long) {
        playbackProgressSaveKey(bvid, cid)?.let { save(it, positionMs, durationMs) }
    }
    fun save(bvid: String, positionMs: Long, durationMs: Long)
    fun clear(bvid: String)

    /** 上次看到的分 P；0 表示没有记录。 */
    fun lastCidFor(bvid: String): Long = 0L
    fun saveLastCid(bvid: String, cid: Long) = Unit
}

enum class ProgressSaveDecision { Skip, Clear, Write }

/** 兼容旧 CSV 记录，保留严格大于结尾保护区和 500→400 的淘汰边界。 */
fun resumePlaybackProgress(raw: String?): Long {
    val parts = raw?.split(",") ?: return 0L
    val position = parts.getOrNull(0)?.toLongOrNull() ?: return 0L
    val duration = parts.getOrNull(1)?.toLongOrNull() ?: 0L
    return if (playbackProgressDecision(position, duration) == ProgressSaveDecision.Write) position else 0L
}
fun playbackProgressDecision(positionMs: Long, durationMs: Long): ProgressSaveDecision = when {
    positionMs < 3000L -> ProgressSaveDecision.Skip
    durationMs > 0 && positionMs > durationMs - 5000L -> ProgressSaveDecision.Clear
    else -> ProgressSaveDecision.Write
}
fun playbackProgressEvictions(entries: Map<String, String?>): List<String> {
    if (entries.size <= 500) return emptyList()
    return entries.entries.sortedBy { it.value?.split(",")?.getOrNull(2)?.toLongOrNull() ?: 0L }
        .take((entries.size - 400).coerceAtLeast(0)).map { it.key }
}

/**
 * 历史接口的 progress / duration 都是秒；看完（结尾保护区）或太短时从 0 开始，与本地存盘同一套判定。
 */
fun historyResumePositionMs(progressSec: Int, durationSec: Int): Long {
    if (progressSec <= 0) return 0L
    val positionMs = progressSec * 1000L
    val durationMs = durationSec.coerceAtLeast(0) * 1000L
    return if (playbackProgressDecision(positionMs, durationMs) == ProgressSaveDecision.Write) positionMs else 0L
}

/** 未知 cid 保留旧键；已知分 P 独立存储，避免串用其他分 P 的位置。 */
fun playbackProgressKey(bvid: String, cid: Long): String =
    if (cid > 0 && bvid.isNotBlank()) "${bvid}_$cid" else bvid

/**
 * 写入时用的键：分 P 未知（详情还没回来）时返回 null，不写。
 *
 * 否则会写进退化的 bvid 键，而这个键会被所有 cid 未知的入口当成「默认 P 的进度」读走，
 * 把真正的分 P 进度串掉。旧版本留下的 bvid 键仍可读，只是不再写入。
 */
fun playbackProgressSaveKey(bvid: String, cid: Long): String? =
    if (bvid.isNotBlank() && cid > 0L) "${bvid}_$cid" else null

/**
 * 「上次看到的分 P」独立命名空间。
 *
 * 进度键的值是 `位置,时长,时间戳`，淘汰按第三段排序；分 P 记录混进去会被当成 0 优先清掉，
 * 所以单独用 `l_` 前缀，值格式 `cid,时间戳`。
 */
fun playbackLastCidKey(bvid: String): String = "l_$bvid"

fun resumeLastCid(raw: String?): Long =
    raw?.split(",")?.getOrNull(0)?.toLongOrNull()?.takeIf { it > 0L } ?: 0L

/** 与进度共用 500→400 的容量上限，避免每看一个稿件就永久留一条记录。 */
fun playbackLastCidEvictions(entries: Map<String, String?>): List<String> {
    if (entries.size <= 500) return emptyList()
    return entries.entries.sortedBy { it.value?.split(",")?.getOrNull(1)?.toLongOrNull() ?: 0L }
        .take((entries.size - 400).coerceAtLeast(0)).map { it.key }
}

/**
 * 校验候选分 P：候选不在列表里（已删除/不是本稿件的 P）时返回 0，由调用方回落到接口默认 P。
 *
 * 候选已失效时不再换成「上次看的那一集」：用户点的是某一集，静默换集比回默认 P 更糟。
 */
fun validatedPartCid(candidateCid: Long, availableCids: Collection<Long>): Long =
    if (candidateCid > 0L && candidateCid in availableCids) candidateCid else 0L

/**
 * 进页面时还没有分 P 列表，只能先按「显式 cid > 上次看的 cid > 0（接口默认 P）」定一个候选；
 * 详情回来后用 [validatedPartCid] 校验候选是否真的存在。关掉续播就不读上次的分 P。
 */
fun entryPartCid(explicitCid: Long, lastCid: Long, resumeEnabled: Boolean): Long = when {
    explicitCid > 0L -> explicitCid
    resumeEnabled && lastCid > 0L -> lastCid
    else -> 0L
}
