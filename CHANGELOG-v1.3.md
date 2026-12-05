# Seaside v1.3 — 设置项：语言 + 液态玻璃

## 一、语言切换（中文 / English）

- 新增 `res/values-zh/strings.xml`，全量中文文案（40+ 条，含数据集外的所有 UI 字符串）。
- 新增 `ui/i18n/AppPrefs.kt`
  - `AppLanguage { ZH, EN }`，语言与风格一起写入 `SharedPreferences("seaside.prefs")`。
  - `AppLanguageProvider`：给整棵树换一个带 locale 的 `Context + Configuration`，`stringResource` 全部即时重解析，**不重启 Activity、不闪屏、不丢滚动位置**。
  - 首次启动按系统语言给默认值（中文系统 → 中文）。
- `MainActivity.onCreate` 里 `AppPrefs.init()` 先于 `setContent`，冷启动不会先闪英文。
- 分享提示、状态栏等原本硬编码的英文串（`shareConfirmation`）改为走 `R.string.snack_share_prefix`。

## 二、液态玻璃风格

- 新增 `ui/theme/Style.kt`
  - `ThemeStyle { CLASSIC, GLASS }` + `LocalThemeStyle`。
  - `Modifier.panel(shape, container, tint, elevation)`：玻璃面板 = 顶部更亮的竖向白色渐变 + 主色折射染色 + 1 px 对角高光描边（左上最亮 → 右下渐隐）+ 可选投影。
  - `Modifier.tintedPanel(...)`：保色玻璃。底色保留饱和（选中段、FAB），只叠一层竖向高光与白边，文字对比度不掉。
  - `AuroraBackdrop()`：三团超大径向色场（青 / 沙 / 雾蓝）+ 底部压暗，作为玻璃的"折射背景"，静态绘制，不参与动画。
- 应用范围：页面背景、ShoreCard、ModeSwitch 容器与滑块、SettingsCluster、FAB。
- 经典风格完全不变（`panel` 在 CLASSIC 下退化为 `clip + background`），两套风格共用同一套布局与动效。

## 三、设置面板

原来只有「触感反馈 + 动效强度」，现在加了分组：

1. 触感反馈（开关）
2. 动效强度（5 档滑杆）
3. —— 分隔线 ——
4. 语言：中文 / English（胶囊单选，180 ms 颜色过渡）
5. 界面风格：经典 / 液态玻璃
6. 选中液态玻璃时补一行说明文案

## 四、构建与实测

- `versionCode 2`、`versionName 1.3`，`assembleDebug` BUILD SUCCESSFUL。
- 设备 95ugmfzpnb6d65fi 安装实测：
  - 中文默认生效（概览 / 图库 / 全部海岸 / 今日海岸 / 已显示 6/6 / 写一张明信片 全部替换）。
  - 切 English 立即全站变英文，滚动位置与开关状态全部保留。
  - 切液态玻璃：背景出现极光色场，卡片变磨砂半透明，模式条与 FAB 变带高光的玻璃块。
  - 浅色 / 深色两套都验证过。

## 五、已知待办

- 底部弹层（DetailSheet / ShareSheet / AboutDialog）仍是实心面板，未玻璃化。
- FilterChipRail 未选中胶囊仍是纯色底，可再玻璃化。
- 真正的背景模糊（RenderEffect）未接入，当前用半透明 + 极光模拟磨砂；如需要更强"折射"，下一步可加 API 31+ 的 backdrop blur。
