package app.islet.client.core.domain

object TabClickPolicy {
    const val DEFAULT_REFRESH = true
    fun shouldRefresh(alwaysRefresh: Boolean, atTop: Boolean): Boolean = alwaysRefresh || atTop
}
