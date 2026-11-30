package com.blfun.infra.bili

import com.blfun.core.common.Outcome
import com.blfun.core.domain.PopularRepository
import com.blfun.core.model.video.PopularPage

/** 首页「热门」段：PiliPlus 同款 `/x/web-interface/popular`，按 pn 分页。 */
class BiliPopularRepository(private val api: BiliBackend) : PopularRepository {
    override suspend fun page(page: Int): Outcome<PopularPage> = biliOutcome { api.popular(page) }
}
