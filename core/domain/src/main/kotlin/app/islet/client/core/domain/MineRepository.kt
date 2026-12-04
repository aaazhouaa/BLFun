package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.user.UserProfile

interface MineRepository {
    suspend fun profile(): Outcome<UserProfile?>
    suspend fun relationStat(mid: Long): Outcome<Pair<Long, Long>>
    suspend fun likes(mid: Long): Outcome<Long>
    suspend fun decoration(mid: Long): Outcome<app.islet.client.core.model.user.UserProfileDecoration?> =
        Outcome.Success(null)
}
