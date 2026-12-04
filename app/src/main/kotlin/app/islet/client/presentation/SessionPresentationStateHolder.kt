package app.islet.client.presentation
import androidx.compose.runtime.*
import app.islet.client.core.application.SessionStateHolder
import app.islet.client.core.application.SessionIdentity
import app.islet.client.core.application.identity
import app.islet.client.core.model.user.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 旧入口的 Compose 投影；写入统一进入 SessionStateHolder。 */
class SessionPresentationStateHolder internal constructor(
    private val controller: SessionStateHolder, scope: CoroutineScope,
) : MutableState<UserProfile?> {
    private data class Projection(val user: UserProfile?, val identity: SessionIdentity, val refreshing: Boolean)
    private fun projection() = controller.state.value.let { Projection(it.user, it.identity, it.refreshing) }
    private var observed by mutableStateOf(projection())
    val identity: SessionIdentity get() = observed.identity
    /** 冷启动/主动刷新资料时为 true；我的页据此显示骨架屏，而不是先闪一下游客卡。 */
    val refreshing: Boolean get() = observed.refreshing
    override var value: UserProfile?
        get() = observed.user
        set(value) { controller.update(value); observed = projection() }
    override fun component1() = value
    override fun component2(): (UserProfile?) -> Unit = { value = it }
    init { scope.launch { controller.state.collect { observed = Projection(it.user, it.identity, it.refreshing) } } }
}
