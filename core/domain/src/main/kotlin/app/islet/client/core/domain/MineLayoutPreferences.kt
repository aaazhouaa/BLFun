package app.islet.client.core.domain

import app.islet.client.core.model.settings.MineLayout

interface MineLayoutPreferences {
    fun read(): MineLayout
    fun write(layout: MineLayout)
}
