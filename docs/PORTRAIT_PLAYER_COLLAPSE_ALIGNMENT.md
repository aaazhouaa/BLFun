# 竖屏视频页上滑收缩播放器（对齐 PiliPlus）

> 参考项目：PiliPlus（Flutter，commit 217fb54）。本仓库为 Kotlin/Compose，只借鉴行为与数值。
> 行为决策已与用户确认：收缩固定启用（不恢复设置项）；暂停滚到最小高度时画面保持 16:9 显示；
> 顶栏联动对齐 PiliPlus（悬浮工具栏淡入）；初始高度严格用 PiliPlus 公式。

## 行为对照

| 行为 | PiliPlus | 本仓库实现 |
|---|---|---|
| 触发条件 | 竖屏视频简介/评论页上滑 | `PlayerCollapseMode.INTRO_ONLY` + `isVerticalVideo`（真实宽高比 < 1），`VideoInlineLayout.kt` |
| 初始高度 | `max(longestSide * 0.65, shortestSide)`（view.dart:475） | `resolveInlineVideoHeightDp` 同公式，`VideoInlineLayout.kt:36` |
| 最小高度 | `shortestSide / aspectRatio16x9`（view.dart:474） | `paneLayout.widthDp * 9f / 16f`（竖屏视频分支） |
| 两页共用滚动链 | 是 | collapseConnection 挂在 HorizontalPager 上，nestedScroll 沿父链自动覆盖两页 LazyColumn；此前评论页不生效只因 `collapseMode=OFF` 关闸 |
| 回弹补间 | 200ms | 沿用本仓库 220ms `FastOutSlowIn` |
| 横屏视频 | 不收缩 | `isVerticalVideo=false` 时 collapseEnabled=false；保留暂停+评论页 56dp 工具条旧语义 |
| 竖↔横切换过渡 | `_setVideoHeight` 补间 | expanded 高度 220ms 补间（`animatedAspectHeight`），收起态超界由 `reconcileLayout` 校正 |
| 收起态顶栏 | 状态栏渐变 + 悬浮工具栏淡入 | `VideoCollapseOverlay`：竖屏最小态画面可见，不做遮罩，工具栏从 progress 0.6 起淡入并带黑→透明渐变底；横屏保持遮罩 + 0.85 阈值 |

## 与 PiliPlus 的已知差异

1. PiliPlus 收起到底自动暂停；本仓库沿用既有 auto-pause 管线（收满即暂停，展开自动恢复）。
2. 状态栏背景黑→surface 渐变未做逐像素联动：本仓库状态栏区域在播放器黑块内，最小态仍为播放器顶部，视觉上等效；未新增独立状态栏绘制层。
3. 评论线程（楼中楼）打开时不得误收播放器：沿用 `commentThreadVisible` 判断；线程页滚动经既有 `registerThreadScroll` 端口接入同一收缩。

## 改动清单

- `feature/video/.../detail/VideoInlineLayout.kt`：放开 `isVerticalVideo`（真实宽高比）、`collapseMode=INTRO_ONLY`；PiliPlus 初始高度公式；竖屏最小高度 16:9；expanded 高度切换补间；`hidesPictureOnCollapse` 输出。
- `feature/video/.../VideoCollapseOverlay.kt`：`hidesPicture` 参数区分遮罩/悬浮两种收起态表现；悬浮工具栏渐变底 + 0.6 淡入阈值。
- `feature/video/.../detail/VideoDetailLayout.kt`：透传 `hidesPictureOnCollapse`。
- `feature/video/.../player/PlayerHotDanmakuOverlay.kt`：补 `material3.Text` import（修复 HEAD 上已有的编译错误，与本功能无关）。

## 实机验收清单

- 竖屏视频：上滑收缩到 16:9 半窗、下滑展开；简介页与评论页都能触发；收满自动暂停、展开恢复播放。
- 收缩过程跟手，松手中途 220ms 回弹；画面在最小态仍全宽 16:9 显示，顶部悬浮工具栏（播放/返回/回首页）淡入。
- 横屏视频、全屏、画中画、平板分栏（splitPanes）行为不变。
- 暂停 + 评论页：横屏视频仍收至 56dp 工具条（旧语义）；竖屏视频最小态为 16:9 画面。
- 播放列表连播竖↔横切换：播放器高度 220ms 平滑过渡，无闪变。
- 评论楼中楼打开后其列表滚动不影响播放器高度（经 thread scroll 端口的行为回归）。
- 首页渐进模糊（TrackTeakPageScroll，仅 page 0）顶栏联动正常。

## 验证记录

- `:core:domain:test`（含 `VideoCollapsePolicyTest` 6 用例）全绿；`:feature:video` / `:app` 编译通过。
