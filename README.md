# Islet（轻屿）

<p align="center">
  <img src="docs/icon.png" width="260" alt="Islet">
</p>

Islet 是 [bdFun](https://github.com/QxTeak/bdFun) 的第三方哔哩哔哩 Android 客户端，由本项目前身 [BLFun](https://github.com/aaazhouaa/BLFun) 延续而来，个人自用版本，使用 Kotlin + Jetpack Compose 编写，界面采用 HyperOS 4 风格。

> **项目地址**：[aaazhouaa/Islet](https://github.com/aaazhouaa/Islet)
>
> **上游项目**：[bdFun](https://github.com/QxTeak/bdFun) · 作者 [@QxTeak](https://github.com/QxTeak)
>
> **前身**：[BLFun](https://github.com/aaazhouaa/BLFun) · 作者 [@aaazhouaa](https://github.com/aaazhouaa)
>
> 本项目是个人二次开发版本，与上游作者、与哔哩哔哩（上海宽娱数码科技有限公司）及其关联方均无隶属、授权或合作关系。仅用于学习、研究与技术交流，不提供、不包含、不传播任何破解内容、付费内容绕过机制或会员权益破解功能。

## 界面预览

<p align="center">
  <img src="docs/preview/shot-1.jpg" height="340" alt="首页">
  <img src="docs/preview/shot-2.jpg" height="340" alt="视频详情">
</p>
<p align="center">
  <img src="docs/preview/shot-3.jpg" height="340" alt="评论区">
  <img src="docs/preview/shot-4.jpg" height="340" alt="合集订阅">
  <img src="docs/preview/shot-5.jpg" height="340" alt="自定义主题色">
</p>

## 安装

系统要求：Android 13+（minSdk 33）。

## 构建

环境：

- JDK 21
- Android SDK Platform 37 / Build Tools 37.0.0
- Gradle Wrapper（仓库自带）

```bash
# Linux / macOS
./gradlew :app:assembleDebug

# Windows
gradlew.bat :app:assembleDebug
```

Release：

```bash
./gradlew :app:assembleRelease
```

如果本机没有配置 Android SDK，请在项目根目录创建 `local.properties`：

```properties
sdk.dir=/path/to/Android/Sdk
```

Miuix 使用本地源码快照构建（Apache-2.0）。放在 `../miuix-src/miuix-bc1024d78a154f5167efff262ae5ed66264c481e`，或用环境变量 `MIUIX_SOURCE` 指定；也可运行 `python3 tools/setup-miuix.py` 准备 `.local/` 下的固定快照。快照对应 AGP 9.5.3 / Kotlin 2.4.21 / Compose 1.13.0-rc01，composite build 不能混用不同 AGP 版本。

核心边界验证：`python3 tools/check-layering.py`，或运行 Gradle `checkLayering`。

## 项目结构

```text
app/              主应用（包名 app.islet.client）
TeakUI/           Compose 页面效果组件库
danmaku-engine/   基于 BiliPai / bytedance DanmakuRenderEngine 的弹幕渲染模块
core/ infra/ feature/   分层模块
```

TeakUI 是为方便开发抽出的 Compose UI 组件库，统一收敛页面骨架、玻璃材质、顶部组件与动效。`danmaku-engine` 负责弹幕解析、轨道计算和绘制，保留上游 Apache-2.0 版权与许可说明。更多规范见 `TeakUI/docs/PAGE_CHROME_SPEC.md`，第三方来源清单见 `TeakUI/docs/PROVENANCE.md`。

## 致谢

Islet 的绝大部分实现来自上游 [bdFun](https://github.com/QxTeak/bdFun) 与本项目前身 [BLFun](https://github.com/aaazhouaa/BLFun) 的作者与贡献者，并使用了 / 参考了以下项目，感谢作者和社区的工作：

- [Hyper-PiliPlus](https://github.com/AritxOnly/Hyper-PiliPlus)（[@AritxOnly](https://github.com/AritxOnly)，fork [@Mutx163](https://github.com/Mutx163)）：玻璃材质、折射、阴影、底栏弹簧、ProgressiveTopBar 等
- [HyperIsland](https://github.com/1812z/HyperIsland)（[@1812z](https://github.com/1812z)）：渐进模糊参数观感参考，关于页背景移植
- [PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus)（[@bggRGjQaUbCoE](https://github.com/bggRGjQaUbCoE)）：功能与交互参考，投币界面实现
- [Miuix](https://github.com/compose-miuix-ui/miuix)（[@compose-miuix-ui](https://github.com/compose-miuix-ui)）：Compose UI / 玻璃 blur 依赖
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（[@Kyant0](https://github.com/Kyant0)，Apache-2.0）：柔光玻璃组件使用了其中部分渲染管线能力，包括折射着色器的圆形透镜轮廓与圆角矩形 SDF 思路
- [Shapes](https://github.com/Kyant0/Shapes)（[@Kyant0](https://github.com/Kyant0)，Apache-2.0）：使用 `Capsule()` 胶囊形状，用于玻璃表面、导航栏、Tab 指示器等
- [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect)（[@SocialSisterYi](https://github.com/SocialSisterYi)）：哔哩哔哩接口资料
- [BiliPai](https://github.com/jay3-yy/BiliPai) / [bytedance DanmakuRenderEngine](https://github.com/bytedance/DanmakuRenderEngine)：弹幕实现移植，视频收起功能移植，功能与交互参考
- [FodFluidRipple](https://github.com/Leaf-lsgtky)（[@Leaf-lsgtky](https://github.com/Leaf-lsgtky)）：水波纹动画
- [Guiyuan](https://github.com/CHS-Haple/Guiyuan)（[@CHS-Haple](https://github.com/CHS-Haple)）：开始页移植
- [bilibili-dafeiyu-blocker](https://github.com/ybyz2/bilibili-dafeiyu-blocker)（[@ybyz2](https://github.com/ybyz2)，MIT）：评论区 AI 人格账号「大肥鱼」的识别与屏蔽实现
- [Telegram Android](https://github.com/TelegramMessenger/Telegram-Android)（[@TelegramMessenger](https://github.com/TelegramMessenger)）：图片查看器移植
- HyperOS 4：一镜到底动效
- AndroidX / Jetpack Compose、Media3 / ExoPlayer、OkHttp、Coil、Kotlin / kotlinx.coroutines、ZXing

## 许可证

本项目沿用上游，以 **GNU General Public License v3.0** 发布，完整文本见 [LICENSE](LICENSE)。

Copyright (C) 2026 BLFun contributors
Copyright (C) 2026 Islet contributors

你可以自由使用、修改、再分发，但需要：

1. 保留 `LICENSE`、`THIRD_PARTY_NOTICES.md`、`TeakUI/docs/PROVENANCE.md`；
2. 对外分发修改版时，按 GPL-3.0 提供对应完整源码；
3. 不额外添加与 GPL-3.0 冲突的限制。

第三方依赖与许可说明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 免责声明

- 本项目按“现状”提供，不对稳定性、可用性、安全性作任何保证。
- 所有视频、音频、图片、弹幕等内容版权归哔哩哔哩及相应权利人所有，本项目不主张任何内容权利。
- 因官方接口变更、策略调整或不可抗力导致的功能失效或损失，开发者不承担责任。
- 使用本项目即表示你已阅读并同意完整的使用须知；如不同意，请停止使用并删除本项目。
