# kotlin-tools

个人 Android 小工具集（Kotlin）。当前包含一个工具：**常亮规则 KeepOn**
（模块 `apps/keepon/`，应用 ID `dev.yet.keepon`）。

多模块布局，后续工具按 `apps/<name>/` 平级新增，脚本通过模块名参数复用。

---

## 常亮规则 KeepOn

按应用自动延长屏幕常亮时间的小工具，专为 MIUI / HyperOS 的冻结策略做了适配说明。

Android 系统没有「只让某个 App 常亮」的开关，第三方应用也不能给别人的窗口加 `FLAG_KEEP_SCREEN_ON`。
本项目的做法是：**监听当前前台应用，动态切换全局息屏时间**——进入规则应用时延长，离开后恢复默认。

## 功能

- 按应用设置常亮时长：5 / 10 / 15 / 30 分钟、1 小时、永不
- 离开规则应用后自动恢复默认息屏时间（15 秒 ~ 5 分钟可调）
- 每条规则独立开关，时长可就地展开修改
- 前台服务常驻 + 开机自启（`BOOT_COMPLETED`）
- 三种快捷入口：桌面长按快捷方式、通知栏暂停/恢复（暂停即停服务并移除通知）、桌面小组件
- 当前状态、最近一次动作与失效原因在首屏就地可见
- 无第三方依赖，APK 约 705 KB（含 Kotlin 标准库）

## 快速开始

环境要求：

- macOS / Linux（构建脚本为 bash）
- JDK 17+（编译 `R.java` 与打包；实测 JDK 23）
- Kotlin 编译器：默认使用 Android Studio 自带的
  `/Applications/Android Studio.app/Contents/plugins/Kotlin/kotlinc`，
  或用 `KOTLIN_HOME` 指向独立安装（如 `brew install kotlin` 后
  `KOTLIN_HOME=/opt/homebrew/opt/kotlin/libexec`）
- Android SDK：`build-tools;35.0.0`、`platforms;android-35`
- 手机：Android 10+（minSdk 29），开启 USB 调试

```bash
# 1. 构建（不需要 Gradle）；默认模块 keepon
./scripts/build-apk.sh

# 2. 安装 + 一次性授权 + 启动
./scripts/install.sh

# 3. 看日志
./scripts/logs.sh
```

也可以直接用 Android Studio 打开仓库根目录，Gradle 工程包含 `:apps:keepon` 模块。

`install.sh` 会执行：

| 操作 | 说明 |
| --- | --- |
| `appops set ... GET_USAGE_STATS allow` | 读取前台应用（使用情况访问） |
| `appops set ... WRITE_SETTINGS allow` | 修改系统息屏时间 |
| `pm grant ... POST_NOTIFICATIONS` | 前台服务通知（Android 13+） |
| `dumpsys deviceidle whitelist +pkg` | 加入 Doze 白名单 |

## 小米 / 澎湃 OS 必做设置

小米的后台管理会绕过前台服务直接冻结应用（实测：回到桌面约 3 秒后进入 `hibernation`，服务线程停止）。
安装后务必在手机上设置：

```
设置 → 应用设置 → 应用管理 → 常亮规则
  · 省电策略 → 无限制
  · 自启动   → 允许
```

设置完成后可以用下面的命令确认（期望看到 `state=inactive`，而不是 `hibernation`）：

```bash
adb shell 'cmd smartpower appstate | grep -A2 "dev.yet.keepon("'
```

## 使用

1. 打开应用，状态灯下方的「最近」一行会显示最近一次动作或出错原因
2. 点「添加应用」，搜索或选择目标应用（如「咕噜口语」）
3. 点击规则行就地展开时长选项；右侧开关可临时停用
4. 点「离开后恢复」修改默认息屏时间
5. 长按桌面图标可添加「暂停常亮 / 添加应用」快捷方式；通知栏有暂停/恢复按钮；桌面小组件显示当前状态并可一键启停

## 目录结构

```
kotlin-tools/
├── apps/
│   └── keepon/                        # 模块：常亮规则
│       ├── build.gradle.kts
│       ├── version.properties         # 模块版本号唯一来源
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── kotlin/dev/yet/keepon/
│           │   ├── MainActivity.kt    # 界面：暖光首屏、规则列表、应用选择、权限引导
│           │   ├── RuleStore.kt       # SharedPreferences + JSON 规则存储
│           │   ├── WatchService.kt    # 前台服务：轮询前台应用并切换超时
│           │   ├── ActionReceiver.kt  # 通知 / 快捷方式 / 小组件动作
│           │   ├── KeepOnWidget.kt    # 桌面小组件
│           │   └── BootReceiver.kt    # 开机 / 应用更新后拉起服务
│           └── res/                   # 图标、小组件布局、主题与颜色
├── scripts/
│   ├── build-apk.sh                   # 无 Gradle 构建（kotlinc + d8）
│   ├── install.sh                     # 安装 + 授权
│   └── logs.sh                        # 查看运行日志
├── docs/ARCHITECTURE.md               # 设计说明与取舍
├── PRODUCT.md                         # 产品事实（impeccable）
├── DESIGN.md                          # 视觉系统：阅览室台灯（impeccable）
├── build.gradle.kts                   # 根工程（插件版本）
├── settings.gradle.kts                # include(":apps:keepon")
└── CHANGELOG.md
```

> `build-apk.sh` 的模块名参数对应 `apps/` 下的目录：
> `./scripts/build-apk.sh keepon`，产物为 `build/keepon.apk`。

## 已知限制

- 屏幕超时是**全局设置**，切换瞬间可能有 1~2 秒的空窗
- 分屏 / 小窗场景下以主焦点应用为准
- 如果用户或其他工具同时改息屏时间，会互相覆盖
- 应用被系统冻结时监听会停止，因此必须有小米白名单（见上）
- 长期「永不」有 OLED 烧屏与耗电风险，建议按需使用

## 故障排查

| 现象 | 处理 |
| --- | --- |
| 规则不生效 | 顶部权限行是否全 ✓；`./scripts/logs.sh` 看是否有 `apply` 日志 |
| 返回桌面后超时没恢复 | 检查「省电策略」是否为无限制；确认服务在跑 |
| 安装报 `INSTALL_FAILED_USER_RESTRICTED` | 先解锁手机再安装；确认开发者选项里「USB 安装」已允许 |
| 构建报找不到 kotlinc | 安装 Android Studio，或 `KOTLIN_HOME=<kotlin 安装目录>` |
| 重启后不生效 | 确认「自启动」已允许；打开一次应用即可拉起服务 |

## 版本

- 仓库内各工具独立版本号：`apps/keepon/version.properties`
- 变更记录见 [CHANGELOG.md](CHANGELOG.md)
