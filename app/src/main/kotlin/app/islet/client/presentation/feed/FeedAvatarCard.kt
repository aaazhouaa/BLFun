package app.islet.client.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.theme.TeakUiStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 把在头像行上横划产生的位移截在这一行里，不再带动上下左右的页面。
 *
 * 头像行是横向 LazyRow，外层依次是纵向动态列表（挂着下拉刷新）和「全部 / 视频 / 番剧」pager。
 * 它一旦进入拖动，纵向分量会在 pre 阶段被下拉刷新收去（列表在顶部时按 0.6 阻尼拉开），
 * 主轴用不掉的横向剩余量则在 post 阶段冒给 pager，把整段分类翻走。两个方向都要拦。
 *
 * 纯纵向拖动不会让 LazyRow 进入拖动，压根不派发这两个阶段，
 * 所以纵向滚动、下拉刷新和 UP 页退出拖拽都不受影响。
 */
internal val FeedAvatarRowGestureIsolation = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput) Offset(0f, available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/**
 * 普通动态页的头像卡片：圆角矩形底 + 横向头像行。
 *
 * 行本体的实现已经抽到 [FeedAvatarRow]：UP 页把它直接当顶栏用（不要卡片底、不要直播头像），
 * 两边共用同一套环、滚动和「更多 UP」分页，不复制第二份。
 */
@Composable
internal fun FeedAvatarCard(
    state: FeedState,
    ring: FeedAvatarRingState,
    modifier: Modifier = Modifier,
    /** UP 之间切换：由页面统一跑「旧页滑出、新页滑入」，不要在卡片里直接 filterTo。 */
    onSelectUp: (Long) -> Unit,
    /** 点「全部动态」退出 UP 模式：页面自己决定淡出，卡片不直接 clearFilter。 */
    onExitUp: () -> Unit,
    /**
     * 环跟随的选中项。UP 模式下它比 [FeedState.filterMid] 更早变化：
     * pager 一开始翻页环就走，数据等停稳再换。
     */
    selectedMid: Long? = state.filterMid,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier.fillMaxWidth()
            .clip(TeakUiStyle.design.cardShape(ContinuousCornerShape(18.dp)))
            .background(colors.surfaceContainer)
            .nestedScroll(FeedAvatarRowGestureIsolation),
    ) {
        FeedAvatarRow(
            state = state,
            ring = ring,
            selectedMid = selectedMid,
            onSelectUp = onSelectUp,
            onExitUp = onExitUp,
            includeLive = true,
            contentPadding = PaddingValues(14.dp),
            // 动态页的环固定在「全部动态」上：点 UP 是直接开新页，环不跟着走。
            ringAnimated = false,
        )
    }
}
