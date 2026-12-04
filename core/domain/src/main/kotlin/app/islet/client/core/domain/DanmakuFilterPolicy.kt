package app.islet.client.core.domain

import app.islet.client.core.model.video.DanmakuItem

data class DanmakuFilterOptions(val dedupe: Boolean, val blockScroll: Boolean, val blockFixed: Boolean,
    val blockColor: Boolean, val blockAdvanced: Boolean, val blockCount: Boolean,
    val keywordFilter: Boolean, val keywords: Set<String>,
    val blockPureNumber: Boolean = false, val blockPureSymbol: Boolean = false,
    val blockPureEmote: Boolean = false)

/** 先过滤再按原输入顺序去重，最后排序；滚动、固定和逆向弹幕均保留区分大小写规则。 */
fun filterDanmaku(items: List<DanmakuItem>, options: DanmakuFilterOptions): List<DanmakuItem> = with(options) {
    items.asSequence()
        .filter { it.text.isNotBlank() && it.mode in 1..6 }
        .filter { item ->
            when {
                blockScroll && (item.mode in 1..3 || item.mode == 6) -> false
                blockFixed && (item.mode == 4 || item.mode == 5) -> false
                blockColor && (item.color != 0xFFFFFF || item.vipColor) -> false
                blockCount && item.count > 1 -> false
                blockPureEmote && isPureDanmakuEmote(item.text) -> false
                blockPureSymbol && isPureDanmakuSymbol(item.text) -> false
                blockPureNumber && isPureDanmakuNumber(item.text) -> false
                keywordFilter && keywords.any { key -> key.isNotBlank() && item.text.contains(key) } -> false
                else -> true
            }
        }
        .let { source -> if (dedupe) source.distinctBy { it.text } else source }
        .toList()
        .let { filtered ->
            // 网络分段通常已按时间排序，避免对每次设置投影重复分配排序副本。
            if ((1 until filtered.size).all { filtered[it - 1].timeMs <= filtered[it].timeMs }) filtered
            else filtered.sortedBy { it.timeMs }
        }
}

/** 纯数字：去掉首尾空白后只剩数字字符（含全角数字）。 */
fun isPureDanmakuNumber(text: String): Boolean =
    text.trim().let { body -> body.isNotEmpty() && body.all { it.isDigit() } }

/** 表情弹幕在文本层是 `[表情名]` 片段；整条都由这种片段组成即为纯表情。 */
private val emoteSegments = Regex("""^(\[[^\[\]]{1,20}])+$""")

/** 颜文字特征字符：命中的符号串归为表情，不算「纯符号」。 */
private const val KaomojiMarks = "╯╰∀≧≦▽ω°□︶︿￣︽﹏´｀・ᕕᕗヽノﾉ┻━┳┓┏┛┗"

fun isPureDanmakuEmote(text: String): Boolean {
    val body = text.trim()
    if (body.isEmpty()) return false
    if (emoteSegments.matches(body)) return true
    // 颜文字里的 ∀/ω 仍是 Unicode 字母，先把特征字符剔除再判「只剩符号」。
    return body.any { it in KaomojiMarks } && body.none { it !in KaomojiMarks && it.isLetterOrDigit() }
}

/** 纯符号：不含任何字母、数字，也排除颜文字，只剩标点符号。 */
fun isPureDanmakuSymbol(text: String): Boolean {
    val body = text.trim()
    return body.isNotEmpty() && body.none { it.isLetterOrDigit() || it in KaomojiMarks }
}
