package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.comment.CommentPage

interface CommentRepository {
    suspend fun comments(oid: String, type: Int, page: Int): Outcome<CommentPage>
    suspend fun replies(oid: String, type: Int, root: Long, page: Int): Outcome<CommentPage>
}
