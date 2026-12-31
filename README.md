# MarkQ

[![版本](https://img.shields.io/github/v/release/pipidu/markQ?label=版本)](https://github.com/pipidu/markQ/releases)
[![Star](https://img.shields.io/github/stars/pipidu/markQ?label=Star)](https://github.com/pipidu/markQ/stargazers)
[![Fork](https://img.shields.io/github/forks/pipidu/markQ?label=Fork)](https://github.com/pipidu/markQ/network)
[![许可证](https://img.shields.io/github/license/pipidu/markQ?label=许可证)](LICENSE)

MarkQ 是给需要一起记事、又要看课表的人用的 Android 应用。它把课程表、考试、好友课表和团队标记放在同一个应用里，数据写在你自己的 WebDAV 上，不提供账号，也不托管内容。

## 特性

- 底栏五个入口：课表、考试、好友、MarkQ、我的。支持中山大学、广州大学、北京师范大学珠海校区的教务导入。课表周视图按考试日期和真实起止时间把当周考试画在对应位置，卡片会按时间跨过节次格子，并优先完整显示时间和地点，点开可看详情。好友课表同样显示。课表更多菜单可分享当前周或学期总课表图片；考试页和好友课表、考试也可分享图片。考试页可手动添加、编辑和删除；再次从教务导入时保留手动添加和已改过的考试。
- 标记可写文字、图片和文件，可带标签、颜色、时间和位置。目标时间可打开到点提醒。删除的标记进入「最近删除」，30 天内可恢复。共享标记同步到 MarkQ 目录，独立标记只留在本机并备份到私人目录。
- 「我的」按通用、同步、课程表、MarkQ 排列。外观在通用；课程表导入导出和 MarkQ 本地备份在通用的数据里。课程表、MarkQ 共享目录、私人 MarkQ 备份各自保存 WebDAV 配置，入口都在「我的 → 同步」。MarkQ 分享码在共享 WebDAV 卡片里。
- 同一课程表网盘目录里，不同昵称上传后可以在「好友」里互看课表。课程表 WebDAV 下载前会确认，并保留本机快照以便撤销；上传会带上次同步的 ETag，云端有更新时不会静默覆盖。人员管理把课程表和 MarkQ 分开，删除一侧昵称不会动另一侧。
- 分享码只携带网盘地址和账号，不携带昵称。分享码含 WebDAV 密码明文，交给别人就等于交出网盘密码。
- 应用打开时检查 GitHub Releases。默认经 `https://gh.4o.pw/` 下载更新包，下载后核对签名和 SHA256。

## 安装

需要 Android 8.0（API 26）及以上。

1. 打开 [Releases](https://github.com/pipidu/markQ/releases/latest)。
2. 下载 `MarkQ-{版本号}.apk`，以及同名的 `.sha256` 文件。
3. 用系统安装器安装。包名是 `com.markq.app`。

从源码构建：

```bash
./gradlew :app:assembleRelease
```

发布包使用 `app/keystore/markq-release.jks`，口令在 `app/keystore.properties`。版本号在 `gradle.properties` 的 `markq.versionName` 和 `markq.versionCode`。

## 快速开始

1. 安装后打开应用，在 MarkQ 首次设置里填写昵称。昵称必填。
2. 共享标记需要 WebDAV。默认地址是 `https://dav.jianguoyun.com/dav/`，保存目录默认 `MarkQ`。坚果云账号填邮箱，密码填应用密码。
3. 也可以粘贴队友的 `MQ1_` 分享码，再自己填写昵称。
4. 课表在「我的 → 课程表 → 账号」选择学校并登录教务后导入。也可以在「我的 → 通用 → 数据」从 JSON 或 WakeUp 文件导入。

只使用独立标记时，可以先只保存昵称，共享 WebDAV 稍后再配。

## 用法示例

添加一条共享标记：打开底栏 MarkQ，点右下角 `+`，填写文字后保存。保存会先写本地，再同步到 WebDAV。

用模板链接打开应用：

```text
markq://template/{模板id}
https://markq-openx.4o.pw/t/{模板id}
https://markq-openx.4o.pw/t/{模板id}?camera=1
https://markq-openx.4o.pw/t/{模板id}?save=1
```

`camera=1` 会先打开相机，拍完才保存。`save=1` 会立刻按模板保存一条。两个参数同时出现时，相机优先。

课程表好友同步：在「我的 → 同步 → 课程表」填写地址、目录、账号、密码和课程表昵称，然后上传。同一目录下的其他昵称会出现在「好友」。

## 配置

应用内配置，没有环境变量。

| 项目 | 默认值 | 存放位置 |
| --- | --- | --- |
| MarkQ WebDAV 地址 | `https://dav.jianguoyun.com/dav/` | `markq_settings` |
| MarkQ 保存目录 | `MarkQ` | `markq_settings` |
| 私人备份目录 | `MarkQ-private` | `markq_settings` |
| 打开链接域名 | `https://markq-openx.4o.pw` | `markq_settings` |
| 课程表 WebDAV 地址 | `https://dav.jianguoyun.com/dav/sysukcb/sysukcb.json` | `kcb_settings` |
| 更新下载镜像 | 开启，前缀 `https://gh.4o.pw/` | 本机设置 |

MarkQ 共享目录结构：

```text
{服务器}/{保存目录}/
  entries/{entryId}.json
  files/{entryId}/{attachId}
  templates/{templateId}.json
```

课程表昵称和 MarkQ 昵称分开保存。迁移模式默认关闭，在课程表 WebDAV 卡片里手动打开后，可以把课程表昵称改成网盘里已有的昵称。迁移模式下保存课程表 WebDAV 配置，会自动同步好友一次。

模板打开页由仓库里的 Cloudflare Worker 提供。部署命令：

```bash
cd worker
npx wrangler deploy
```

## 常用命令

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

应用内更新读取：

```text
https://api.github.com/repos/pipidu/markQ/releases/latest
```

## 常见问题

**坚果云提示登录失败。** 密码必须是坚果云后台生成的应用密码，不是登录密码。

**分享码能不能发给不信任的人。** 不能。`MQ1_` 分享码包含 WebDAV 密码明文。

**课程表D 能不能直接覆盖安装。** 不能。课程表D 的包名是 `cn.sysu.kcb`。先在旧应用导出 JSON，再在 MarkQ 的「我的 → 通用 → 数据 → 从文件导入」导入。

**独立标记会不会出现在共享目录。** 不会。独立标记备份到私人目录，分享码只带共享目录。

## 贡献

<!-- TODO: 补充贡献方式 -->

提交前运行：

```bash
./gradlew :app:testDebugUnitTest
```

## 许可证

本项目采用 GNU General Public License v3.0 协议，详见 [LICENSE](LICENSE)。

仓库：[pipidu/markQ](https://github.com/pipidu/markQ)
