package com.blfun

/** 顶栏与 pager 共享同一份顺序，新增入口不改变旧频道下标。 */
internal val HomeSectionTitles = com.blfun.core.model.home.HomeChannel.entries.map { it.title }
