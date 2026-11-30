package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.comment.CommentPage

interface CommentRepository {
    suspend fun comments(oid: String, type: Int, page: Int): Outcome<CommentPage>
    suspend fun replies(oid: String, type: Int, root: Long, page: Int): Outcome<CommentPage>
}
