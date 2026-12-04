package app.islet.client.core.common

/**
 * 只吃 ASCII URL 字符：正文里的中文、全角标点即使紧贴链接，也不应该被算进链接里。
 * 之前用「非空白」判定，`https://b23.tv/xxx这是一段说明` 会整段变成链接。
 */
val UrlPattern = Regex("https?://[A-Za-z0-9\\-._~:/?#\\[\\]@!\\$&'()*+,;=%]+")

private val UrlTrailing = charArrayOf(
    '.', ',', ';', ':', '!', '?', ')', ']', '}', '@',
    '，', '。', '！', '？', '、', '；', '：', '）', '】', '」', '』',
)

fun trimUrlTrailing(raw: String): String {
    var end = raw.length
    while (end > 0 && raw[end - 1] in UrlTrailing) end--
    return raw.substring(0, end)
}
