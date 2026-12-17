# 架构说明

## 问题

Android 的息屏时间 `Settings.System.SCREEN_OFF_TIMEOUT` 是**全局**设置。
系统没有「按应用常亮」的原生开关；第三方应用也无法给其他应用的窗口设置
`WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON`（那只对自身窗口有效）。

因此「按应用常亮」只能是：

```
监听前台应用 → 动态写全局 SCREEN_OFF_TIMEOUT → 离开时恢复
```

## 工程结构

仓库按「多工具」布局组织，大家具也共享构建脚本：

- `apps/toolbox/` —— 工具箱模块（Kotlin），一个 APK 内通过 `ToolCatalog` 注册多个工具；当前包含常亮规则，自带 `version.properties`
- `scripts/build-apk.sh [模块]` —— 按模块出包，产物 `build/<模块>.apk`（默认 `toolbox`）
- 同一份代码同时支持 Gradle 与免 Gradle 脚本构建
- 脚本链路：aapt2 → javac（生成 `R.java`）→ kotlinc → d8（连同 kotlin-stdlib）→ zipalign → apksigner

## 组件

```
┌──────────────────────────────┐
│  ToolboxActivity (launcher)   │  首页书架：按类别渲染 ToolCatalog.grouped()
│  · 只渲染有工具的类别          │
│  · 卡片状态来自 RuleStore      │
└──────────────┬───────────────┘
               │ 点击卡片启动 tool.launch(ctx)
               ▼
┌─────────────────┐     读取规则      ┌──────────────────┐
│  KeepOnActivity  │ ───────────────▶ │   RuleStore       │
│  (常亮规则管理 UI)│ ◀─────────────── │  (SharedPreferences│
└────────┬────────┘     写入规则      │   + JSON)          │
         │ start/stop                  └────────┬──────────┘
         ▼                                      │ 读取
┌──────────────────────────────┐                │
│  WatchService (前台服务)       │ ◀──────────────┘
│  · Handler 每 1.2s 轮询        │
│  · UsageStatsManager 取前台包名 │
│  · Settings.System.putInt      │
└────────▲─────────────────────┘
         │ BOOT_COMPLETED / MY_PACKAGE_REPLACED
┌────────┴────────┐
│  BootReceiver    │
└─────────────────┘
```

### 工具箱与工具注册表

`ToolboxActivity` 是 launcher 入口，只负责陈列与跳转；常亮规则是 `KeepOnActivity` 这个普通工具页。
`ToolCatalog.tools` 是编译期注册表：每条 `Tool(id, title, summary, category, iconRes, launch, status, lit)`。
首页按 `ToolCategory.order` 排序并用 `groupBy` 分组，空类别自动隐藏；`status` 返回卡片上的实时短语，
`lit` 决定该短语是否用黄铜色点亮。`Shortcuts` 把桌面长按快捷方式发布在工具箱应用上，目标统一为
`KeepOnActivity`（动作仍由 `ActionReceiver` 处理）。打开工具箱时会在权限齐全且未暂停时补拉一次
`WatchService`，避免被系统回收后必须进入工具页才能恢复。

### 前台应用检测

`UsageStatsManager.queryEvents(begin, now)`，窗口取 `lastPoll - 5s ~ now`，
取最后一个 `ACTIVITY_RESUMED`（`MOVE_TO_FOREGROUND`）事件的包名；
收到 `SCREEN_NON_INTERACTIVE` 时视为无前台应用。

为什么用 `UsageStats` 而不是无障碍服务：

- 只申请 `PACKAGE_USAGE_STATS`，不需要无障碍权限，隐私面更小
- 可用 `adb appops set ... GET_USAGE_STATS allow` 一次性授权
- 代价是 1~2 秒级延迟，对 30 秒的息屏时间足够

### 写入策略

`WatchService.evaluate()`：

1. 计算 `want`：命中启用的规则 → 规则时长（或 `Integer.MAX_VALUE` 表示永不）；
   否则 → 基准时长 `base_timeout`
2. 用 `包名|want|规则名` 生成签名，与上次应用过的签名相同则直接返回（避免每秒写设置）
3. `Settings.System.putInt(...)` 写入，并记录「最近动作」供界面展示

### 基准时长

首次启动时读取系统当前值存入 `base_timeout`，之后在界面上可改（15s~5min）。
**不在服务启动时重新读取**，否则若启动瞬间正处于规则应用内，会把延长后的值误存为基准值。

## 小米适配

实测在 Xiaomi 15 / HyperOS 4 上，即使有前台服务和 Doze 白名单，
应用回到后台约 3 秒就会被 `smartpower` 置为 `hibernation`，Handler 线程停止。

必须把应用加入小米的白名单：

- 省电策略 = 无限制（`noRestrict=true`）
- 自启动 = 允许（`autoStart=true`）

这两项没有公开的 adb 写入接口（`cmd smartpower` 仅支持查询），
因此由 `install.sh` 提示用户在设置中手动完成。

## 已知取舍

| 取舍 | 说明 |
| --- | --- |
| 轮询而非事件推送 | 实现简单、无需无障碍；代价是 1.2s 延迟与少量耗电 |
| 全局设置切换 | 无法做到窗口级隔离，切换瞬间存在空窗 |
| 不持久化守护进程 | 依赖系统前台服务 + 开机广播，被冻结后需白名单 |
| 双构建链 | Gradle 工程给 Android Studio；`scripts/build-apk.sh` 免 Gradle 快速出包（需本机 kotlinc） |
| 内置 Kotlin 标准库 | 无第三方依赖，但 APK 从 ~25 KB 增至 ~685 KB，换来 Kotlin 写法 |

## 扩展方向

- 规则增加条件（充电时 / 时间段 / 指定 Wi-Fi）
- 增加「亮度」「旋转」「勿扰」等动作，向轻量自动化工具演进
- 用无障碍服务替换轮询，换取更低延迟与更强保活
- 新工具优先加进 `ToolCatalog`（新类别加到 `ToolCategory`）；若未来出现独立应用，再按 `apps/<name>/` + `version.properties` 约定平级新增模块，脚本无需改动
