# KK Calendar

一款极致纯净、清秀留白、零广告的原生 Android 万年历应用（公历 / 农历 / 二十四节气 / 法定放假与调休 / 老黄历 / 农历生日闹钟 / 桌面小组件）。

![Android](https://img.shields.io/badge/Android-8.0%2B-6D8276?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=flat-square)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square)
![APK Size](https://img.shields.io/badge/Release%20APK-~2.3%20MB-B57367?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-557D82?style=flat-square)

> **设计初心**：告别动辄 90+ MB、塞满十余家广告 SDK、算命/直播/资讯流与数十项越界权限的商业万年历，把日历还原成一张清秀、安静、随时翻阅的现代纸本历书。

---

## 视觉预览

| 莫兰迪 · 鼠尾草（默认亮/暗双模式设计） | 真机实拍（Pixel 7 Pro 暗夜模式） |
| :---: | :---: |
| ![莫兰迪亮暗对比](docs/preview_morandi.png) | <img src="docs/screenshot_dark.png" width="260" alt="真机实拍" /> |

---

## 核心特性

### 1. 纯净克制 · 离线优先
- **0 广告、0 统计埋点、0 推送 SDK、0 后台保活、0 账号登录**。
- Release 安装包仅 **~2.3 MB**（1 个 DEX，对比常见商业万年历 90 MB+ 瘦身 **97%+**）。
- 所有公历、农历、闰月、二十四节气、物候、传统节日与老黄历均由本地算法毫秒级离线计算。

### 2. 日历主屏与东方留白美学
- **原研哉 · 素白极简 × Google Material 3 高对比度暗夜**：
  - 亮色模式采用素白纸本留白（`#FAFAFA` / `#FFFFFF` / 朱砂点缀 `#B84A3E`）；
  - 暗夜模式遵循 Google Material 3 高对比度层级（`#161615` / `#232321` / `#2F2F2C` 阶梯表面 + `#F5F5F0` / `#C2C2BC` >7:1 易读文字）；
  - Android 12+ 默认开启 **Material You 跟随壁纸配色**，主界面、闹钟页与桌面小组件（4×4 / 4×2）随壁纸主色自动切换；设置页提供「跟随壁纸配色」开关，关闭即恢复原研哉素白 / 黑纸配色；
  - 设置页提供简洁的外观模式切换：**跟随系统 / 素白浅色 / 黑纸暗夜**。
- **Google 自适应矢量图标**：纯 XML 矢量绘制，遵循 Material 3 安全区规范并支持 Android 13+ 主题单色图标。
- **1901–2100 年丝滑月视图 / 周视图**：`HorizontalPager` + LRU 月网格缓存，支持公历 / 农历双模式快速跳转（含闰月）、一键「今」回今天、可选周数与周一/周日起始。
- **简洁清晰标记**：柔和圆形选日、右上角清秀「休 / 班」微标、节日/节气区分着色、底部提醒圆点联动。

### 3. 法定放假、自动同步与拼假攻略
- **三层永不过期放假机制**：
  1. **出厂内置兜底**：内置 2024–2027 年国务院办公厅放假调休基准 JSON，首次安装无网即用；
  2. **后台静默更新**：基于开源 [NateScarlet/holiday-cn](https://github.com/NateScarlet/holiday-cn)（`cdn.jsdelivr.net` / `fastly.jsdelivr.net` / GitHub Raw 三线路容灾），通过 `WorkManager` 每 7 天低频拉取最新年度 JSON（~4 KB），可在设置中一键关闭为纯离线模式；
  3. **手动微调休/班**：支持为任意日期标注自定义「休 / 班 / 清除标注」（如公司年假、大小周），独立落库，绝不被后台同步覆盖。
- **下个假期倒计时**（自动跨年衔接）与**自动拼假攻略**（本地算法推算“请 X 天年假连休 Y 天”）。

### 4. 完整老黄历（支持白话解读与一键隐藏）
- 首页提供清秀版「今日宜忌」摘要，点击进入完整黄历详情：宜/忌、建除十二神、黄道黑道值神、干支纳音、二十八星宿、冲煞、彭祖百忌、胎神占方、喜/财/福/贵神方位与**十二时辰吉凶宜忌**。
- **零网络白话解读**：顶部自动汇总黄道/黑道、建除、宜事项、冲煞与白天吉时；支持「传统 / 白话」一键切换（同步作用于时辰宜忌）；点击任意词条弹出离线说明与易混提醒（完整覆盖 140 个宜忌词条、12 建除、12 值神、28 星宿）；右上角 `?` 提供 4 步「怎么看黄历」速查指南。
- 不需要黄历的用户可在「设置」中一键关闭，同步隐藏首页宜忌卡与底部「黄历」标签。

### 5. 实用工具箱 & 农历生日闹钟强提醒
- **农历生日 / 纪念日 / 倒数日提醒**：
  - 原生支持**农历每年重复**（自动兼容腊月三十在 29 天小月顺应廿九、闰月生日无闰月年自动回退常规月、公历 2/29 平年回退 2/28）；
  - 支持**多选 + 自定义任意提前天数**（0~365 天自由组合，且目标为今天时智能隐藏不可选的过期提前天数）；
  - 支持**自定义精确时分**（Material 3 表盘 + 键盘直输）；
  - 支持单条开启**「闹钟强提醒模式」**：`AlarmManager.setAlarmClock` 准点唤醒 + 系统级 `USAGE_ALARM` 持续循环响铃/震动（`FLAG_INSISTENT`，零前台服务耗电）+ 锁屏全屏闹钟界面 + **稍后 10 分钟** / **关闭闹钟**；
  - 设置页内置**「5 秒后测试响铃闹钟」**与权限一键引导。
- **真实工作日间隔与推算器**：统计起止日期间的自然日、周数、**真实工作日**（扣除法定休假 + 计入调休补班 + 结合自定义休班）；支持前/后推算 N 天或 N 个真实工作日。
- **公历 ↔ 农历双向互转**：支持 1901–2100 年及闰月精确互转，一键定位至日历查看。

### 6. 桌面小组件（Jetpack Glance）
- **KK 月历 (4×4)**：桌面直接翻月（`‹` / `今` / `›`）、农历/节气/休班微标与提醒标点，点击任意日期直达 App 对应日期。
- **KK 今日看板 (4×2)**：今日公农历、宜忌摘要、下个假期与最近生日倒计时、本周 7 天紧凑条。
- 零保活更新：通过系统跨零点日期/时区/重启广播自动刷新，不常驻后台。

---

## 技术栈与架构

| 层级 | 选型 | 说明 |
| :--- | :--- | :--- |
| 语言与 UI | Kotlin 2.1.21 + Jetpack Compose (Material 3) | 声明式 UI，原生 Edge-to-Edge，支持 Android 8.0–15+ (`minSdk 26 / targetSdk 35`) |
| 桌面小组件 | Jetpack Glance 1.1.1 | Compose 语法构建 `4×4` / `4×2` 小组件 |
| 历法与黄历引擎 | [`cn.6tail:tyme4j:1.5.5`](https://github.com/6tail/tyme4j) | MIT 协议，纯 JVM 离线历法与黄历库（~200 KB，零 `.so`） |
| 节假日数据 | [`NateScarlet/holiday-cn`](https://github.com/NateScarlet/holiday-cn) | 内置 2024–2027 JSON + `HttpURLConnection` 多镜像同步（无重型网络库） |
| 持久化与调度 | Room 2.7 + DataStore + WorkManager | 本地数据库（含无损迁移）、偏好存储、低频节假日同步 |

### 目录结构

```text
app/src/main/java/com/karl/kkcalendar/
├── data/
│   ├── local/          # Room 数据库 (v1→v2→v3 迁移)、DAO、DataStore 偏好
│   ├── remote/         # holiday-cn 内置与多 CDN 容灾读取
│   ├── repository/     # HolidayRepository / ReminderRepository
│   └── sync/           # WorkManager 后台低频节假日同步
├── domain/
│   ├── engine/         # TymeCalendarEngine (纯 Kotlin 离线历法与黄历封装)
│   ├── holiday/        # HolidayAnalytics (放假分组、跨年倒计时、拼假攻略)
│   ├── calculator/     # DateIntervalCalculator (真实工作日间隔与推算)
│   ├── reminder/       # ReminderCalculator (农历重复、大小月/闰月兼容、多阶段触发)
│   └── model/          # 领域不可变数据模型
├── reminder/           # 精确闹钟调度、广播接收器与锁屏全屏闹钟页
├── ui/
│   ├── theme/          # 原研哉素白浅色 + Google M3 高对比度暗夜主题体系
│   ├── calendar/       # 月/周视图与杂志式当日卡片
│   ├── holiday/        # 放假安排与拼假攻略页
│   ├── almanac/        # 完整老黄历与十二时辰页
│   ├── tools/          # 生日倒数管理、工作日计算、公农历互转
│   ├── settings/       # 极简设置、权限引导与 5 秒测试闹钟
│   └── components/     # 公农历跳转、手动休/班微调、提醒编辑弹窗
└── widget/             # Jetpack Glance 4×4 月历与 4×2 今日看板小组件
```

---

## 构建与安装

### 环境要求
- JDK 17
- Android SDK（`compileSdk 36`）

### 常用命令

```bash
# 运行全部 16 项领域核心单元测试（历法、闰月、除夕、节假日、拼假、工作日、农历提醒）
./gradlew testDebugUnitTest

# 构建 R8 混淆与资源裁剪后的 Release APK（输出约 2.3 MB）
./gradlew assembleRelease

# 通过 ADB 安装到手机
adb install -r app/build/outputs/apk/release/app-release.apk
```

也可以直接前往本仓库的 [Releases](https://github.com/gengshenchen/kkcalendar/releases) 页面下载最新打包好的 APK 安装体验。

---

## 权限透明说明

| 权限 | 用途说明 |
| :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 仅用于按需静默同步开源 `holiday-cn` 年度放假 JSON（约 4 KB），可在设置中随时关闭为纯离线 |
| `POST_NOTIFICATIONS` | 仅在用户主动添加并开启提醒通知时动态申请（Android 13+） |
| `SCHEDULE_EXACT_ALARM` / `USE_FULL_SCREEN_INTENT` / `VIBRATE` | 仅用于用户为单条提醒手动开启「闹钟强提醒模式」时的准点唤醒、震动与锁屏弹窗 |
| `RECEIVE_BOOT_COMPLETED` / `WAKE_LOCK` | 设备重启后重新挂载提醒闹钟与 WorkManager 定时调度（已显式剔除未使用的 `FOREGROUND_SERVICE` 权限） |

---

## 致谢与协议

- 历法与老黄历引擎：[6tail/tyme4j](https://github.com/6tail/tyme4j)（MIT License）
- 中国法定节假日数据：[NateScarlet/holiday-cn](https://github.com/NateScarlet/holiday-cn)
- 本项目基于 [MIT License](LICENSE) 开源。
