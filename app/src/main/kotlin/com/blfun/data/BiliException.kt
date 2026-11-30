package com.blfun.data

typealias BiliException = com.blfun.infra.bili.BiliException

internal fun apiMessage(code: Int, message: String): String =
    com.blfun.infra.bili.apiMessage(code, message)
