# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

- 主用户：开发者本人，每天用「咕噜口语」练口语，希望练习期间屏幕不熄，退出后恢复正常。
- 开源/发布后的用户：中文 Android 用户，在刷题、看网课、跟读、看菜谱等场景里需要单个应用长时间亮屏；多数人没有 root，愿意通过 ADB 或侧载安装工具。
- 他们通常在「已经装了目标应用、准备开始使用」的时刻第一次打开本工具，需要尽快弄明白权限怎么给、规则加没加对、现在生效没有。

## Product Purpose

按应用控制屏幕常亮：指定应用在前台时延长息屏时间，离开后恢复用户原本的设置。
成功 = 目标应用使用期间不熄屏；离开后系统设置回到原样；用户随时能看懂当前是否生效、为什么没生效。

## Positioning

Android 没有「按应用常亮」的 API，第三方应用也不能给别人的窗口加 `FLAG_KEEP_SCREEN_ON`。
本工具的做法是监听前台应用并动态切换全局 `SCREEN_OFF_TIMEOUT`，因此换来了三个别人不容易同时做到的点：

- 无需 root，权限面小（使用情况访问 + 修改系统设置），可 ADB 一次性授权
- 零第三方依赖、可审计、APK 小
- 对 MIUI / HyperOS 的后台冻结做了明确适配与自查路径

## Operating Context

- 目标设备以小米 / 澎湃 OS 为主，`smartpower` 会在退到后台数秒后冻结应用，必须「省电策略=无限制 + 自启动=允许」。
- 安装方式：ADB 侧载或直接安装 APK；权限可通过 `adb appops` 预授权。
- 屏幕超时是全局设置，切换瞬间存在空窗；分屏/小窗以主焦点应用为准。
- 用户会同时使用其它改息屏时间或亮度的工具，可能互相覆盖。

## Capabilities and Constraints

- Android 10+（minSdk 29），Kotlin + 平台 View，零 AndroidX/Material 依赖；UI 以手写 View 实现 Material 观感。
- 前台服务 + 开机/更新广播；`UsageStatsManager` 轮询（约 1.2s）；写 `Settings.System.SCREEN_OFF_TIMEOUT`。
- 规则集：按包名配置时长（5/10/15/30/60 分钟、永不），可单条启停、删除；离开后恢复基准时长（15s~5min）。
- 快捷入口（本轮新增）：桌面长按快捷方式、通知栏启停按钮、桌面小组件。
- 后台设置引导对所有机型展示，文案按品牌（小米 / 其它）适配。
- 界面仅中文；代码与文档关键处可带英文。
- 不允许引入第三方库或联网能力。

## Brand Commitments

- 名称「常亮规则」，应用 ID `dev.yet.keepon`，包内一致性优先于改名。
- 中文界面，语气直接、给结论，不用营销词。

## Evidence on Hand

- 真机验证（Xiaomi 15 / HyperOS 4）：进入 `com.huoideas.speakguru` 后 `screen_off_timeout=1800000`，回桌面恢复 `30000`。
- MIUI 冻结自查命令与 `state=inactive` 期望值，来自实测。
- 无用户研究、无品牌视觉资产、无截图素材；界面视觉需从零建立。

## Product Principles

1. 状态永远可见：当前是否生效、最近一次动作、失效原因，一眼可查。
2. 出错要能自查：权限、后台冻结、规则冲突都有就地说明和修复入口。
3. 不打扰：常驻通知安静、低优先级，不做多余提醒。
4. 边界诚实：全局设置切换的副作用、分屏限制、OLED 烧屏风险要写清楚。
5. 零依赖可审计：不引入第三方库，构建链简单可复现。

## Accessibility & Inclusion

- 遵循 Material 触摸目标（48dp 最小）与系统字体缩放；不写死字号。
- 支持系统深色模式；颜色不单独承载状态（配合文字/图标）。
