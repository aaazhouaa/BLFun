package app.islet.client.ui
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.islet.client.core.model.comment.CommentItem
import com.aritxonly.teak.common.navigation.TeakMorphMenuState

@Composable
internal fun CommentRowFooter(
    item: CommentItem, disliked: Boolean, liked: Boolean, like: Int,
    bounds: CardBoundsHolder, actions: CommentRowActions,
    menuState: TeakMorphMenuState,
    leading: (@Composable () -> Unit)? = null,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 楼中楼的「查看对话」贴在行首（左侧），点赞点踩靠右。
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            Spacer(Modifier.weight(1f))
            // UP 赞过：放在赞图标左侧（主题色，深色模式自动 80% 不透明度）。
            if (item.upLiked) {
                UpActionBadge("UP赞过")
                Spacer(Modifier.width(4.dp))
            }
            // 点赞：删除更多菜单后赞/踩对齐同一水平线，不再各自上/下偏移。
            CommentRowLike(liked, like, actions.onLike)
            Spacer(Modifier.width(18.dp))
            CommentRowDislike(disliked, actions.onDislike)
        }
        // 带「查看对话」的回复行：末梢是 12sp 文字链接，不是 16dp 图标。
        // 行竖直内边距已由 6dp 收到 4dp，这里同步收紧补偿值，保持与普通回复的末梢对齐：
        // 2 + 26 + 4 + 4 = 36dp，与整体收紧后的行距一致。
        if (leading != null) Spacer(Modifier.height(26.dp))
    }
}
