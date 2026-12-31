# MarkQ agent rules

MarkQ is an Android app for people who keep a timetable and also mark things together. It puts the course timetable, exams, friend timetables, and team marks in one app. Data lives on the user’s own WebDAV server. There are no accounts, and the project does not host user content. Do not invent product features beyond this document and `README.md`. When this file and `README.md` disagree on product scope, follow `README.md`.

Package name is `com.markq.app`. Minimum Android is 8.0 (API 26).

## Product

Bottom navigation has five entries: 课表, 考试, 好友, MarkQ, 我的.

Supported academic-affairs import: 中山大学, 广州大学, 北京师范大学珠海校区. Users can also import JSON or WakeUp files from 「我的 → 通用 → 数据」.

### 课表 / 考试 / 好友

- Home-screen widgets include exams and timetable-pinned marks. 「最近两节课」 mixes upcoming classes with future exams and target-time pinned marks. 「今日课程」 shows a same-day exam line at the top.
- 「课表」 shows the current semester week grid. Imported exams for that week are drawn on the matching weekday and span period cells by the exam’s real start/end clock times, so a 09:30–11:30 exam starts and ends inside the matching cells. Exam cards show the full clock time and place first; the subject name uses leftover space. Stored period numbers are used only when the clock is missing. Tapping an exam card shows its subject, time, and place. 「考试」 lists exams and can add, edit, or delete them. The add button sits at the top-right of the exam top bar. Re-importing from a school keeps manually added exams and exams the user already edited. 「好友」 shows other nicknames’ timetables from the same timetable WebDAV folder, including their exams on the week grid.
- Share the current timetable week (or term overview) and the current exam list as a PNG through the system share sheet. 「课表」 more-menu has 分享课表图片. 「考试」 top bar has a share button. Friend timetable and exam panes can share the same way. JSON export in 「我的」 stays.
- Import timetable and exams from 「我的 → 课程表 → 账号」 after choosing a school and logging in. 「我的 → 通用 → 数据」 can import the selected semester, all semesters, JSON, or WakeUp.
- Timetable nickname and MarkQ nickname are stored separately. Migration mode is off by default; it is turned on by hand on the timetable WebDAV card, and can rename the timetable nickname to one already on the disk. Saving timetable WebDAV settings in migration mode syncs friends once.
- People management keeps 课程表 and MarkQ apart. Deleting a nickname on one side does not touch the other.
- Friend timetable sync: fill address, directory, account, password, and timetable nickname in 「我的 → 同步 → 课程表」, then upload. Other nicknames in that directory appear under 「好友」.
- Timetable WebDAV download asks for confirmation because it overwrites the matching local semester timetable, exams, notes, and adjustments. Before overwrite, save a JSON snapshot in app private storage and show 「撤销上次下载」 while that snapshot exists.
- Timetable WebDAV upload sends the last synced ETag as `If-Match`. A 412 must not silently overwrite: show 「云端有更新」 and let the user download the cloud copy or force-overwrite. Auto-sync records the same conflict instead of forcing.
- Default timetable WebDAV URL: `https://dav.jianguoyun.com/dav/sysukcb/sysukcb.json` (stored in `kcb_settings`).

### MarkQ marks

- Users add mark entries. Content supports text, images, and files. Each entry has a date/time, defaulting to now.
- A mark with a target time can turn on 「到点提醒」 (off by default). At that time a local notification opens the mark. Completing, deleting, restoring, or syncing a change reschedules these reminders.
- Deleted marks stay in 「最近删除」 for 30 days (`TombstoneGc.MAX_AGE_MS`) and can be restored. Restore writes `deleted = false` and a new `statusUpdatedAt` so other devices pick it up. Remote `files/{id}` stay until the tombstone expires.
- Shared marks sync to the MarkQ WebDAV directory. Independent marks stay on the device and back up to the private directory (default `MarkQ-private`). Independent marks must not appear in the shared directory. Share codes carry only the shared directory.
- Adding images offers a compression checkbox (checked by default). When checked, convert to WebP at 60% quality before storing the blob and uploading. When unchecked, store and upload the original.
- Next to image upload, a camera button opens the camera, captures a photo, and does not keep the original on the phone (app cache only; delete the temp capture file). The same WebP checkbox applies to camera photos.
- Save must ignore a rapid second tap until the first save finishes (one mark only).
- Tapping an image on a mark (list thumbnail or editor) opens an in-app viewer with pinch-to-zoom and pan. Back/dismiss returns to the mark.
- Tap a mark card to open its detail/editor (text, images, files, datetime, author, color, tags). Tap is not a swipe. The editor is editable and saves/syncs over WebDAV.
- Next to the + FAB, a notepad button opens mark templates. Users can create a template or add a mark from a template. Templates can preset tags, color, content (text), and other mark fields that make sense; datetime still defaults to now when creating a mark. Persist templates locally and on WebDAV with incremental sync. Copying a template link copies `{base}/t/{id}` for NFC. Default base is `https://markq-openx.4o.pw` (new installs and empty saved values). Settings can still change it. Creating a link offers one open mode in a single group (default 打开编辑, no extra query): 打开编辑, 直接拍照并保存 (`?camera=1`), or 直接保存 (`?save=1`). The Worker page must redirect immediately to `intent://template/{id}` (with `?camera=1` or `?save=1` when present; camera wins if both) `#Intent;scheme=markq;package=com.markq.app;end` (then `markq://template/{id}` if the page is still visible). Do not set `browser_fallback_url`. Opening `?camera=1` starts the camera; the mark is saved only after a photo (WebP default, no original kept) and then shown. Canceling the camera does not create a mark. Opening `?save=1` creates and saves one mark from the template immediately (no camera; datetime now; location default-on; do not block on geocode) and then shows it. The custom scheme still works.
- Pull down on the marks list for incremental WebDAV refresh (not a full download). Show the normal pull-to-refresh indicator.
- In the editor, the color strip scrolls horizontally. That strip must keep those sideways gestures so a parent pager or swipe-to-complete cannot steal them.
- Swipe right marks an item complete. If it is already complete, swipe right uncompletes it. Swipe left deletes. Delete requires a second confirmation. Swipe distance must be high enough that a light flick cannot trigger complete or delete. The complete/delete color and icon must track the finger, and the settle/snap animation must finish. The list shows a visible hint that swipe right completes and swipe left deletes, so the gesture is discoverable without swiping first.
- Each mark has an editable color that is stored on the entry and synced over WebDAV.
- Marks can have tags. Tags are stored on the entry and synced over WebDAV. The list can be filtered by tag locally (on already-synced entries).
- Completed marks appear only in the 「已完成」 category (strikethrough and/or a gray filter). They must not appear in 「全部」 or in any tag filter. Completing a mark moves it there; uncompleting returns it to the normal list and tags. The 「已完成」 chip sits to the right of the last user tag (after 全部 and tags). A mark just completed from 「全部」 or a tag stays on that list (shown completed) until the user changes filter or refreshes, and the UI offers a way to open 「已完成」. After that, it follows the normal filter again. The 「已完成」 filter still shows only completed marks.
- Each mark can attach a location (lat/lng, and a readable place name). Default on when creating or editing. Use GPS or last-known location. Reverse-geocode with Nominatim (OpenStreetMap) using a MarkQ User-Agent, cached and rate-limited; if that fails, Android Geocoder, then raw coordinates. Request runtime location permission; if denied, still allow saving without location. Do not block save waiting for geocode. Location syncs with the entry over WebDAV. Tapping a mark’s location (address or coords) opens an in-app chooser for 百度地图 and 高德地图 only; each is launched with its official lat/lng URI (not an encoded address query). The visible action is labeled as viewing the pin on the map (在地图中查看), because the first 高德 URI is `viewMap` and 百度 uses `map/marker` (show the pin, do not start turn-by-turn). Keep the rest of each app’s URI list as fallback when an earlier URI fails to open. If the chosen app is not installed, tell the user (未安装百度地图 / 未安装高德地图). Do not use a system Intent chooser, Google Maps, or generic `geo:`. If there is no location, do nothing.
- The top/app bar stays compact (short height, no extra vertical padding). Appearance (theme, bar heights, timetable background) lives in 「我的 → 通用 → 外观」.
- Cards stay visually distinct from the screen background.
- Each user must set a MarkQ nickname so markers are distinguishable. Nickname is required on first setup. Shared WebDAV can be configured later if the user only wants independent marks.
- Shared MarkQ WebDAV default: `https://dav.jianguoyun.com/dav/`, save directory default `MarkQ`. Nutstore login uses email and an app password, not the disk login password.
- MarkQ shared and private WebDAV passwords are stored in EncryptedSharedPreferences. On upgrade, migrate any plaintext `markq_settings` password keys and then delete those keys.
- Every shared-mark user action must sync to other users: create, complete, delete.
- App open uses incremental sync only (never a full content re-download).
- Local-first: write locally, then sync. Merges must be conflict-safe when two users change the same entry.

### 「我的」

「我的」 is ordered 通用, 同步, 课程表, MarkQ.

- 通用: 外观; 数据 holds timetable import/export and MarkQ local backup.
- 同步: timetable WebDAV, MarkQ shared directory, and private MarkQ backup each keep their own WebDAV config. MarkQ share codes live on the shared WebDAV card. 人员管理 is here.
- 课程表: school account, reminders, and timetable options.
- MarkQ: remaining MarkQ settings.

### Updates and network

- Auto-update from GitHub Releases. In-app update source: `https://api.github.com/repos/pipidu/markQ/releases/latest`. Settings can download update APKs via GH Proxy (`https://gh.4o.pw/` + original GitHub HTTPS URL); that option is on by default. Unchecked uses github.com / api.github.com directly. After download, check the signing cert and SHA256.
- All app HTTP clients (WebDAV, Nominatim, GitHub updates, Coil) resolve DNS through AliDNS DoH over HTTP/3 at `h3://223.5.5.5/dns-query`. System DNS is not used for those lookups. If HTTP/3 is unavailable, DoH retries over HTTPS/2 to the same IP. Answers are cached by TTL.

### Defaults

| Item | Default | Stored in |
| --- | --- | --- |
| MarkQ WebDAV URL | `https://dav.jianguoyun.com/dav/` | `markq_settings` |
| MarkQ save directory | `MarkQ` | `markq_settings` |
| Private backup directory | `MarkQ-private` | `markq_settings` |
| Open-link host | `https://markq-openx.4o.pw` | `markq_settings` |
| Timetable WebDAV URL | `https://dav.jianguoyun.com/dav/sysukcb/sysukcb.json` | `kcb_settings` |
| Update download mirror | on, prefix `https://gh.4o.pw/` | device settings |

There are no environment variables for app configuration.

## Versioning

- First shipped version is `1.0.0` (`versionCode` `1`).
- On **every** change, bump version by +1 before committing:
  - `markq.versionName` patch +1 (`1.0.0` → `1.0.1` → `1.0.2`)
  - `markq.versionCode` integer +1 (`1` → `2` → `3`)
- Keep those two values in `gradle.properties`. `app/build.gradle.kts` reads them.
- The version bump belongs in the same commit as the change.
- Install identity stays `com.markq.app`, so `versionCode` must stay above `1.0.32` (`33`).

## Git

- After every change, **commit automatically** (include the version bump).
- Commit directly to the default branch `main`. No feature branches. No pull requests.
- “Master” in conversation means this same policy: work on the default branch, not a side branch.
- **Always push to `origin/main` after the commit.** Do not wait for the user to say push.
- If a PR or side branch already exists from earlier work, close/abandon the PR and put the work on `main`.

## Release (after every push)

After every push to `main`:

1. Compile a **release** APK (`:app:assembleRelease`), signed with `app/keystore/markq-release.jks` (passwords in `app/keystore.properties`).
2. Publish a GitHub Release on `pipidu/markQ` so in-app update can find it:
   - Tag: `v{versionName}` (example: `v1.0.0`)
   - Title: `MarkQ {versionName}`
   - Asset filename: `MarkQ-{versionName}.apk` (must match this pattern)
   - Also publish the matching `.sha256` file

In-app update source: `https://api.github.com/repos/pipidu/markQ/releases/latest`. When the settings mirror toggle is on (default), rewrite that lookup and GitHub release asset download URLs as `https://gh.4o.pw/` + original HTTPS URL. Unchecked uses github.com / api.github.com directly. Signing cert + SHA256 checks still run after download.

Before submit, run:

```bash
./gradlew :app:testDebugUnitTest
```

## MarkQ sync format (WebDAV)

The shared MarkQ WebDAV **server** defaults to Nutstore (坚果云): `https://dav.jianguoyun.com/dav/`. The user also sets a **save directory** on that server (default `MarkQ`). Collection root is `{server}/{remoteDir}/`:

```
{server}/{remoteDir}/
  entries/{entryId}.json
  files/{entryId}/{attachId}
  templates/{templateId}.json
```

Entry JSON (`schemaVersion` 1):

```json
{
  "id": "uuid",
  "schemaVersion": 1,
  "occurredAt": "ISO-8601",
  "createdAt": "ISO-8601",
  "contentUpdatedAt": "ISO-8601",
  "statusUpdatedAt": "ISO-8601",
  "text": "string",
  "createdBy": "nickname",
  "updatedBy": "nickname",
  "completed": false,
  "completedBy": null,
  "completedAt": null,
  "deleted": false,
  "deletedBy": null,
  "deletedAt": null,
  "color": "#5B8DEF",
  "tags": ["work"],
  "latitude": 31.2304,
  "longitude": 121.4737,
  "placeName": "上海市黄浦区",
  "attachments": [
    {
      "id": "uuid",
      "name": "photo.jpg",
      "mime": "image/jpeg",
      "kind": "image",
      "size": 0,
      "sha256": "hex"
    }
  ]
}
```

Deletes are **tombstones** (`deleted: true`) so other clients see the removal. Do not rely on missing files as the delete signal.

Template JSON (`schemaVersion` 1) lives at `templates/{id}.json`. Same incremental ETag pull/push and tombstone deletes as entries. Fields: `id`, `name`, `text`, `color`, `tags`, `createdAt`, `contentUpdatedAt`, `statusUpdatedAt`, `createdBy`, `updatedBy`, `deleted*`. Templates do not store datetime or attachments; instantiated marks still default datetime to now.

Independent marks use the same JSON shape on the private directory. They are never written into the shared MarkQ directory.

### Incremental pull (required)

- PROPFIND `entries/` (and `templates/`) for href / ETag / Last-Modified only.
- GET an entry or template JSON only when ETag (or Last-Modified) differs from the locally stored cursor for that path, or the file is new.
- GET an attachment only when the local file is missing or its `sha256` no longer matches the entry JSON.
- Never download every entry/attachment on each open.

### Incremental push

- PUT only locally dirty entries/attachments/templates.
- Use `If-Match` with the last known ETag when present. Send the spelling the server published: a quoted strong tag, or the raw unquoted token when the live `ETag` / `getetag` has no quotes (Nutstore publishes `Etag: <token>` and only that exact `If-Match` matches; the quoted form is a false 412). Retry that spelling once when the opaque tag is unchanged. On a real 412 (live validator differs): GET/PROPFIND to refresh the ETag, merge entry or template JSON, and retry with that ETag. Do not PUT with If-Match removed while the remote resource still exists and still has a validator; if the precondition stays stale, leave the change pending. If the live resource has no validator, PUT without If-Match so a missing ETag cannot leave the upload pending. Never show “Precondition Failed” (or 412) to the user. An attachment 412 must not upload this device’s bytes over the other side’s file. If the bytes differ, keep the remote file and store this device’s bytes as a new attachment. If they match, adopt the remote ETag and do not rewrite the file.
- After a push merge, remote files follow the merged entry. If this device marked the entry deleted but the merged status is newer and not deleted, do not delete that entry’s remote files collection, and do not skip attachment upload because of the pre-merge deleted flag. Delete the files collection only when the merged entry is deleted. Do not delete remote files before that merge.

### Conflict merge

- Content fields (`text`, `occurredAt`, `attachments`, `color`, `tags`, `latitude`, `longitude`, `placeName`) follow newer `contentUpdatedAt`.
- Status fields (`completed*`, `deleted*`) follow newer `statusUpdatedAt`.
- Equal timestamps: deterministic tie-break so clients converge (compare `updatedBy` then payload).

## Share code

MarkQ share code format: `MQ1_` + base64url (no padding) of raw DEFLATE bytes of UTF-8 JSON:

```json
{"u":"https://dav.jianguoyun.com/dav/","d":"MarkQ","l":"username","p":"password"}
```

- `u` (required): WebDAV server URL (Nutstore default `https://dav.jianguoyun.com/dav/`)
- `d` (optional): save directory on that server (default `MarkQ` for new setups)
- `l` / `p` (optional): username and password if needed to join
- Recipients paste the code; the app fills server fields. Nickname is still required locally and is not in the code.
- The settings help (`share_code_help`, Chinese and English) must say the code contains the WebDAV password in plaintext and that handing over the code hands over the disk password. Do not change the `MQ1_` format for that warning.
- Share codes must not carry the private backup directory.

## Worker

Template open pages are served by the Cloudflare Worker in `worker/`. Deploy with `cd worker && npx wrangler deploy`.

## Out of scope

Do not add accounts, cloud vendors that host user content, extra social features beyond timetable friends, or other product surfaces that are not listed here or in `README.md`.
