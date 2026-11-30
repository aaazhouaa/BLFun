package com.blfun.core.domain

import com.blfun.core.common.Outcome
import com.blfun.core.model.feed.*

interface FeedPageRepository {
    suspend fun dynamicPage(type: String, offset: String, hostMid: Long?): Outcome<FeedPage>
    suspend fun dynamicPortal(): Outcome<FeedPortal>
    suspend fun dynamicUpList(offset: String): Outcome<FeedUpPage>
    suspend fun likeFeed(id: String, like: Boolean): Outcome<Boolean>

    /** 举报一条动态：B 站 `/x/dynamic/feed/dynamic_report/add`，理由编号见 [DynamicReportReason]。 */
    suspend fun reportDynamic(dynamicId: String, accusedMid: Long, reason: DynamicReportReason): Outcome<Unit>
}
