package com.blfun.core.domain

import com.blfun.core.model.settings.MineLayout

interface MineLayoutPreferences {
    fun read(): MineLayout
    fun write(layout: MineLayout)
}
