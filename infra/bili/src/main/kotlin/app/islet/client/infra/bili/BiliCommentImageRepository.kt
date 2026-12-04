package app.islet.client.infra.bili

import android.net.Uri
import app.islet.client.core.domain.CommentImageRepository

class BiliCommentImageRepository(private val uploadImage: suspend (String) -> String?) : CommentImageRepository {
    constructor(backend: BiliBackend) : this({ reference -> backend.uploadCommentImage(Uri.parse(reference)) })
    override suspend fun upload(reference: String) = biliOutcome { uploadImage(reference) }
}
