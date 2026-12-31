# 汐帆 / Seaside

一个 Minecraft 服务器的伴生 Android 应用，配一套自己写的后端。App 里能看服务器状态、玩家列表、公告新闻，能登录、评论、私信、互相关注，服主那边还有审核台。界面是液态玻璃的，操作基本都是“按住”。

Kotlin · Jetpack Compose · Material 3 · 液态玻璃（kyant backdrop）· Node + SQLite 自建后端

当前版本：`5.3`（versionCode `61`）

---

## 一、它到底是什么

它不是一个单纯的展示 App，也不是一个纯服务端工具，而是两边一套：

- **客户端**：玩家和服主共用一个 App。玩家看到的是公告、新闻、玩家在线情况、评论区、私信；服主多一层审核台，能过新闻、过头像、管账号。
- **后端**：`server/server.js`，Node 24 + 内置 `node:sqlite`，单文件跑在一台旧笔记本上（X240 / Xubuntu），局域网 8080，对外靠隧道。没有 Docker，没有面板，没有数据库服务，就一个进程加一个 `.db` 文件。

两边都在这一个仓库里。

## 二、功能地图

| 界面 | 文件 | 干什么 |
| --- | --- | --- |
| 启动页 | `screens/Splash.kt` | 品牌开场，接首次引导 |
| 首页 | `screens/Home.kt` | 新闻流、横幅、底部 Dock 四项切换 |
| 新闻详情 | `screens/NewsDetail.kt` | 图片从卡片飞到全屏、正文、评论、点赞收藏、上下篇 |
| 新闻转场 | `screens/NewsTransit.kt` | 卡片→详情的几何过渡，退了按原路飞回去 |
| 社交 | `screens/Social.kt` | 作者主页、关注、黑名单、举报、私信会话 |
| 账号 | `screens/AccountPages.kt` | 登录注册、我的主页、消息、审核台 |
| 服务器面板 | `screens/ServerPage.kt` | 配置驱动的卡片页：状态、在线、玩家、公告 |
| 玩家 | `screens/PlayersPage.kt` | 在线/离线、延迟、封禁状态、UUID |
| 审计/自检 | `screens/SelfCheck.kt` | 网络、接口、渲染的现场体检 |
| 首次引导 | `ui/onboard/FirstRun.kt` | 第一次打开时的引导 |
| 头像裁剪 | `screens/AvatarCrop.kt` | 上传前裁圆 |
| 抽屉弹层 | `screens/Sheets.kt`、`ui/server/ServerSheets.kt` | 各类底部面板 |

状态层在 `core/State.kt`（一个 `AppState` 带全局玻璃菜单、导航栈、抽屉）与 `core/Strings.kt`（文案）。

## 三、液态玻璃体系

所有玻璃控件共用一套参数，不各写各的：

- `liquid/Glass.kt`：`Modifier.liquid(shape, surface, ...)`，组装 `colorControls → blur → lens`；不自己 `clip`，否则会把折射边吃掉。
- `liquid/Button.kt`：`LiquidButton` / `LiquidIconButton`，从 Catalog 移植，按压时整个胶囊跟手位移加形变。
- `liquid/Dock.kt`：底部四项 Dock，选中胶囊跟手拖拽、速度形变，胶囊同时折射壁纸与标签层。
- `liquid/Sheet.kt`、`liquid/GlassDialog.kt`：玻璃底部面板与玻璃弹窗。
- `liquid/Controls.kt`：开关、滑块等控件，同一套折射。
- `liquid/LikeSave.kt`：点赞/收藏胶囊，点与长按两种语义。
- `liquid/utils/`：`DampedDragAnimation`（弹簧拖拽）、`InteractiveHighlight`（按压高光）。
- `ui/wallpaper/SeaWallpaper.kt`：壁纸层；所有玻璃都在它上面折射。

玻璃参数（`GlassParams`）全局生效并持久化：模糊、折射、提色、高光。

## 四、长按玻璃菜单（5.2 / 5.3）

`liquid/LongPressMenu.kt`，三个东西：

- `GlassMenuState`：全局状态，管展开进度、当前指向项、上次选中的值。
- `GlassLongPressMenu`：渲染，挂在所有层之上（压得住 Dock 和抽屉）。
- `GlassMenuAction`：动作数据（文案、值、是否危险）。

行为：按住控件 → 玻璃从控件自身矩形撑开，圆角从胶囊连续收到 `26dp`，背后压暗并把模糊加到 `15dp`；选项自下而上逐个浮现，面板 `spring(0.70, 300)` 轻弹停稳；按住上下滑亮条零延迟跟手，勾停在已选项上，**松手才提交**，收起 `tween(150)` 沿原路缩回，选择记忆在下一次长按仍在，点外面取消。

接入位置（八个）：我的新闻卡、审核新闻、审核头像、作者主页卡、私信会话行、玩家行、服务器面板数据卡、首页新闻卡。行内小按钮全部撤掉。

## 五、后端与自愈

- `server/server.js`：单文件服务，`/api/*` 账号、新闻、评论、私信、审核、媒体；数据落 SQLite；端口 8080。
- `server/ops/`：没人看着时自己活着的机制。
  - `sailtide-watchdog.sh` + `.service` + `.timer`：每分钟检查三层——没默认路由就重启 NetworkManager；`/health` 不通就重启 API；ngrok 没有在线隧道就重启 agent。重启后必须复检，日志写“第 N 秒恢复”或“需要人看”。
  - `10-restart.conf`：给 API 服务加 `Restart=always` + `RestartSec=3`。
  - `ngrok.service`：把隧道变成常驻服务（固定域名）。
  - `install.sh`：一键装完，自动找 `which ngrok`。
  - `README-selfheal.md`：部署与验证步骤。
- 注意：`/health` 在免费 ngrok 链路上会偶发 503，所以 watchdog 是**连试 3 次**才算挂，不单次判断。

## 六、构建

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:assembleDebug
```

- 需要 JDK 17（本项目用 Zulu 17）。
- `compileSdk 35`、`targetSdk 35`、`minSdk 26`。
- `versionCode 61` / `versionName "5.3"`。
- release 开 R8 + `shrinkResources`。
- 本项目在本机的产物路径是 `D:\seabuild`（通过 gradle.properties 重定向），不在默认的 `app/build`。

## 七、目录结构

```
app/src/main/java/com/seaside/showcase/
  core/        State.kt、Strings.kt
  screens/     Home、NewsDetail、NewsTransit、Social、AccountPages、
             ServerPage、PlayersPage、Sheets、Splash、SelfCheck、AvatarCrop
  liquid/      Glass、Button、Dock、Sheet、Controls、LikeSave、LongPressMenu、GlassDialog、utils/
  data/        AccountApi、ServerApi、NewsApi、Shore、Fixtures
  config/      UiConfig、Support
  ui/          theme/、motion/、image/、wallpaper/、server/、onboard/、i18n/、frame/
  util/        Updater、Haptics、AntiBurnIn、Links、Mirrors、Perf、BackVendor、BackMotion
app/src/main/assets/    ui_config.json、dock_config.json、support.json、各菜单 json
server/                  server.js 与 ops/ 自愈包
```

## 八、配置驱动

面板和菜单不是写死的，读 `assets/` 里的 json：

- `ui_config.json`：服务端地址、组件列表、新闻源、字段渲染规则。
- `dock_config.json`：底部 Dock 四项。
- `support.json`：支持项与链接。
- `monitor-menu.json` / `player-menu.json` / `server-info-menu.json`：外部菜单定义，面板卡长按时用。

改面板布局只改 json，不用重新写 Compose。

## 九、文档

- `README.md`：本文件，对应当前 5.3。
- `CHANGELOG-v5.3.md`：当前版本说明（长按玻璃菜单全量接入）。
- `docs/legacy/`：早期内容全部留档，带 `INDEX.md` 索引：
  - `README-old.md`（1.x 英文旧版 README）
  - `DEMO.md`（早期真机演示脚本与实测）
  - `CHANGELOG-v1.2.md` / `v1.3.md` / `v1.4.md` / `v2.0.md`（展示项目阶段记录）
- `GITHUB-UPDATE.md`、`update.example.json`：App 内更新检查的格式与用法。

## 十、已知

- 服务端跑在家里的旧笔记本上，断网会掉；已装三层自愈，不是不会掉，是掉了能自己回来。
- 免费 ngrok 有连接时长限制，请求多的时候会抖；真要稳得换付费域名或 Cloudflare Tunnel。
- 长按菜单的动画数值（圆角收得快慢、背景多暗、模糊多重、选项间隔）是按手感调的，没有标准答案。
