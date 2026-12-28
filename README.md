# MarkQ

MarkQ 把原来的课程表D（课表、考试、好友、我的、小组件、上课提醒）和 MarkQ 标记功能装在同一个 Android 应用里。底栏是：课表、考试、好友、MarkQ、我的。

MarkQ 标记仍走自己的 WebDAV 设置（地址、目录、账号、密码、同步状态），和课程表在「我的 → WebDAV」里的配置分开存放、分开同步。设置入口统一在底栏「我的」：上半是课程表，下半是 MarkQ，两边都用同样的折叠卡片，存储仍分开。外观跟随课程表主题，默认主题色是广大绿 `#1B7A4E`；已经手动选过的主题色不会被覆盖。

标记分成共享和独立，在 MarkQ 顶栏切换，两边标签不共用。升级后旧标记默认是共享标记。共享标记继续写到原来的 MarkQ 保存目录。独立标记只在本机可见，云备份写到私人目录（默认 `{服务器}/MarkQ-private/`，不在共享保存目录里，也不进课程表 WebDAV）。分享码只带共享目录。每条标记可另设目标时间，并可分别选择是否把标记时间、目标时间贴到课表上。

安装身份沿用 MarkQ 的 `com.markq.app`，发布签名也沿用 MarkQ。已安装的 MarkQ 可以覆盖升级，本机标记、模板和 MarkQ WebDAV 设置会留在原应用数据里。

课程表D（`cn.sysu.kcb`）是另一个安装身份，不能覆盖安装到本应用。旧课程表数据这样迁入：

1. 在仍装着的课程表D 里打开「我的 → 导出课表」，分享或保存 JSON。若以前开过课程表 WebDAV，也可以只记下地址、账号和昵称。
2. 安装本应用后，到「我的 → 从文件导入」选那份 JSON。也可以重新登录教务再导入，或在「我的 → WebDAV」填回课程表自己的同步配置后同步。课程表昵称和 MarkQ 昵称分开保存，互不覆盖。迁移模式默认关闭，需在「我的 → WebDAV」手动打开；打开后可以把课程表昵称改成网盘里已有的昵称，并跳过占用检查。关闭时分享码不会覆盖本机已有课程表昵称，新昵称仍会检查是否已被占用。用分享码加入时只写入对应一侧的网盘信息；本机该侧还没有昵称时仍需先填写。检查更新、镜像和版本信息只在「我的 → 关于」，关于入口在「我的」页最下方。
3. 桌面小组件和上课提醒绑在旧包名上，需要在本应用里重新添加小组件，并确认提醒开关。

Android 上的团队标记 / 共用清单。数据存在**你自己的 WebDAV** 上，默认是[坚果云](https://www.jianguoyun.com/)：`https://dav.jianguoyun.com/dav/`。应用不提供账号体系，也不托管你的内容。

界面默认中文。需要 Android 8.0（API 26）及以上。

仓库：[github.com/pipidu/markQ](https://github.com/pipidu/markQ)

---

## 安装

从 GitHub Releases 下载 APK，**不要**从浏览器里找别的安装包：

1. 打开 [Releases](https://github.com/pipidu/markQ/releases/latest)。
2. 下载资源 **`MarkQ-{版本号}.apk`**（必须是这个文件名，例如 `MarkQ-1.0.18.apk`）。发布页会附带该 APK 的 SHA256（说明或 `.sha256` 文件）。
3. 用系统安装器安装。若提示「未知来源」，允许 MarkQ 安装未知应用后再回来继续。

安装后，应用会在打开时检查 GitHub 上是否有更新（见下文「应用内更新」）。应用内更新会先核对签名证书（必须与当前已安装的 MarkQ 一致），若发布页提供了 SHA256 也会核对，通过后才调用系统安装器。

---

## 第一次使用

打开应用后，MarkQ 首次使用需要**昵称**（必填）。每个人都要设，用来区分是谁在标记。

共享标记还需要：

- **WebDAV 地址**。默认已填坚果云 `https://dav.jianguoyun.com/dav/`。也可以改成其他 `http://` / `https://` 的 WebDAV。
- **保存目录**。共享标记写在该文件夹下，默认 `MarkQ`。可改成网盘里的其他目录。实际路径是 `{服务器}/{保存目录}/`。
- **账号 / 密码**。坚果云用**邮箱**当账号，密码必须是坚果云后台生成的**应用密码**（不是登录密码）。其他 WebDAV 按对方要求填写，可以为空。

点 **保存并连接**。应用会先测连通，再把配置写到本机，然后做一次增量同步。也可以先只保存昵称，使用独立标记；共享 WebDAV 和私人备份可稍后在「我的」里配置。

### 坚果云

1. 在坚果云开通 WebDAV。
2. 生成应用密码。
3. 地址保持 `https://dav.jianguoyun.com/dav/`，账号填邮箱，密码填应用密码。
4. 保存目录默认 `MarkQ`。应用只会在需要时创建这个保存目录；不会去 MKCOL 坚果云的 `/dav` 根路径。

### 用分享码加入

队友可以在 **设置 → 分享码** 里复制一串 `MQ1_` 开头的码。你在首次设置里粘贴，点 **应用分享码**，会填入服务器地址、保存目录、账号和密码。

**昵称不在分享码里**，加入的人仍要自己填昵称。

也可以不填分享码，手动输入同一套 WebDAV。

---

## 标记

右下角 **+** 新建：在共享页默认建共享标记，在独立页默认建独立标记。旁边记事本按钮打开**标记模板**：可创建模板，或用模板添加标记。模板可预填文字、颜色、标签；用模板新建时，日期时间仍默认现在，标记类型跟随当前共享/独立页。列表里点一张卡片进入**可编辑**的详情（不是只读）：文字、图片、文件、日期时间、颜色、标签。保存后先写本地，再同步到 WebDAV。若当时还没上传成功，会提示「已保存到本机，待上传」。连点保存只会创建一条。

列表上方可按标签筛选。顶栏右侧搜索图标打开搜索框，可搜标记文字、标签和作者；关掉后搜索栏隐藏。**全部**里不显示已完成。

模板页可复制 `{打开链接域名}/t/{模板id}` 的 https 链接（写进 NFC；NFC 打不开 `markq://`）。默认域名是 `https://markq-openx.4o.pw`，新安装和未填写时都用它，不必先去设置里填。复制链接时在同一组里单选打开方式（默认 **打开编辑**，无额外参数）：**打开编辑**、**直接拍照并保存**（`?camera=1`）、**直接保存**（`?save=1`）。`?camera=1` 会立刻开相机，拍完才按模板保存一条（WebP 默认压缩，不留原图）并打开这条标记；取消拍照则不创建。`?save=1` 不开相机，立刻按模板保存一条（文字、颜色、标签、时间默认现在，位置默认开，不等反查）并打开这条标记。打开该网页会立刻唤起 MarkQ，效果与 `markq://template/{模板id}` 相同。若绑定了别的域名，可在设置里改（不要带路径）。`markq://template/{模板id}` 仍然有效。若还没设好昵称/WebDAV，会先进入设置，完成后再继续。若本机还没有该模板，会先做一次增量同步；仍找不到则提示错误。部署打开页见 [`worker/README.md`](worker/README.md)。

每条标记包括：

| 内容 | 说明 |
| --- | --- |
| 文字 | 可空，列表会显示「（无文字）」 |
| 图片 / 文件 | 编辑页添加或移除。添加图片时默认勾选「压缩图片后上传」：保存前转为 WebP（质量 60%）再写入本地并上传；取消勾选则上传原图。点「拍照」打开相机，拍完写入应用缓存并删掉临时文件，不把原图留在相册；压缩勾选对拍照同样生效。点列表缩略图或编辑页里的图片，可在应用内双指缩放、拖动查看，返回即回到标记。 |
| 日期和时间 | 默认是当前时间，可改。这就是标记时间。可勾选「在课表显示标记时间」，勾选后会以便签贴在对应周的课表上 |
| 目标时间 | 可选。可勾选「在课表显示目标时间」。没勾选的时间不会出现在课表上。点课表便签会打开对应标记 |
| 类型 | 共享标记或独立标记。升级后旧标记默认是共享。列表可切换查看 |
| 位置 | 新建/编辑默认勾选「附带位置」。有权限时用 GPS 或上次已知位置。地名优先用 Nominatim（OpenStreetMap）反查，失败则用系统 Geocoder，再不行就显示经纬度。拒绝定位权限仍可保存，只是不附带位置。保存不会一直等反查。位置存在条目上并随 WebDAV 同步。卡片和详情都会显示。点位置（地名或经纬度）会在应用内选择百度地图或高德地图，用官方 URI 按经纬度打开标点（百度不进入导航）；未安装则提示「未安装百度地图」或「未安装高德地图」。没有位置则无操作。 |
| 颜色 | 本条卡片的颜色，存在条目上并随 WebDAV 同步。列表描边跟这条颜色走（已完成时用同色较淡的描边）。没有颜色时仍用主题绿描边。编辑页颜色条可左右滑动选择 |
| 标签 | 可加多个。存在条目上并同步 |
| 作者 | 显示添加者昵称；完成后还会显示是谁完成的 |

已完成的条目只出现在 **已完成** 分类：文字划线，卡片变淡。它们不会出现在 **全部** 或任何标签筛选里。右滑完成会移到「已完成」；在「已完成」里再右滑则取消完成，回到普通列表/标签。

### 手势（列表）

- **点卡片**：打开编辑页。
- **右滑**：完成；若已完成，再右滑则取消完成。
- **左滑**：删除。会再确认一次。删除后，共用该服务器的所有人都会看到这条被删掉（删除是同步的墓碑，不是只在本机消失）。
- 轻扫不够长不会触发完成/删除。

顶栏刷新按钮、以及列表**下拉刷新**，都会做一次**增量** WebDAV 同步（不是整库重下）。顶栏会显示上次成功时间、待上传条数；同步失败可点开看详情。设置里可开关**后台增量同步**（默认开，约每 30 分钟做一次轻量 PROPFIND，低电量时暂停）。设置里也可**导出备份**（entries / files / templates 的 zip，用系统分享保存）。

### 分类与标签

列表上方是 **全部**、已有标签，最后是 **已完成**。**全部**和标签筛选只显示未完成的标记。已完成的只能点 **已完成** 查看。点某个标签只显示带该标签的未完成条目。筛选只看本机已同步下来的列表，不会为此去全量下载。

---

## 同步与协作

- **本地优先**：创建、修改、完成、删除都先写入本机，再上传。
- **增量**：打开应用、下拉刷新、顶栏同步、后台定时同步，都是先 PROPFIND 条目的 ETag，只有变了或新增的 JSON / 附件才会 GET。不会每次把所有内容重新下完。
- **删除**：删除先写墓碑（`deleted: true`）。删除时会尽量去掉本机附件和 WebDAV 上的 `files/{id}/`。超过 30 天的墓碑会在本机和 WebDAV 上清掉。缺文件本身不是删除信号。
- **DNS**：应用里所有 HTTP（WebDAV、Nominatim、GitHub 更新、Coil）都走阿里 DNS DoH：`h3://223.5.5.5/dns-query`（HTTP/3）。解析不到 HTTP/3 时，仍向该 IP 用 HTTPS/2 做 DoH，不用系统 DNS。结果按 TTL 缓存。
- **冲突**：正文、时间、附件、颜色、标签、位置按较新的内容时间合并；完成/删除按较新的状态时间合并。
- 数据在你的 WebDAV 上大致是：

```
{服务器}/{保存目录}/
  entries/{条目id}.json
  files/{条目id}/{附件id}
  templates/{模板id}.json
```

昵称、外观主题只存在本机，不随 WebDAV 同步。

---

## 外观

在 **设置 → 外观** 里改（立刻保存在本机，不必点「保存服务器」）：

| 项 | 默认 |
| --- | --- |
| 顶栏颜色 | 绿 `#0B6E4F` |
| 背景颜色 | 白 `#FFFFFF` |
| + 按钮颜色 | 白 `#FFFFFF`，带阴影 |

卡片本身带阴影，和背景分开。没有条目颜色时描边是绿的；有颜色时描边跟该条颜色走（已完成时同色变淡）。设置里的主题颜色不改每条标记自己的颜色。

颜色可用色板，也可以填十六进制（如 `#0B6E4F`）。

---

## 应用内更新

来源：[GitHub `releases/latest`](https://api.github.com/repos/pipidu/markQ/releases/latest)，安装包必须叫 `MarkQ-{版本}.apk`。

- 打开应用时会静默检查。没有新版本就什么也不弹。
- 有新版本时在应用内下载（进度百分比和速度）。下载后先核对本机签名证书，并在发布页提供 SHA256 时核对哈希；不一致则中文报错并取消安装，**不会**调用 PackageInstaller。
- 设置里也可以点 **检查更新**。
- 设置里 **通过镜像下载更新** 默认开启：按 [GH Proxy](https://gh.4o.pw/docs) 把 GitHub HTTPS 地址接到 `https://gh.4o.pw/` 后面再下载（含 Releases API 和安装包）。关掉则直连 `api.github.com` / `github.com`。
- 若系统禁止未知来源，会提示允许 MarkQ 安装未知应用，返回后继续安装。
- 装完会清掉多余的 APK 缓存。

---

## 版本号

每次改动都会升补丁版本并打 GitHub Release。规则见 [`AGENTS.md`](AGENTS.md)（提交到 `main`、推送、发布 `v{版本}` 和 `MarkQ-{版本}.apk`）。不要另开功能分支或 Pull Request。

---

## English

MarkQ is a team marking / shared checklist app for Android 8+. Shared data lives on **your** WebDAV server (default Nutstore 坚果云 at `https://dav.jianguoyun.com/dav/`, save folder `MarkQ`). There is no MarkQ account.

Everyone needs a **nickname**. Optional **share codes** (`MQ1_…`) fill in the server URL, folder, and credentials; the nickname is still entered locally.

Marks support text, images, files, datetime, location (GPS / last known, default on; address via Nominatim, then Android Geocoder, then coordinates; save still works if permission is denied or geocode times out; tap the address or coords for an in-app 百度/高德 chooser using official lat/lng URIs), a per-entry color, and tags. New images (gallery or camera) can be compressed to WebP (60%, default on) before upload. Camera captures stay in app cache and the temp file is deleted. Tap an image for an in-app pinch-zoom viewer. A notepad button next to + opens templates (preset text, color, tags; datetime still now). Template screens copy `{open-link domain}/t/{id}` for NFC (default `https://markq-openx.4o.pw`; Settings can change it). One open-mode group: open editor (default, no extra query), take photo and save (`?camera=1`), or save immediately (`?save=1`). Camera starts the camera and saves only after a photo; cancel creates nothing. Direct save creates one mark from the template immediately (no camera) and shows it. Opening that page (or `markq://template/{id}`) creates a new mark from that template. Tap a card to edit. Rapid double-tap on Save creates one mark. List search (top-right icon; hidden until tapped) covers text, tags, and author. Swipe right to complete (or uncomplete). Completed marks live only in the Completed category (chip after the last user tag), not in All or tag filters. Swipe left to delete (with confirmation). Pull down to incremental-refresh. Filter the list by tag locally. Settings can export a zip backup and toggle background incremental sync (on by default, about every 30 minutes).

Theme (top bar, background, + button) is stored on the device. Defaults: green bar `#0B6E4F`, white background, white + button with shadow. Card borders follow that mark’s color (muted when completed); uncolored cards keep the green theme border and shadow.

Install `MarkQ-{version}.apk` from [Releases](https://github.com/pipidu/markQ/releases/latest). The app also updates from GitHub Releases in-app (download, verify signing cert and SHA256 when published, then PackageInstaller; no browser). Settings can download those APKs via GH Proxy (`https://gh.4o.pw/` + original GitHub HTTPS URL); that option is on by default.

HTTP clients resolve DNS via AliDNS DoH over HTTP/3 (`h3://223.5.5.5/dns-query`); if H3 is unavailable they retry DoH over HTTPS/2 to that same IP, never system DNS.

Product/sync/release rules: [`AGENTS.md`](AGENTS.md).
