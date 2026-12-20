# 廿四节气 · 24 Solar Terms

<p align="center">
  <img src="artwork/banner.jpg" alt="廿四节气 · 春夏秋冬" width="100%">
</p>

<p align="center">
  <b>一款离线可用的二十四节气安卓 App</b><br>
  当前节气 · 七十二候 · 习俗养生 · 节气诗词 · 全年节气一览 · <b>桌面小组件</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/minSdk-26-blue" alt="minSdk 26">
  <img src="https://img.shields.io/badge/targetSdk-34-blue" alt="targetSdk 34">
  <img src="https://img.shields.io/badge/License-MIT-green" alt="MIT">
</p>

---

## ✨ 功能特性

| 功能 | 说明 |
| --- | --- |
| 🌀 **当前节气** | 首页大卡片展示当前节气、拼音、太阳黄经、交节时刻（精确到分钟）与下一个节气倒计时 |
| 🕊 **此时三候** | 每个节气对应「初候 / 二候 / 三候」，按交节时刻自动高亮当前所在的一候 |
| 📖 **节气详情** | 简介、三候物候释义、传统习俗、养生提示、节气诗词，支持分享与上一个 / 下一个节气切换 |
| 🗓 **全年节气** | 以「立春 → 大寒」为一轮，4 列网格展示全年 24 节气（含干支纪年，如「丙午年 · 二十四节气」），当前节气高亮 |
| 🎨 **四季配色** | 页面主题随季节自动切换：春青绿 / 夏石榴 / 秋琥珀 / 冬黛蓝 |
| 🧩 **桌面小组件** | 4×2 小组件实时显示当前节气、交节日期、当前物候、下一个节气倒计时；点击直接进入 App |
| 🔔 **自动刷新** | 小组件在**交节时刻**与**每日零点**自动更新，并在开机、改时区、语言切换、App 升级后自动校准 |
| 📌 **一键添加** | 首页按钮可请求系统直接把小组件固定到桌面（Android 8.0+，支持 pin widget 的桌面） |
| 🔌 **完全离线** | 不申请网络权限、无广告、无统计，数据全部内置在 APK 中 |

## 🧩 桌面小组件

<p align="center">
  <img src="artwork/widget_preview.png" alt="桌面小组件预览" width="420">
</p>

小组件随节气所属季节自动换色（春青绿、夏石榴、秋琥珀、冬黛蓝），内容包含：

- **当前节气**：名称 + 拼音 + 交节日期（如「12月7日 10:53 交节」）
- **当前物候**：如「二候 · 虎始交」
- **下一个节气倒计时**：如「距「冬至」还有 2 天」；临近交节时自动变为「明日 04:50 交「冬至」」

添加方式：
1. 打开 App，点击首页「一键添加到桌面」；或
2. 长按桌面空白处 → **小组件** → 找到 **「廿四节气 · 当前节气」** 拖到桌面。

> 刷新机制：使用 `AlarmManager` 在「下一个交节时刻」与「次日零点」两者中较早的时刻触发刷新；有精确闹钟权限时精确触发，否则使用 10 分钟窗口的 `setWindow`。另有 `BOOT_COMPLETED` / `TIME_SET` / `TIMEZONE_CHANGED` / `DATE_CHANGED` / `MY_PACKAGE_REPLACED` 广播兜底。

## 📥 下载安装

前往 [Releases](https://github.com/huang1125677925/solar-terms-android/releases/latest) 下载 `jieqi-v1.0.0.apk`，在手机上允许「安装未知来源应用」后安装即可（Android 8.0 及以上）。

## 📸 界面预览

<p align="center">
  <img src="artwork/ic_launcher_512.png" alt="App 图标" width="140">
</p>

- **首页**：顶部季节渐变头图（当前节气大字 + 拼音 + 黄经 + 交节时间 + 倒计时胶囊）→「此时三候」卡片 →「节气小识」卡片 → 全年 24 节气网格 →「把节气放在桌面」卡片
- **详情页**：头图 + 三候物候 + 节气简介 + 传统习俗（标签）+ 养生提示 + 节气诗词 + 上/下一个节气切换

## 🛠 技术栈

- **语言**：Kotlin 1.9.24（ViewBinding + XML 视图，无 Compose / 无第三方运行时依赖）
- **构建**：Gradle 8.7 · Android Gradle Plugin 8.5.2 · JDK 17
- **SDK**：`compileSdk = 34`、`targetSdk = 34`、`minSdk = 26`（Android 8.0）
- **UI**：Material Components 1.12（Material 3 主题）、AndroidX AppCompat / Core / ConstraintLayout / RecyclerView
- **小组件**：`AppWidgetProvider` + `RemoteViews` + `AlarmManager` 调度
- **测试**：JUnit 4（9 个 JVM 单元测试覆盖节气计算核心）

## 🧮 节气算法与数据精度

二十四节气以**太阳视黄经**每 15° 为一个节气：春分 0°、清明 15°、……、冬至 270°、小寒 285°……立春 315°。交节时刻即太阳视黄经达到对应角度的瞬间，**统一按北京时间（UTC+8）** 计算与展示。

| 项目 | 说明 |
| --- | --- |
| 精确时刻表 | `app/src/main/assets/terms_times.txt`：**2020–2060 年**（41 年 × 24 = 984 条），格式为 `年份 MMDDHHMM ×24`（小寒→冬至） |
| 生成方式 | `tools/gen_terms_times.py`：用 **Swiss Ephemeris (pyswisseph)** 求太阳视黄经解，并用 **寿星天文历 (sxtwl)** 逐项交叉校验（984 条中最大偏差 67 秒），最后四舍五入到分钟 |
| 外部核对 | 与香港天文台 2026 年公布的交节时间逐项比对，24 项误差均 ≤ 1 分钟 |
| 表外年份 | 使用**寿星公式**（21 世纪通用式 `D = [Y×0.2422 + C] − [Y/4]`）做日期级近似兜底，程序不会因超出数据范围而崩溃 |
| 运行时逻辑 | `JieQiCalculator` 为纯 Kotlin 类（不依赖 Android），二分查找当前 / 下一个节气、判断当前处于第几候（每 5 天为一候）、计算「节气年」（立春起算，小寒大寒归下一公历年）等 |

> 说明：寿星公式在 21 世纪末个别年份与精确值可能相差 1 天；如需更远年份的精确数据，可用 `tools/gen_terms_times.py` 调整 `START_YEAR / END_YEAR` 重新生成后替换 assets 文件即可。

## 📁 项目结构

```
solar-terms-android/
├── app/
│   └── src/
│       ├── main/
│       │   ├── assets/
│       │   │   ├── terms.json            # 24 节气文案（三候/简介/习俗/养生/诗词）
│       │   │   └── terms_times.txt       # 2020–2060 年精确交节时刻表
│       │   ├── java/com/jieqi/solarterms/
│       │   │   ├── MainActivity.kt        # 首页：当前节气 / 三候 / 全年网格 / 添加小组件
│       │   │   ├── TermDetailActivity.kt  # 节气详情页
│       │   │   ├── TermGridAdapter.kt     # 全年节气 4 列网格
│       │   │   ├── SeasonTheme.kt         # 四季配色与渐变
│       │   │   ├── core/JieQiCalculator.kt# 节气计算核心（纯 Kotlin，可单测）
│       │   │   ├── data/SolarTerm.kt      # 数据模型
│       │   │   ├── data/TermRepository.kt # assets 解析与缓存
│       │   │   └── widget/
│       │   │       ├── JieQiWidgetProvider.kt  # AppWidgetProvider
│       │   │       └── WidgetUpdater.kt       # RemoteViews 构建 + 刷新调度
│       │   └── res/                       # 布局、图标、小组件背景、主题
│       └── test/java/com/jieqi/solarterms/
│           └── JieQiCalculatorTest.kt     # 9 个 JVM 单元测试
├── artwork/                              # 图标源图、小组件预览、README 素材
├── tools/
│   ├── gen_terms_times.py                # 生成精确交节时刻表
│   └── gen_terms_content.py              # 生成 24 节气文案 JSON
├── build.gradle.kts / settings.gradle.kts
└── README.md
```

## 🔨 本地构建

环境要求：JDK 17、Android SDK Platform 34、Build-Tools 34.0.0。

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 构建 Debug APK（产物：app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug
```

重新生成节气数据（可选，需 Python 3）：

```bash
pip install pyswisseph sxtwl
cd tools
python3 gen_terms_times.py      # 生成 terms_times.txt / terms_times.json
python3 gen_terms_content.py    # 生成 terms.json
# 将生成的文件复制到 app/src/main/assets/ 后重新构建
```

## ⚠️ 说明与声明

- 节气文案（三候、习俗、养生、诗词）为传统文化科普内容整理，仅供学习参考；**养生建议不构成医疗意见**。
- 交节时刻采用天文算法独立推算，与权威机构公布值可能存在 ≤ 1 分钟的舍入差异。
- App 不联网、不收集任何个人信息；仅申请 `RECEIVE_BOOT_COMPLETED` 权限用于重启后恢复小组件刷新。
- 图标与横幅插画由 AI 辅助生成，仅用于本项目。

## 📄 License

[MIT](LICENSE) © 2026 huang1125677925