package app.islet.client.data
internal fun relationListParams(mid: Long, fans: Boolean, page: Int, frequent: Boolean) =
    app.islet.client.core.domain.relationListParams(mid, fans, page, frequent)

internal fun relationNextPage(page: Int, rawCount: Int, total: Int) =
    app.islet.client.core.domain.relationNextPage(page, rawCount, total)
