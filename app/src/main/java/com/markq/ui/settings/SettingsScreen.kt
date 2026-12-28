package com.markq.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.markq.ui.CompactTopAppBar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.sysu.kcb.BuildConfig
import cn.sysu.kcb.R
import cn.sysu.kcb.ui.me.ExpandableCard
import com.markq.core.MarkPrivateDav
import com.markq.core.MarkQLink
import com.markq.ui.appViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    vm: SettingsViewModel = appViewModel(),
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CompactTopAppBar(
                title = stringResource(R.string.settings),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            MarkQSettingsContent(vm)
        }
    }
}

@Composable
fun MarkQSettingsContent(
    vm: SettingsViewModel = appViewModel(),
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }
    var sharedOpen by rememberSaveable { mutableStateOf(true) }
    var privateOpen by rememberSaveable { mutableStateOf(false) }
    var backupOpen by rememberSaveable { mutableStateOf(false) }
    var otherOpen by rememberSaveable { mutableStateOf(false) }
    val sharedSummary = listOf(form.nickname, form.remoteDir.ifBlank { form.url })
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val privateSummary = form.privateDir.ifBlank { MarkPrivateDav.DEFAULT_DIR }
    val backupSummary = if (form.shareCode.isNotBlank()) {
        stringResource(R.string.share_code)
    } else {
        stringResource(R.string.export_backup)
    }

    ExpandableCard(
        title = stringResource(R.string.settings_group_shared),
        summary = sharedSummary,
        expanded = sharedOpen,
        onToggle = { sharedOpen = !sharedOpen },
    ) {
        OutlinedTextField(
            value = form.nickname,
            onValueChange = vm::setNickname,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.nickname)) },
            supportingText = { Text(stringResource(R.string.nickname_required_hint)) },
            isError = form.nicknameError,
            singleLine = true,
        )
        OutlinedButton(onClick = vm::saveNicknameOnly, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save_nickname))
        }
        Text(
            stringResource(R.string.nutstore_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = form.url,
            onValueChange = vm::setUrl,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_url)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.remoteDir,
            onValueChange = vm::setRemoteDir,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.remote_dir)) },
            supportingText = { Text(stringResource(R.string.remote_dir_hint)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.username,
            onValueChange = vm::setUsername,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.username_optional)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.password,
            onValueChange = vm::setPassword,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.password_optional)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Button(onClick = vm::save, enabled = !form.busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save_server))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.background_sync), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.background_sync_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.backgroundSync,
                onCheckedChange = vm::setBackgroundSync,
            )
        }
    }

    ExpandableCard(
        title = stringResource(R.string.settings_group_private),
        summary = privateSummary,
        expanded = privateOpen,
        onToggle = { privateOpen = !privateOpen },
    ) {
        Text(
            stringResource(R.string.private_backup_hint, MarkPrivateDav.DEFAULT_DIR),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = form.privateUrl,
            onValueChange = vm::setPrivateUrl,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.private_webdav_url)) },
            supportingText = { Text(stringResource(R.string.private_webdav_url_hint)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.privateDir,
            onValueChange = vm::setPrivateDir,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.private_dir)) },
            supportingText = { Text(stringResource(R.string.private_dir_hint, MarkPrivateDav.DEFAULT_DIR)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.privateUsername,
            onValueChange = vm::setPrivateUsername,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.private_username)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.privatePassword,
            onValueChange = vm::setPrivatePassword,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.private_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Button(onClick = vm::savePrivateBackup, enabled = !form.busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save_private_backup))
        }
    }

    ExpandableCard(
        title = stringResource(R.string.settings_group_backup),
        summary = backupSummary,
        expanded = backupOpen,
        onToggle = { backupOpen = !backupOpen },
    ) {
        OutlinedButton(
            onClick = { vm.exportBackup(context) },
            enabled = !form.busy && !form.exporting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (form.exporting) {
                    stringResource(R.string.exporting_backup)
                } else {
                    stringResource(R.string.export_backup)
                },
            )
        }
        Text(
            stringResource(R.string.import_backup_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = { importBackup.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
            enabled = !form.busy && !form.importing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (form.importing) {
                    stringResource(R.string.importing_backup)
                } else {
                    stringResource(R.string.import_backup)
                },
            )
        }
        Text(
            stringResource(R.string.share_code_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(form.shareCode, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(form.shareCode)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.copy_share_code)) }
    }

    ExpandableCard(
        title = stringResource(R.string.settings_group_other),
        summary = stringResource(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
        expanded = otherOpen,
        onToggle = { otherOpen = !otherOpen },
    ) {
        Text(
            stringResource(R.string.link_base_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = form.linkBaseUrl,
            onValueChange = vm::setLinkBaseUrl,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.link_base_url)) },
            placeholder = { Text(MarkQLink.DEFAULT_LINK_BASE) },
            singleLine = true,
        )
        Text(
            stringResource(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.github_update_mirror), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.github_update_mirror_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.githubUpdateMirror,
                onCheckedChange = vm::setGithubUpdateMirror,
            )
        }
        OutlinedButton(
            onClick = vm::checkUpdate,
            enabled = !form.checkingUpdate,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                when {
                    form.downloading -> stringResource(R.string.downloading_update)
                    form.checkingUpdate -> stringResource(R.string.checking_updates)
                    else -> stringResource(R.string.check_for_updates)
                },
            )
        }
        if (form.downloading) {
            if (form.downloadIndeterminate) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(
                    progress = { form.downloadPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(
                        R.string.update_download_progress,
                        form.downloadPercent,
                        com.markq.core.ByteFormat.speed(form.downloadBytesPerSec),
                    ),
                )
            }
        }
        val update = form.update
        if (update != null) {
            Text(stringResource(R.string.update_ready, update.version))
            Button(
                onClick = { vm.installUpdate(context) },
                enabled = !form.busy && !form.checkingUpdate,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.update_install)) }
        }
        if (form.message != null) {
            Text(form.message!!)
        }
    }
    Spacer(Modifier.height(8.dp))
}
