package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.user.UserProfile

interface MineRepository {
    suspend fun profile(): Outcome<UserProfile?>
    suspend fun relationStat(mid: Long): Outcome<Pair<Long, Long>>
    suspend fun likes(mid: Long): Outcome<Long>
    suspend fun decoration(mid: Long): Outcome<com.blfun.core.model.user.UserProfileDecoration?> =
        Outcome.Success(null)
}
