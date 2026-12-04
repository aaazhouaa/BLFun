package app.islet.client.core.domain

import app.islet.client.core.model.settings.AutoCdnSnapshot

interface AutoCdnCache {
    fun read(): AutoCdnSnapshot
    fun write(snapshot: AutoCdnSnapshot)
}
