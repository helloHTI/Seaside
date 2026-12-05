# 用 GitHub 给 Seaside 配更新

App 里只需要填一个「更新源」，三种写法都认：

| 填什么 | 例子 | 怎么读 |
| --- | --- | --- |
| 仓库名 | `你/Seaside` | 调 GitHub API 读**最新 Release**：tag 当版本号、正文当更新说明、assets 里第一个 `.apk` 当下载地址 |
| 仓库链接 | `https://github.com/你/Seaside` | 同上 |
| 清单直链 | `https://github.com/你/Seaside/releases/latest/download/update.json` | 直接读这份 JSON（字段最全，推荐） |

`latest/download/...` 是「最新 Release 的资产」固定地址，发新版本不用改 App 里的配置。

## 一、最省事：仓库名 + Release 正文写说明

更新源填 `你/Seaside`，然后每次发版：

1. GitHub → Releases → Draft a new release
2. Tag 写 `v2.1`（版本号就取这个，`v` 会去掉）
3. 正文写更新内容，一行一条：
   ```
   - 设置里补了「检查更新」
   - 明信片关闭改成滑到底再关
   ```
4. 附件里传 `app-debug.apk`
5. Publish release

App 会读：版本 = `2.1`、说明 = 正文每行、APK = 附件。**不用手写 JSON。**

### 强制更新

正文里单独一行写 `[force]`：

```
[force]
- 修复了会导致数据丢失的 bug
```

或者写 `[min=210]`：低于 versionCode 210 的必须更新（装了旧版的人才会被拦）。

命中的效果：更新面板没有 ✕、不能下滑关掉、按返回也关不掉，只能装完新版再进 App。

## 二、最可控：自己写 update.json

```json
{
  "versionCode": 210,
  "versionName": "2.1",
  "url": "https://github.com/你/Seaside/releases/download/v2.1/Seaside-v2.1.apk",
  "notes": ["第一条", "第二条"],
  "force": false,
  "minVersionCode": 0,
  "size": 18512489,
  "sha256": "可选，填了就校验，不填跳过"
}
```

- `versionCode` 优先用来比较；没填就比 `versionName` 的数字段。
- `force: true` 或 `minVersionCode` 高于本机 → 强制更新。
- 放哪都行：仓库里的 `update.json`（走 `raw.githubusercontent.com`）、Gitee、自己的服务器；Release 资产也行。
- 想让 App 读 Release 里那份，更新源填 `https://github.com/你/Seaside/releases/latest/download/update.json`。

## 三、自动发版（已附 workflow）

`.github/workflows/release.yml`：推一个 `v*` tag，自动编译 debug APK、算 size/sha256、生成 `update.json`、建 Release 并上传。

```bash
git tag v2.1 && git push origin v2.1
```

版本号规则：`2.1 → 210`、`2.1.3 → 213`（主×100 + 次×10 + 修）。要改规则就同时改 workflow 里的 `CODE=` 和 App 里的 tag 解析。

## 四、注意

- **公开仓库**才不用带 token；私有仓库 GitHub API 要鉴权，App 里没做，别用私有仓库。
- API 未登录限速 60 次/小时/IP，个人自用够。
- 装 APK 需要「安装未知应用」权限：`settings.action.MANAGE_UNKNOWN_APP_SOURCES`，App 会自动跳过去。
- 更新源如果是 `http://`（比如局域网测试），manifest 里已开 `usesCleartextTraffic`。
- 强制更新是**软强制**：拦的是 App 自己的入口，技术上仍能从系统里卸载重装旧版。要真强制得后端配合。
