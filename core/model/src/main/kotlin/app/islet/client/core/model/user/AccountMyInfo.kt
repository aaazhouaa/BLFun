package app.islet.client.core.model.user

/**
 * 「编辑资料」页读取的账号原始资料（B 站 HD 端 `/x/v2/account/myinfo`）。
 *
 * 与只读的 [UserProfile] 区别：这里带 coins / birthday / sex 这些只有编辑资料才用到的可写字段。
 */
data class AccountMyInfo(
    val mid: Long = 0L,
    val name: String = "",
    val sign: String = "",
    val face: String = "",
    val coins: Double = 0.0,
    val birthday: String = "",
    /** 0 保密 / 1 男 / 2 女。 */
    val sex: Int = 0,
)

/** 可修改的资料项，决定提交到哪个 update 接口、用哪个字段。 */
enum class ProfileField { Uname, Sign, Sex, Birthday }
