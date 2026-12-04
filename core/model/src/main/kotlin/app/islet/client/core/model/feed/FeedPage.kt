package app.islet.client.core.model.feed

data class FeedPage(
    val items: List<FeedItem>,
    val offset: String,
    val hasMore: Boolean,
)
