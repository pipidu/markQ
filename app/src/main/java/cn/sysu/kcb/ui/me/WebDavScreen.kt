package cn.sysu.kcb.ui.me

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.sysu.kcb.data.remote.WebDavClient
import cn.sysu.kcb.ui.AppViewModel
import cn.sysu.kcb.ui.theme.KcbTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebDavScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            KcbTopBar {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                }
                Text("课程表 WebDAV", fontWeight = FontWeight.SemiBold)
            }
        },
    ) { inner ->
        Column(
            Modifier
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            KcbWebDavCard(viewModel, initiallyExpanded = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KcbWebDavCard(viewModel: AppViewModel, initiallyExpanded: Boolean = false) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val webdavBusy by viewModel.webdavBusy.collectAsStateWithLifecycle()
    val webdavHasPassword by viewModel.webdavHasPassword.collectAsStateWithLifecycle()
    val nickError by viewModel.webdavNicknameError.collectAsStateWithLifecycle()
    val webdavConflict by viewModel.webdavConflict.collectAsStateWithLifecycle()
    val hasDownloadSnapshot by viewModel.hasDownloadSnapshot.collectAsStateWithLifecycle()
    var confirmDownload by remember { mutableStateOf(false) }
    var davAddress by remember { mutableStateOf("") }
    var davDir by remember { mutableStateOf("") }
    var davFile by remember { mutableStateOf(WebDavClient.DEFAULT_FILE) }
    var davUser by remember { mutableStateOf("") }
    var davPassword by remember { mutableStateOf("") }
    var davNick by remember { mutableStateOf("") }
    var davAuto by remember { mutableStateOf(true) }
    var shareCode by remember { mutableStateOf<String?>(null) }
    var joinOpen by remember { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val context = LocalContext.current
    fun fileUrl(): String? = runCatching {
        WebDavClient.joinDavLocation(davAddress, davDir, davFile)
    }.onFailure {
        viewModel.showMessage(it.message ?: "WebDAV 地址无效")
    }.getOrNull()
    LaunchedEffect(Unit) {
        viewModel.consumeStaleWebDavNicknameTaken()
    }
    LaunchedEffect(settings.webdavUrl, settings.webdavUser, settings.webdavNickname, settings.webdavAutoSync) {
        val location = runCatching {
            WebDavClient.splitDavLocation(settings.webdavUrl.ifBlank { WebDavClient.DEFAULT_NUTSTORE_FILE_URL })
        }.getOrElse {
            WebDavClient.splitDavLocation(WebDavClient.DEFAULT_NUTSTORE_FILE_URL)
        }
        davAddress = location.address
        davDir = location.dir
        davFile = location.fileName
        davUser = settings.webdavUser
        davNick = settings.webdavNickname
        davAuto = settings.webdavAutoSync
    }
    val summary = listOf(settings.webdavNickname, davDir.ifBlank { settings.webdavUrl })
        .filter { it.isNotBlank() }
        .joinToString(" · ")
        .ifBlank { "未配置" }

    ExpandableCard(
        title = "课程表",
        summary = summary,
        expanded = open,
        onToggle = { open = !open },
    ) {
        OutlinedTextField(
            value = davAddress,
            onValueChange = { davAddress = it },
            label = { Text("地址") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = davDir,
            onValueChange = { davDir = it },
            label = { Text("目录") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = davUser,
            onValueChange = { davUser = it },
            label = { Text("账号") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = davPassword,
            onValueChange = { davPassword = it },
            label = { Text("密码") },
            placeholder = { Text(if (webdavHasPassword) "已保存，留空则不改" else "") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = davNick,
            onValueChange = {
                davNick = it
                viewModel.clearWebDavNicknameError()
            },
            label = { Text("昵称") },
            supportingText = nickError?.let { error -> { Text(error) } },
            isError = nickError != null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                val url = fileUrl() ?: return@Button
                viewModel.saveWebDav(url, davUser, davPassword, davNick, davAuto)
            },
            enabled = !webdavBusy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("保存") }
        ListItem(
            headlineContent = { Text("自动同步") },
            trailingContent = {
                Switch(
                    checked = davAuto,
                    onCheckedChange = { checked ->
                        val url = fileUrl() ?: return@Switch
                        davAuto = checked
                        viewModel.saveWebDav(url, davUser, davPassword, davNick, checked)
                    },
                )
            },
        )
        ListItem(
            headlineContent = { Text("仅 Wi‑Fi 自动同步") },
            trailingContent = {
                Switch(
                    checked = settings.webdavWifiOnly,
                    onCheckedChange = { viewModel.setWebDavWifiOnly(it) },
                )
            },
        )
        ListItem(
            headlineContent = { Text("迁移模式") },
            trailingContent = {
                Switch(
                    checked = settings.webdavMigrationMode,
                    onCheckedChange = { viewModel.setWebDavMigrationMode(it) },
                )
            },
        )
        Text(
            webdavSyncHint(settings.webdavLastSyncAt, settings.webdavLastMessage),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            style = MaterialTheme.typography.bodySmall,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val url = fileUrl() ?: return@Button
                    viewModel.uploadWebDav(url, davUser, davPassword, davNick, davAuto)
                },
                enabled = !webdavBusy && !importing,
            ) { Text(if (webdavBusy) "同步中…" else "上传") }
            Button(
                onClick = { confirmDownload = true },
                enabled = !webdavBusy && !importing,
            ) { Text("下载") }
            if (hasDownloadSnapshot) {
                OutlinedButton(
                    onClick = { viewModel.undoWebDavDownload() },
                    enabled = !webdavBusy && !importing,
                ) { Text("撤销上次下载") }
            }
            Button(
                onClick = {
                    val url = fileUrl() ?: return@Button
                    viewModel.syncFriendsWebDav(url, davUser, davPassword, davNick, davAuto)
                },
                enabled = !webdavBusy && !importing,
            ) { Text("同步好友") }
        }
        Text("分享码", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "分享码包含网盘密码明文，交给对方就等于交出网盘密码。",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodySmall,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val url = fileUrl() ?: return@OutlinedButton
                    runCatching { viewModel.makeWebDavShareCode(url, davUser, davPassword) }
                        .onSuccess { shareCode = it }
                        .onFailure { viewModel.showMessage(it.message ?: "无法生成分享码") }
                },
                enabled = davUser.isNotBlank() && (davPassword.isNotBlank() || webdavHasPassword),
            ) { Text("导出分享码") }
            OutlinedButton(onClick = { joinOpen = true }) { Text("用分享码加入") }
        }
    }
    if (confirmDownload) {
        AlertDialog(
            onDismissRequest = { confirmDownload = false },
            title = { Text("从云端下载课表？") },
            text = { Text("下载会覆盖本机对应学期的课表、考试、便签和调课记录。覆盖前会自动保存一份本机快照，之后可用「撤销上次下载」恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDownload = false
                    val url = fileUrl() ?: return@TextButton
                    viewModel.downloadWebDav(url, davUser, davPassword, davNick, davAuto)
                }) { Text("下载并覆盖") }
            },
            dismissButton = { TextButton(onClick = { confirmDownload = false }) { Text("取消") } },
        )
    }
    if (webdavConflict) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissWebDavConflict() },
            title = { Text("云端有更新") },
            text = { Text("云端课表已经变化。可以下载云端版本，或强制用本机内容覆盖云端。") },
            confirmButton = {
                TextButton(onClick = {
                    val url = fileUrl() ?: return@TextButton
                    viewModel.dismissWebDavConflict()
                    viewModel.downloadWebDav(url, davUser, davPassword, davNick, davAuto)
                }) { Text("下载云端版本") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val url = fileUrl() ?: return@TextButton
                        viewModel.dismissWebDavConflict()
                        viewModel.uploadWebDav(url, davUser, davPassword, davNick, davAuto, force = true)
                    }) { Text("强制覆盖云端") }
                    TextButton(onClick = { viewModel.dismissWebDavConflict() }) { Text("取消") }
                }
            },
        )
    }
    shareCode?.let { code ->
        ExportWebDavShareDialog(
            code = code,
            onCopy = {
                copyShareCode(context, code)
                viewModel.showMessage("已复制，只发给信任的人")
            },
            onDismiss = { shareCode = null },
        )
    }
    if (joinOpen) {
        JoinWebDavShareDialog(
            busy = webdavBusy,
            nicknameError = nickError,
            existingNickname = settings.webdavNickname,
            migrationMode = settings.webdavMigrationMode,
            onJoin = { code, nick ->
                viewModel.joinWebDavShareCode(code, nick) { ok ->
                    if (ok) joinOpen = false
                }
            },
            onNickChange = { viewModel.clearWebDavNicknameError() },
            onDismiss = {
                viewModel.clearWebDavNicknameError()
                joinOpen = false
            },
        )
    }
}

internal fun webdavSyncHint(at: Long, message: String): String {
    if (at <= 0L) return message.ifBlank { "尚未同步" }
    val time = java.time.Instant.ofEpochMilli(at)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDateTime()
        .format(java.time.format.DateTimeFormatter.ofPattern("M/d HH:mm"))
    return if (message.isBlank()) "上次同步 $time" else "上次同步 $time · $message"
}

@Composable
internal fun ExportWebDavShareDialog(
    code: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("WebDAV 分享码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = {},
                    readOnly = true,
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCopy) { Text("复制") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
internal fun JoinWebDavShareDialog(
    busy: Boolean,
    nicknameError: String? = null,
    existingNickname: String = "",
    migrationMode: Boolean = false,
    onJoin: (code: String, nickname: String) -> Unit,
    onNickChange: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val lockedNickname = !migrationMode && existingNickname.trim().isNotEmpty()
    var code by remember { mutableStateOf("") }
    var nick by remember(existingNickname, migrationMode) { mutableStateOf(existingNickname) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("用分享码加入") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("分享码") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nick,
                    onValueChange = {
                        nick = it
                        onNickChange()
                    },
                    label = { Text("课程表昵称") },
                    supportingText = if (nicknameError != null) {
                        { Text(nicknameError) }
                    } else {
                        null
                    },
                    isError = nicknameError != null,
                    readOnly = lockedNickname,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onJoin(code, nick) },
                enabled = !busy && code.isNotBlank() && nick.isNotBlank(),
            ) { Text(if (busy) "加入中…" else "加入") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("取消") }
        },
    )
}

private fun copyShareCode(context: Context, code: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("kcb-webdav", code))
}
