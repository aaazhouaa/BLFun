package com.blfun.core.domain

import com.blfun.core.model.settings.AutoCdnSnapshot

interface AutoCdnCache {
    fun read(): AutoCdnSnapshot
    fun write(snapshot: AutoCdnSnapshot)
}
