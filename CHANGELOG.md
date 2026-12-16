# Changelog

## 1.1.0

- 代码从 Java 迁移到 Kotlin（功能与包名不变，升级不丢规则）
- 仓库改为多工具布局：`apps/keepon/` 模块 + `scripts/`
- 构建脚本支持模块名参数：`./scripts/build-apk.sh [模块]`
- 版本号改为按模块管理（`apps/keepon/version.properties`）
- 构建链新增 kotlinc 步骤，APK 内置 Kotlin 标准库（约 685 KB）

## 1.0.0

- 按应用设置常亮时长（5/10/15/30/60 分钟、永不）
- 离开规则应用后恢复默认息屏时间
- 规则列表界面：添加、改时长、启停开关、删除
- 前台服务 + 开机自启
- 权限检查与一键跳转（使用情况访问、修改系统设置、通知）
- 无 Gradle 构建脚本（aapt2 + javac + d8 + apksigner）
- 小米 / HyperOS 冻结问题适配说明
