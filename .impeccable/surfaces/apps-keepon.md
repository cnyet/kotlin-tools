---
version: 1
slug: "apps-keepon"
primary_target: "apps/keepon"
related_targets: []
---

## Direction contract

THESIS: 屏幕是一张夜间阅览桌——规则列在毡面上，生效的那条被一盏台灯照着。拒绝浅色设置卡片网格：用「光」而不是色块表达此刻归谁常亮。

OWN-WORLD: 深绿羊毛毡 #1E3A32 作底，米白纸 #F6F0E3 作前景，黄铜 #F2B45C 作细线与灯光，暗处文字 #B7C3B8。标题用系统衬线、正文系统无衬线，sp 字号 role（46 / 22 / 14 / 11），1dp 发丝线与紧凑列表密度；控件保持平台 Switch/Button/EditText 语义，不发明新控件。

STORY: 打开先看见「正在留灯」与当前应用时长；一眼确认权限和后台状态；点击规则就地改时长；点添加按钮从真实应用列表选目标；应用退到后台时光收回、恢复基准。状态与出错原因都必须就地可读，不藏在文档里。

FIRST VIEWPORT: 顶部标题「正在留灯」与琥珀指示灯状态行；一张暖光卡片承载当前应用名、包名与 30:00 大数字；其下四条规则（真实应用图标、时长、Switch），生效行被径向暖光罩住；底部固定「离开后恢复 30 秒」与琥珀「＋ 添加应用」。签名动作：那束光随前台应用切换在行间移动（约 200ms，尊重移除动画）。

FORM: 原生 Android 单屏 + 行内展开的时长选择 + 应用选择底部页 + 通知/桌面快捷方式/小组件三种入口；候选 1/7（阅览室台灯，IMPECCABLE'S PICK）；seed: 9e63f08558b88a91。

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
