package com.blfun.data

internal fun relationListParams(mid: Long, fans: Boolean, page: Int, frequent: Boolean) =
    com.blfun.core.domain.relationListParams(mid, fans, page, frequent)

internal fun relationNextPage(page: Int, rawCount: Int, total: Int) =
    com.blfun.core.domain.relationNextPage(page, rawCount, total)
