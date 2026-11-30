package com.blfun.infra.bili

import com.blfun.core.domain.QrLoginRepository
import com.blfun.core.domain.QrLoginResult
import com.blfun.core.model.user.QrLogin
import com.blfun.core.model.user.QrPoll
import kotlinx.coroutines.CancellationException

class BiliQrLoginRepository(private val create: suspend () -> QrLogin, private val query: suspend (String) -> QrPoll) : QrLoginRepository {
    override suspend fun generate() = qrResult { create() }
    override suspend fun poll(key: String) = qrResult { query(key) }
}
private suspend fun <T> qrResult(block: suspend () -> T): QrLoginResult<T> = try {
    QrLoginResult.Success(block())
} catch (cancel: CancellationException) {
    throw cancel
} catch (failure: Exception) {
    QrLoginResult.Failure(failure.message)
}
