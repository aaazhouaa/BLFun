package app.islet.client.infra.bili

import app.islet.client.core.domain.QrLoginRepository
import app.islet.client.core.domain.QrLoginResult
import app.islet.client.core.model.user.QrLogin
import app.islet.client.core.model.user.QrPoll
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
