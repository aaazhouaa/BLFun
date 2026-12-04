package app.islet.client.infra.storage

import app.islet.client.core.domain.resumePlaybackProgress
import app.islet.client.core.domain.resumeLastCid
import app.islet.client.core.domain.playbackProgressEvictions
import app.islet.client.core.domain.playbackProgressDecision
import app.islet.client.core.domain.playbackLastCidEvictions
import app.islet.client.core.domain.playbackLastCidKey
import android.content.Context
import android.content.SharedPreferences
import app.islet.client.core.domain.*

/** 原文件名、键名和 position,duration,timestamp 字符串不变，可直接读取旧安装数据。 */
class AndroidPlaybackProgressRepository(context: Context?, private val clock: () -> Long = System::currentTimeMillis) : PlaybackProgressRepository {
    private val prefs = context?.applicationContext?.getSharedPreferences("playback_progress", Context.MODE_PRIVATE)
    @Volatile private var writesSincePrune = 0
    @Volatile private var pruned = false
    // SharedPreferences 的整份读写不贵但不该占界面线程；写和清理串行到同一条后台线程。
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "playback-progress").apply { isDaemon = true }
    }
    // 清理旧进度放到第一次写入时做：构造期在 App 启动主线程上，不能在这里读整份 XML。
    private fun pruneOnce(store: SharedPreferences) {
        if (pruned) return
        pruned = true
        prune(store)
    }
    override fun resumeFor(bvid: String): Long {
        val store = prefs ?: return 0L
        if (bvid.isBlank()) return 0L
        return resumePlaybackProgress(store.getString("p_$bvid", null))
    }
    override fun lastCidFor(bvid: String): Long {
        val store = prefs ?: return 0L
        if (bvid.isBlank()) return 0L
        return resumeLastCid(store.getString(playbackLastCidKey(bvid), null))
    }
    override fun saveLastCid(bvid: String, cid: Long) {
        val store = prefs ?: return
        if (bvid.isBlank() || cid <= 0L) return
        writer.execute {
            pruneOnce(store)
            // 换清晰度/换音轨都会重走起播，同一集不必反复写盘。
            if (resumeLastCid(store.getString(playbackLastCidKey(bvid), null)) == cid) return@execute
            store.edit().putString(playbackLastCidKey(bvid), "$cid,${clock()}").apply()
        }
    }
    override fun save(bvid: String, positionMs: Long, durationMs: Long) {
        val store = prefs ?: return
        if (bvid.isBlank()) return
        writer.execute {
            pruneOnce(store)
            when (playbackProgressDecision(positionMs, durationMs)) {
                ProgressSaveDecision.Skip -> return@execute
                ProgressSaveDecision.Clear -> { clear(bvid); return@execute }
                ProgressSaveDecision.Write -> store.edit().putString("p_$bvid", "$positionMs,$durationMs,${clock()}").apply()
            }
            writesSincePrune++
            if (writesSincePrune >= 100) { writesSincePrune = 0; prune(store) }
        }
    }
    override fun clear(bvid: String) {
        if (bvid.isNotBlank()) prefs?.edit()?.remove("p_$bvid")?.apply()
    }
    private fun prune(store: SharedPreferences) {
        val entries = store.all.filterKeys { it.startsWith("p_") }.mapValues { it.value as? String }
        val keys = playbackProgressEvictions(entries)
        // 分 P 记录与进度分开淘汰：两者的值格式不同，混在一次排序里会把分 P 记录当成最旧的一条。
        val lastEntries = store.all.filterKeys { it.startsWith("l_") }.mapValues { it.value as? String }
        val lastKeys = playbackLastCidEvictions(lastEntries)
        if (keys.isEmpty() && lastKeys.isEmpty()) return
        val editor = store.edit()
        keys.forEach { editor.remove(it) }
        lastKeys.forEach { editor.remove(it) }
        editor.apply()
    }
}
