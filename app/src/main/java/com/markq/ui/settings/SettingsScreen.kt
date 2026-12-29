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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

enum class MarkQSettingsPart { SharedWebDav, PrivateWebDav, Backup, Other }

@Composable
fun MarkQSettingsContent(
    vm: SettingsViewModel = appViewModel(),
    parts: Set<MarkQSettingsPart> = MarkQSettingsPart.entries.toSet(),
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var sharedOpen by rememberSaveable { mutableStateOf(false) }
    var privateOpen by rememberSaveable { mutableStateOf(false) }
    var backupOpen by rememberSaveable { mutableStateOf(false) }
    var otherOpen by rememberSaveable { mutableStateOf(false) }
    val sharedSummary = listOf(form.nickname, form.remoteDir.ifBlank { form.url })
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val privateSummary = form.privateDir.ifBlank { MarkPrivateDav.DEFAULT_DIR }
    val backupSummary = stringResource(R.string.export_backup)
    val showAll = parts.containsAll(MarkQSettingsPart.entries.toSet())

    if (showAll) {
        SettingsSectionLabel(stringResource(R.string.sync_section))
    }

    if (MarkQSettingsPart.SharedWebDav in parts) ExpandableCard(
        title = stringResource(R.string.settings_group_shared),
        summary = sharedSummary,
        expanded = sharedOpen,
        onToggle = { sharedOpen = !sharedOpen },
    ) {
        OutlinedTextField(
            value = form.url,
            onValueChange = vm::setUrl,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_url)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.remoteDir,
            onValueChange = vm::setRemoteDir,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_dir)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.username,
            onValueChange = vm::setUsername,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_user)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.password,
            onValueChange = vm::setPassword,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        OutlinedTextField(
            value = form.nickname,
            onValueChange = vm::setNickname,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.nickname)) },
            isError = form.nicknameError,
            singleLine = true,
        )
        Button(onClick = vm::save, enabled = !form.busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.background_sync),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
                checked = settings.backgroundSync,
                onCheckedChange = vm::setBackgroundSync,
            )
        }
        Text(
            stringResource(R.string.share_code),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            stringResource(R.string.share_code_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(form.shareCode, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(form.shareCode)) },
            enabled = form.shareCode.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.copy_share_code)) }
        OutlinedTextField(
            value = form.shareCodeDraft,
            onValueChange = vm::setShareCodeDraft,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.share_code_optional)) },
        )
        OutlinedButton(
            onClick = vm::applyShareCode,
            enabled = !form.busy && form.shareCodeDraft.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.apply_share_code)) }
        if (form.message != null) {
            Text(form.message!!)
        }
    }

    if (MarkQSettingsPart.PrivateWebDav in parts) ExpandableCard(
        title = stringResource(R.string.settings_group_private),
        summary = privateSummary,
        expanded = privateOpen,
        onToggle = { privateOpen = !privateOpen },
    ) {
        Text(
            stringResource(R.string.private_backup_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = form.privateUrl,
            onValueChange = vm::setPrivateUrl,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_url)) },
            singleLine = true,
        )
        Text(
            stringResource(R.string.private_webdav_url_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = form.privateDir,
            onValueChange = vm::setPrivateDir,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_dir)) },
            placeholder = { Text(MarkPrivateDav.DEFAULT_DIR) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.privateUsername,
            onValueChange = vm::setPrivateUsername,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_user)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = form.privatePassword,
            onValueChange = vm::setPrivatePassword,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_field_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Button(onClick = vm::savePrivateBackup, enabled = !form.busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save))
        }
        if (form.message != null) {
            Text(form.message!!)
        }
    }

    if (showAll) {
        SettingsSectionLabel(stringResource(R.string.settings_group_data))
    }

    if (MarkQSettingsPart.Backup in parts) ExpandableCard(
        title = stringResource(R.string.settings_group_backup),
        summary = backupSummary,
        expanded = backupOpen,
        onToggle = { backupOpen = !backupOpen },
    ) {
        MarkQBackupActions(vm)
        if (form.message != null) {
            Text(form.message!!)
        }
    }

    if (showAll) {
        SettingsSectionLabel(stringResource(R.string.tab_markq))
    }

    if (MarkQSettingsPart.Other in parts) ExpandableCard(
        title = stringResource(R.string.settings_group_other),
        summary = stringResource(R.string.link_base_url),
        expanded = otherOpen,
        onToggle = { otherOpen = !otherOpen },
    ) {
        OutlinedTextField(
            value = form.linkBaseUrl,
            onValueChange = vm::setLinkBaseUrl,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.link_base_url)) },
            placeholder = { Text(MarkQLink.DEFAULT_LINK_BASE) },
            singleLine = true,
        )
        if (form.message != null) {
            Text(form.message!!)
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
fun MarkQBackupActions(
    vm: SettingsViewModel = appViewModel(),
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }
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
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
