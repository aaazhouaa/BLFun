# Android 分层启动图标

启动入口与 roundIcon 共用 `mipmap/ic_launcher`；API 26+ 使用 adaptive-icon，背景为纯白不透明位图，前景为手绘电视的透明 PNG。圆角与图层运动由桌面实现，资源里不预制任何圆角或阴影。

所有品牌资产由 `python3 tools/generate-brand-assets.py` 从 `tools/icon-assets/brand-mark-source.png`（用户提供的手绘原图，2048×2048 RGB）生成，可复现。

抠图方式：原图是白纸底合成位图，没有 alpha。脚本按「近白纸底（min 通道 ≥240 且 B−R ≤6）+ 四角 floodfill」求出图形外部并置全透明；紧贴外部的抗锯齿像素按蓝度（B−R）线性估 alpha，再做去白底反预乘，避免贴到深色背景时出现白边。图形内部的白屏幕与地面涂鸦之间的空隙都在外轮廓之内，保留为不透明，不被误当背景挖掉。

自适应图标：1080px 前景对应 108dp，图形按 600px（60dp）等比缩放居中，完整落在中央 72dp 安全圆内，圆角矩形、圆形、Squircle、水滴四种常见遮罩下天线球、两只脚与地面涂鸦都不被裁切。不提供 monochrome 层。

旧密度回退图标：`mipmap-*/ic_launcher.png` 为白底圆角方块（圆角半径 22%）内嵌同一图形，尺寸 48/72/96/144/192。同一 192px 图也用作 `tools/icon-assets/legacy-launcher-192.png` 与 `docs/settings-organizer/assets/app.png`。

预览：`docs/adaptive-icon-preview.png` 由同一脚本生成，是四种静态遮罩的对照图。改装机后仍需检查桌面图标、长按拖动与启动动画；不同桌面的运动效果不同。
