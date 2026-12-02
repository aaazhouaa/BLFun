package com.blfun.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableStateOf

/** 页面瞬时控制；真实播放、请求和互动状态仍由各应用层容器发布。 */
class VideoDetailUiStateHolder(
    /** 简介列表滚动位置：小窗会整块卸载 pager，状态必须挂在页面这一层才活得过卸载。 */
    val introScroll: LazyListState,
    /** 评论列表滚动位置，同上。 */
    val commentScroll: LazyListState,
) {
    val fullscreen = mutableStateOf(false)
    val playing = mutableStateOf(true)
    /** 当前视频已播完：收起态工具栏据此区分「重新播放」和「继续播放」。 */
    val ended = mutableStateOf(false)
    val metaReady = mutableStateOf(false)
    val coinSheet = mutableStateOf(false)
    val favSheet = mutableStateOf(false)
    /** 收藏面板里的「新建收藏夹」对话框。 */
    val favCreateSheet = mutableStateOf(false)
    /** 互动栏「下载」弹出的缓存画质面板。 */
    val cacheSheet = mutableStateOf(false)
}
