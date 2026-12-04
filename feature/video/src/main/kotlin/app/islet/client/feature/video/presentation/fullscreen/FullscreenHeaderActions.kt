package app.islet.client.feature.video.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons

/*
 * 全屏顶栏右上角的两组按钮：
 * 互动（点赞 / 评论 / 收藏 / 分享）受「全屏显示互动按钮」控制，
 * 快捷（小窗播放 / 听视频 / 稍后再看 / 投屏）受「全屏显示快捷按钮」控制。
 *
 * 两组都开时按列对齐——点赞下方是小窗播放、评论下方是听视频、
 * 收藏下方是稍后再看、分享下方是投屏；只开其中一组时那组独占互动行。
 * 「更多」恒定显示：它是画面尺寸、色觉辅助等设置面板的唯一入口（issue #154）。
 */

/** 每个图标的触点盒：互动、快捷、「更多」统一 30dp，图标统一 22dp。 */
private val SlotSize = TopBarSlotSize

/**
 * 顶栏首行的行高。图标槽位只有 30dp，这里给到 46dp 让首行与返回按钮、
 * 标题在同一垂直中线上；第二行从这个高度之后开始，不会把左侧拉下去。
 */
internal val TopBarRowHeight = 46.dp

/** 列间距：上下两行共用一份，快捷项才能与互动项逐列对齐。 */
private val ActionGap = 16.dp

/** 两行之间的间隙。 */
private val RowGap = 4.dp

/**
 * 顶栏两组按钮的排布决策。抽成纯函数是因为两行对齐、只开一组时占位
 * 这些规则容易在调整间距时被改坏，单测只盯行为，不碰尺寸常量。
 */
internal data class HeaderActionLayout(
    val showInteractionRow: Boolean,
    val showQuickRow: Boolean,
    /** 快捷行是否单独占一行（两组都开时才是）。 */
    val quickRowIsSeparate: Boolean,
) {
    val rowCount: Int get() = if (quickRowIsSeparate) 2 else 1
}

internal fun resolveHeaderActionLayout(showActions: Boolean, showQuickActions: Boolean) = HeaderActionLayout(
    showInteractionRow = showActions,
    showQuickRow = showQuickActions,
    quickRowIsSeparate = showActions && showQuickActions,
)

/** 快捷图标在顶栏隐藏后没有任何其它入口，只能靠「更多」面板兜底。 */
internal fun quickActionsNeedMorePanelFallback(showQuickActions: Boolean) = !showQuickActions

@Composable
internal fun FullscreenHeaderActions(
    info: FullscreenPlayerInfo, actions: FullscreenActions,
    onPanelChanged: (FullscreenPanel) -> Unit, appearance: FullscreenAppearance,
) {
    val layout = resolveHeaderActionLayout(appearance.showActions, appearance.showQuickActions)
    // 与半屏、旧「更多」面板一致：进听视频时顺便打开后台播放。两行都用同一个回调。
    val startAudioMode = {
        actions.onBackgroundPlayChanged(true)
        actions.onAudioOnlyChanged(true)
    }
    Column(horizontalAlignment = Alignment.Start) {
        // 首行固定行高，与返回按钮/标题同中线；只开一组时也走这一行。
        Row(
            modifier = Modifier.height(TopBarRowHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (layout.showInteractionRow) {
                likeAction(info, actions, appearance)
                Spacer(Modifier.width(ActionGap))
                commentAction(actions, appearance)
                Spacer(Modifier.width(ActionGap))
                favoriteAction(info, actions, onPanelChanged, appearance)
                Spacer(Modifier.width(ActionGap))
                shareAction(actions, appearance)
                Spacer(Modifier.width(ActionGap))
            } else if (layout.showQuickRow) {
                QuickActionsRow(actions, startAudioMode)
                Spacer(Modifier.width(ActionGap))
            }
            MoreActionSlot { onPanelChanged(FullscreenPanel.More) }
        }
        // 两组同时开启：快捷项逐列落到对应互动项正下方。
        if (layout.quickRowIsSeparate) {
            Spacer(Modifier.height(RowGap))
            Row(
                modifier = Modifier.height(TopBarRowHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) { QuickActionsRow(actions, startAudioMode) }
        }
    }
}

/** 小窗播放 / 听视频 / 稍后再看 / 投屏，列间距与互动行一致。 */
@Composable
private fun QuickActionsRow(actions: FullscreenActions, startAudioMode: () -> Unit) {
    QuickActionSlot(label = "小窗播放", onClick = actions.onPictureInPicture) { PipGlyph() }
    Spacer(Modifier.width(ActionGap))
    QuickActionSlot(label = "听视频", onClick = startAudioMode) { HeadphoneGlyph() }
    Spacer(Modifier.width(ActionGap))
    QuickActionSlot(label = "稍后再看", onClick = actions.onAddWatchLater) { WatchLaterGlyph() }
    Spacer(Modifier.width(ActionGap))
    QuickActionSlot(label = "投屏", onClick = actions.onCast) { CastGlyph() }
}

@Composable
private fun likeAction(info: FullscreenPlayerInfo, actions: FullscreenActions, appearance: FullscreenAppearance) {
    TopBarIconAction(
        icon = appearance.icons.like(info.liked),
        active = info.liked,
        accentColor = appearance.accentColor,
        onClick = actions.onLike,
    )
}

@Composable
private fun commentAction(actions: FullscreenActions, appearance: FullscreenAppearance) {
    TopBarIconAction(icon = appearance.icons.comment, onClick = actions.onComment)
}

@Composable
private fun favoriteAction(
    info: FullscreenPlayerInfo, actions: FullscreenActions,
    onPanelChanged: (FullscreenPanel) -> Unit, appearance: FullscreenAppearance,
) {
    TopBarIconAction(
        icon = appearance.icons.favorite,
        active = info.favorited,
        accentColor = appearance.accentColor,
        onClick = {
            onPanelChanged(FullscreenPanel.Favorite)
            actions.onRequestFavorites()
        },
    )
}

@Composable
private fun shareAction(actions: FullscreenActions, appearance: FullscreenAppearance) {
    TopBarIconAction(icon = appearance.icons.share, onClick = actions.onShare)
}

/** 「更多」：图标、触点盒与其余项完全一致。 */
@Composable
private fun MoreActionSlot(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(SlotSize)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics { contentDescription = "更多" },
        contentAlignment = Alignment.Center,
    ) { MoreGlyph() }
}

/** 快捷图标按钮：不画底、不写字，label 只作无障碍描述，避免比互动项更抢眼。 */
@Composable
private fun QuickActionSlot(label: String, onClick: () -> Unit, glyph: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(SlotSize)
            .clip(CircleShape)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

/** 稍后再看：与另外三个快捷项同为 22dp 的线条图标。 */
@Composable
internal fun WatchLaterGlyph(tint: Color = Color.White) {
    AppGlyph(LucideIcons.Clock, tint, size = 22.dp)
}
