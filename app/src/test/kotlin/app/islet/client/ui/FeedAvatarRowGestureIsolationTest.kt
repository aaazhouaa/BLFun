package app.islet.client.ui
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 头像行的手势隔离规则：在头像行上横划时，纵向分量和用不掉的横向剩余量都留在行内，
 * 不再冒给外层「全部 / 视频 / 番剧」pager 和纵向动态列表。
 */
class FeedAvatarRowGestureIsolationTest {
    private val isolation = FeedAvatarRowGestureIsolation

    @Test
    fun diagonalDragLosesItsVerticalComponentButKeepsTheHorizontalOne() {
        // 横划里的纵向分量原本被下拉刷新按阻尼收去，整页跟着上下动。
        assertEquals(
            Offset(0f, 26f),
            isolation.onPreScroll(Offset(-40f, 26f), NestedScrollSource.UserInput),
        )
    }

    @Test
    fun leftoverAfterTheRowScrollsDoesNotReachThePager() {
        // LazyRow 滑到头以后剩下的横向位移，原本会让分段栏整段翻走。
        val leftover = Offset(-60f, 0f)
        assertEquals(leftover, isolation.onPostScroll(Offset(12f, 0f), leftover, NestedScrollSource.UserInput))
    }

    @Test
    fun leftoverFlingStopsAtTheRow() = runBlocking {
        assertEquals(
            Velocity(1800f, 900f),
            isolation.onPostFling(Velocity(200f, 100f), Velocity(1800f, 900f)),
        )
    }

    @Test
    fun animationsAreNotSwallowedInThePrePhase() = runBlocking {
        // 环把头像滚进视口走的是 SideEffect，pre 阶段拦它会让环对不上位置。
        assertEquals(
            Offset.Zero,
            isolation.onPreScroll(Offset(-40f, 26f), NestedScrollSource.SideEffect),
        )
        assertEquals(Velocity.Zero, isolation.onPreFling(Velocity(1200f, 0f)))
    }
}
