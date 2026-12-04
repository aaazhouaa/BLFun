package app.islet.client.core.domain

import app.islet.client.core.common.Outcome
import app.islet.client.core.model.user.AccountMyInfo
import app.islet.client.core.model.user.ProfileField
import app.islet.client.core.model.user.QrLogin
import app.islet.client.core.model.user.QrPoll
import app.islet.client.core.model.user.UserProfile

/** 未登录是成功的 null；接口失败使用 Failure，协程取消继续向上传播。 */
interface AccountRepository {
    suspend fun profile(): Outcome<UserProfile?>
    suspend fun generateQr(): Outcome<QrLogin>
    suspend fun pollQr(key: String): Outcome<QrPoll>
    fun logout()

    /** 编辑资料页读取的账号原始资料（带 coins / birthday / sex）。 */
    suspend fun myInfo(): Outcome<AccountMyInfo>
    /** 修改单项资料（昵称/签名/性别/生日）；成功返回最新资料。 */
    suspend fun updateProfile(field: ProfileField, value: String): Outcome<AccountMyInfo>
    /** 上传并替换头像；success 为 true 时 [url] 是新头像地址。 */
    suspend fun updateAvatar(uri: String): Outcome<String>
}

/** 即时登录凭据判断；资料尚未加载时也不能等同于未登录。 */
fun interface LoginStatus { fun isLoggedIn(): Boolean }
