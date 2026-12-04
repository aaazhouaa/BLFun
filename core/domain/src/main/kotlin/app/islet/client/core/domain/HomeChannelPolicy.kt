package app.islet.client.core.domain

import app.islet.client.core.model.home.HomeChannel

object HomeChannelPolicy {
    val defaults: Set<String> = HomeChannel.entries.map { it.key }.toSet()

    /**
     * 默认顺序里「直播」排在「推荐」前面。
     * 只影响展示顺序：枚举顺序不行，ordinal 是各段落页面的稳定身份。
     */
    val defaultOrder: List<String> = listOf(
        HomeChannel.Live.key, HomeChannel.Recommend.key, HomeChannel.Popular.key,
        HomeChannel.Bangumi.key, HomeChannel.Cinema.key,
    )

    fun normalize(keys: Set<String>): Set<String> =
        HomeChannel.entries.filter { it == HomeChannel.Recommend || it.key in keys }.map { it.key }.toSet()

    /** 顺序里只保留认识的频道，缺失的按默认顺序补在最后，避免老配置升级后丢 Tab。 */
    fun normalizeOrder(order: List<String>): List<String> {
        val known = defaultOrder
        val kept = order.filter { it in known }.distinct()
        return kept + known.filterNot { it in kept }
    }

    fun visible(keys: Set<String>): List<HomeChannel> =
        HomeChannel.entries.filter { it.key in normalize(keys) }

    fun ordered(keys: Set<String>, order: List<String>): List<HomeChannel> {
        val enabled = normalize(keys)
        return normalizeOrder(order).mapNotNull { key -> HomeChannel.entries.firstOrNull { it.key == key } }
            .filter { it.key in enabled }
    }

    fun selected(current: Int, keys: Set<String>, order: List<String> = defaultOrder): Int =
        current.takeIf { id -> ordered(keys, order).any { it.ordinal == id } } ?: HomeChannel.Recommend.ordinal
}
