# Seaside v2.0 — 照抄 Catalog 的完全重写

> 版本：`versionCode 4` / `versionName "2.0"`（包名 `com.seaside.showcase`）
> 本轮是按你最新要求**推倒重写**：底部 4 项 Dock、大卡片区、按钮/Dock/自定义玻璃照抄 Catalog、防烧屏、跟手液态玻璃动画。

## 一、结构重写

- **底部 Dock（4 项）**：概览 / 图库 / 搜索 / 设置。移植自 Catalog 的 `LiquidBottomTabs`：
  - 磨砂玻璃底座（`blur(8dp) + lens(24dp, 24dp)`）；
  - **选中胶囊跟手+形变**：`DampedDragAnimation` 弹簧拖拽 + 速度形变，拖动时胶囊跟着手指走；
  - 用 `rememberCombinedBackdrop(壁纸, 标签层)` 让胶囊同时折射壁纸和标签，选中项标签呈现强调色。
- **顶部保留大标题/焦点标题区**（海岸 + 焦点海岸标题 + 状态胶囊 + 描述）。
- **新增大卡片区**：焦点海岸 300dp 大卡（照片 + 底部渐变压字 + 收藏/分享）。
- 图库、搜索（按标题/地点/描述实时过滤）、设置均为独立屏，由 Dock 切换。

## 二、按钮照抄 Catalog

- `LiquidButton` 直接移植 Catalog 的 `LiquidButton`（vibrancy + blur(2dp) + lens(12dp,24dp)）：
  - **按压时整个胶囊跟手**：`tanh` 阻尼平移 + 沿拖动方向的缩放形变（Apple 液态玻璃手感）；
  - 染色走 `BlendMode.Hue` + 0.75 alpha，白面走 `drawRect(surfaceColor)`。
- Dock 选中胶囊同款跟手物理。

## 三、自定义玻璃（设置里新增）

`GlassParams`（默认值 = Catalog 数值），全局生效、持久化：

| 参数 | 默认 | 范围 |
| --- | --- | --- |
| 模糊 blur | 2 | 0–16 |
| 折射 refraction | 24（高度取一半） | 0–30 |
| 提色 saturation | 1.5 | 1.0–2.0 |
| 高光 highlight | 1.0 | 0–1.0 |

`Modifier.liquid` 按 `	colorControls(saturation) → blur → lens` 组装，所有玻璃控件共用。

## 四、防烧屏（参考 Linzin 桌面时钟）

- 全屏叠加 **1px 棋盘格**（一半像素熄灭、一半点亮），**每 N 分钟翻转**点亮/熄灭两半，循环。
- 默认**开**，间隔可调（1 / 2 / 5 / 10 分钟，默认 5）。
- 1px 棋盘格在 440dpi 上表现为**几乎不可察觉的整体变暗**，不是明显网格。

## 五、状态栏 / 小白条

- 两者保持透明（照片透到底），但内容用 `statusBarsPadding` / `navigationBarsPadding` 留出安全间距；
- 壁纸渐变加了顶部/底部暗角（阴影），保证白字可读、手势条区域不突兀。

## 六、构建坑

- AAPT2 守护进程偶发 `Daemon startup failed`：`gradlew --stop` 停掉旧守护进程后重建即可。
- `lens()` 在节点未测量时会抛 `Size is unspecified`：所有 `lens()` 都加了 `runCatching { size.width>1f }` 保护（Glass/Button/Dock）。
- 构建输出仍重定向到 `D:\seabuild`。

## 七、真机实测（21091116C · Android 13）

- Dock 4 项切换正常；大卡片、图库、搜索（过滤 + 空态）、设置均正常。
- 设置显示自定义玻璃默认值 2 / 24 / 1.5 / 1.0 与防烧屏开关。
- 详情 → 分享同板换内容；明信片弹出；滑杆可调（动效强度 100%→125% 实测）。
- logcat 无 `FATAL EXCEPTION`。

## 八、未验证 / 已知

- **玻璃与跟手形变的观感需肉眼确认**：本轮执行模型无法读图，已产出逐屏截图。
- Dock 胶囊跟手、按钮跟手形变依赖真机触控手感，需你上手试。
- 防烧屏的 1px 棋盘格会造成整体约 50% 变暗（这是"只点亮一半像素"的固有代价）。
