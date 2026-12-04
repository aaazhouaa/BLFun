package app.islet.client
/** 顶栏与 pager 共享同一份顺序，新增入口不改变旧频道下标。 */
internal val HomeSectionTitles = app.islet.client.core.model.home.HomeChannel.entries.map { it.title }
