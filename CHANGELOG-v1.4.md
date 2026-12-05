# Seaside v1.4

三点改动，全部围绕"不再像塑料"和"设置别占列表"。

## 一、设置搬进右上角 ⋯

- `Overlay` 枚举里的 `ABOUT` 换成 `SETTINGS`（位次不变，`Saver` 存的 ordinal 仍然对得上）。
- 概览页底部那个 `item(key = "settings")` 整块删掉；`OverviewScreen` 相应去掉 `onHapticsChange / onMotionStop / language / style / onLanguageChange / onStyleChange` 六个参数。
- 新增 `ui/components/SettingsSheet.kt`：底座就是 `SeasideSheet`（可拖、可预测返回），内容 = 标题 + `SettingsCluster(paneled = false)` + 关于文案 + 版权行 + 关闭。
- `SettingsCluster` 加了 `paneled: Boolean = true`；放进 sheet 时不再自己套一层面板，避免面板套面板。
- ⋯ 按钮和详情页的"关于"都改指向 `Overlay.SETTINGS`。

## 二、液态玻璃重做：接真库，不再是灰片

原来的问题不是 alpha 调得不准，而是**结构错了**：实心色 + 白色描边，无论怎么调都只是一块半透明塑料。真玻璃必须能采样身后的东西。

- 引入 `io.github.kyant0:backdrop`（就是手机上 `com.kyant.backdrop.catalog` 这个 Backdrop Catalog 的库）。
- `Style.kt` 改为：
  - `LocalBackdrop` 提供全局采样源；`SeasideApp` 里 `rememberLayerBackdrop()` + `AuroraBackdrop(Modifier.layerBackdrop(backdrop))`。
  - `panel()` 走 `drawBackdrop(shape) { vibrancy(); blur(2dp); lens(12dp, 24dp) }`：背景被真正模糊、在边缘被透镜弯折、带 vibrancy 提色，面本身近乎零填充。
  - `tintedPanel()` 同一条管线，颜色只作为 `onDrawSurface` 的 0.86 覆盖，所以选中胶囊 / FAB 依然是有色的玻璃，不是实心色块。
  - 没有 backdrop（预览、经典模式）时回退到旧的绘制实现，不至于白屏。
- `SeasideSheet` 的 `.background(containerColor)` 换成 `.panel(...)`，弹层自动玻璃化。
- `AuroraBackdrop` 从三团色场改成四团（加一团亮部）+ 底部压暗，让透镜有边可弯。

### 依赖升级（绕不开）

backdrop 2.x 要求 compileSdk 37，本机只有 35；退到 1.0.0（compileSdk 35 可用），但它用 Kotlin 2.2 元数据编译：

- Kotlin `2.0.21` → `2.2.21`
- Compose BOM 改为 `enforcedPlatform`，把 Compose 全家锁在 `2024.09.03`（1.7.x），避免被 backdrop 拉到 1.12。

### 已知坑

`backdrop` 1.0.0 的 effect block 会在节点尚未测量时先跑一次，此时 `size` 是 unspecified，`lens()` 直接抛 `IllegalStateException: Size is unspecified`。已在 effect 里加保护：`size` 有效才 `lens`，否则只保留 vibrancy + blur。

## 三、返回动画：兼容不支持预测返回的厂商 ROM

`ui/shell/Back.kt`：

- 新增 `BackVendor`（MIUI/HyperOS、ColorOS/realme/OxygenOS、OriginOS、EMUI/HarmonyOS、One UI、Flyme、AOSP、OTHER），按 `Build.MANUFACTURER + BRAND` 识别，各自给一个 `settleMs`。
- `predictiveBackHandler` 里统计"过程帧"（0 < progress < 1）：
  - 有过程帧 → 沿用原逻辑，从手指当前位置继续 commit。
  - **没有过程帧**（国产 ROM 常见，只发一个完成事件）→ 先 snap 到 0 再 70ms 走到 8%，然后按该厂商的 `settleMs` 走完退场。这样退场是"演出来"的，而不是一帧消失。
- 取消（未过阈值）仍然沿同一条 Animatable 回弹。

## 构建与产物

- `versionCode 3` / `versionName "1.4"`
- 构建通过：`assembleDebug`（带 D 盘重定向）
- APK：`D:\seabuild\app\outputs\apk\debug\app-debug.apk`，备份 `Seaside-v1.4-debug.apk`（18,221,867 B）
- 已装机（95ugmfzpnb6d65fi）

## 未完成的验证

手机当时电量 1%，装了包、随后自动关机再充电；之后锁屏一直无法解锁（`wm dismiss-keyguard` / 上滑 / keyevent 82 均无效，`screencap` 返回 0 字节），**所以 v1.4 没有拿到实际界面截图**，玻璃观感是否达标需要您在机器上确认一遍。

## 下一轮可做

- 弹层里的 `SettingsCluster` 分隔线在玻璃下偏灰，可改用 `onSurface.copy(alpha)`。
- `FilterChipRail` 的选中胶囊还是实心 `primary`，没有走 `tintedPanel`。
- 卡片（`ShoreCard`）目前只做了透明化 + `panel()`，但它采样到的是极光背景而不是上一张卡，视觉上还差一层"卡片压卡片"的折射。
