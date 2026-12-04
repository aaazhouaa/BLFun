package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.user.RelationPage

interface RelationRepository {
    suspend fun users(mid: Long, fans: Boolean, page: Int, frequent: Boolean): Outcome<RelationPage>
    suspend fun attribute(mid: Long): Outcome<Int?>
    suspend fun follow(mid: Long, followed: Boolean): Outcome<Unit>
}
