package app.islet.client.data
typealias BiliException = app.islet.client.infra.bili.BiliException

internal fun apiMessage(code: Int, message: String): String =
    app.islet.client.infra.bili.apiMessage(code, message)
