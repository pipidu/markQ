package com.markq.ui.settings

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.sysu.kcb.R
import com.markq.core.MarkQLink
import com.markq.core.NutstoreDav
import com.markq.core.ShareCode
import com.markq.data.MarkRepository
import com.markq.data.UpdateInfo
import com.markq.data.UpdateManager
import com.markq.data.local.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsForm(
    val nickname: String = "",
    val url: String = NutstoreDav.DEFAULT_SERVER,
    val remoteDir: String = NutstoreDav.DEFAULT_DIR,
    val username: String = "",
    val password: String = "",
    val shareCode: String = "",
    val linkBaseUrl: String = MarkQLink.DEFAULT_LINK_BASE,
    val busy: Boolean = false,
    val message: String? = null,
    val update: UpdateInfo? = null,
    val checkingUpdate: Boolean = false,
    val downloading: Boolean = false,
    val downloadPercent: Int = 0,
    val downloadBytesPerSec: Long = 0L,
    val downloadIndeterminate: Boolean = false,
    val nicknameError: Boolean = false,
    val shareCodeDraft: String = "",
    val exporting: Boolean = false,
    val importing: Boolean = false,
    val privateUrl: String = "",
    val privateDir: String = com.markq.core.MarkPrivateDav.DEFAULT_DIR,
    val privateUsername: String = "",
    val privatePassword: String = "",
)

class SettingsViewModel(
    private val repo: MarkRepository,
    private val updates: UpdateManager,
    private val app: Application,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings(),
    )

    private val _form = MutableStateFlow(SettingsForm())
    val form: StateFlow<SettingsForm> = _form.asStateFlow()
    private var hydrated = false

    init {
        viewModelScope.launch {
            repo.settingsFlow.collect { cfg ->
                if (!hydrated) {
                    hydrated = true
                    val url = cfg.webdavUrl.ifBlank { NutstoreDav.DEFAULT_SERVER }
                    val dir = if (cfg.webdavUrl.isBlank()) {
                        cfg.remoteDir.ifBlank { NutstoreDav.DEFAULT_DIR }
                    } else {
                        cfg.remoteDir
                    }
                    _form.update {
                        it.copy(
                            nickname = cfg.nickname,
                            url = url,
                            remoteDir = dir,
                            username = cfg.username,
                            password = cfg.password,
                            shareCode = ShareCode.encode(url, cfg.username, cfg.password, dir),
                            linkBaseUrl = cfg.linkBaseUrl.ifBlank { MarkQLink.DEFAULT_LINK_BASE },
                            privateUrl = cfg.privateUrl,
                            privateDir = cfg.privateDir.ifBlank { com.markq.core.MarkPrivateDav.DEFAULT_DIR },
                            privateUsername = cfg.privateUsername,
                            privatePassword = cfg.privatePassword,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            updates.state.collect { st ->
                _form.update {
                    it.copy(
                        checkingUpdate = st.userInitiated && (st.checking || st.downloading),
                        downloading = st.downloading,
                        downloadPercent = st.progressPercent,
                        downloadBytesPerSec = st.downloadBytesPerSec,
                        downloadIndeterminate = st.downloading && st.downloadTotal <= 0L,
                        update = st.info,
                        message = when {
                            !st.userInitiated -> it.message
                            st.downloading -> app.getString(R.string.downloading_update)
                            st.checking -> app.getString(R.string.checking_updates)
                            st.info != null -> app.getString(R.string.update_ready, st.info.version)
                            else -> st.error ?: it.message
                        },
                    )
                }
            }
        }
    }

    fun setNickname(value: String) = _form.update { it.copy(nickname = value, nicknameError = false) }
    fun setShareCodeDraft(value: String) = _form.update { it.copy(shareCodeDraft = value, message = null) }

    fun applyShareCode() {
        val raw = _form.value.shareCodeDraft
        if (raw.isBlank()) return
        runCatching { ShareCode.decode(raw) }
            .onSuccess { payload ->
                _form.update {
                    val stored = settings.value.nickname
                    it.copy(
                        nickname = com.markq.core.ShareCodeNickname.keepExisting(stored, it.nickname),
                        url = payload.url,
                        remoteDir = payload.remoteDir.ifBlank { it.remoteDir },
                        username = payload.username,
                        password = payload.password,
                        shareCode = ShareCode.encode(
                            payload.url,
                            payload.username,
                            payload.password,
                            payload.remoteDir.ifBlank { it.remoteDir },
                        ),
                        message = app.getString(R.string.share_code_applied),
                    )
                }
            }
            .onFailure {
                _form.update { it.copy(message = app.getString(R.string.error_invalid_share_code)) }
            }
    }
    fun setUrl(value: String) = _form.update {
        it.copy(url = value, shareCode = ShareCode.encode(value, it.username, it.password, it.remoteDir))
    }
    fun setRemoteDir(value: String) = _form.update {
        it.copy(remoteDir = value, shareCode = ShareCode.encode(it.url, it.username, it.password, value))
    }
    fun setUsername(value: String) = _form.update {
        it.copy(username = value, shareCode = ShareCode.encode(it.url, value, it.password, it.remoteDir))
    }
    fun setPassword(value: String) = _form.update {
        it.copy(password = value, shareCode = ShareCode.encode(it.url, it.username, value, it.remoteDir))
    }
    fun setPrivateUrl(value: String) = _form.update { it.copy(privateUrl = value) }
    fun setPrivateDir(value: String) = _form.update { it.copy(privateDir = value) }
    fun setPrivateUsername(value: String) = _form.update { it.copy(privateUsername = value) }
    fun setPrivatePassword(value: String) = _form.update { it.copy(privatePassword = value) }

    fun saveNicknameOnly() {
        val f = _form.value
        if (f.nickname.isBlank()) {
            _form.update {
                it.copy(
                    message = app.getString(R.string.error_nickname_required),
                    nicknameError = true,
                )
            }
            return
        }
        viewModelScope.launch {
            runCatching { repo.saveNickname(f.nickname) }
                .onSuccess { _form.update { it.copy(message = app.getString(R.string.saved), nicknameError = false) } }
                .onFailure { err -> _form.update { it.copy(message = err.message) } }
        }
    }

    fun savePrivateBackup() {
        val f = _form.value
        viewModelScope.launch {
            _form.update { it.copy(busy = true, message = null) }
            runCatching {
                repo.savePrivateBackup(f.privateUrl, f.privateDir, f.privateUsername, f.privatePassword)
            }.onSuccess {
                _form.update { it.copy(busy = false, message = app.getString(R.string.saved)) }
            }.onFailure { err ->
                _form.update { it.copy(busy = false, message = err.message) }
            }
        }
    }

    fun setBarColor(hex: String) {
        viewModelScope.launch { repo.saveTheme(barColor = hex) }
    }

    fun setBackgroundColor(hex: String) {
        viewModelScope.launch { repo.saveTheme(backgroundColor = hex) }
    }

    fun setFabColor(hex: String) {
        viewModelScope.launch { repo.saveTheme(fabColor = hex) }
    }

    fun setBackgroundSync(enabled: Boolean) {
        viewModelScope.launch { repo.setBackgroundSync(enabled) }
    }

    fun setGithubUpdateMirror(enabled: Boolean) {
        viewModelScope.launch { repo.setGithubUpdateMirror(enabled) }
    }

    fun setLinkBaseUrl(value: String) {
        _form.update { it.copy(linkBaseUrl = value) }
        viewModelScope.launch { repo.setLinkBaseUrl(value) }
    }

    fun exportBackup(context: android.content.Context) {
        viewModelScope.launch {
            _form.update { it.copy(exporting = true, message = null) }
            runCatching {
                val zip = repo.exportBackup()
                com.markq.data.BackupExport.share(context, zip)
            }.onSuccess {
                _form.update { it.copy(exporting = false, message = app.getString(R.string.export_ready)) }
            }.onFailure { err ->
                _form.update {
                    it.copy(exporting = false, message = err.message ?: app.getString(R.string.error_export_failed))
                }
            }
        }
    }

    fun importBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            _form.update { it.copy(importing = true, message = null) }
            runCatching { repo.importBackup(uri) }
                .onSuccess {
                    _form.update { it.copy(importing = false, message = app.getString(R.string.import_backup_ready)) }
                }
                .onFailure { err ->
                    _form.update {
                        it.copy(importing = false, message = err.message ?: app.getString(R.string.error_import_failed))
                    }
                }
        }
    }

    fun save() {
        val f = _form.value
        val stored = settings.value.nickname
        val nick = if (f.shareCodeDraft.isNotBlank()) {
            com.markq.core.ShareCodeNickname.keepExisting(stored, f.nickname)
        } else {
            f.nickname
        }
        if (nick.isBlank()) {
            _form.update {
                it.copy(
                    message = app.getString(R.string.error_nickname_required),
                    nicknameError = true,
                )
            }
            return
        }
        val url = f.url.trim().ifBlank { NutstoreDav.DEFAULT_SERVER }
        val dir = f.remoteDir.trim()
        viewModelScope.launch {
            _form.update { it.copy(busy = true, message = null, nicknameError = false, nickname = nick) }
            runCatching {
                repo.saveServer(nick, url, f.username, f.password, dir)
            }.onSuccess {
                _form.update {
                    it.copy(
                        busy = false,
                        url = url,
                        remoteDir = dir,
                        message = app.getString(R.string.saved),
                        shareCode = ShareCode.encode(url, f.username, f.password, dir),
                    )
                }
            }.onFailure { err ->
                _form.update {
                    it.copy(
                        busy = false,
                        message = if (com.markq.core.SyncErrors.isSilent(err)) {
                            app.getString(R.string.saved)
                        } else {
                            err.message
                        },
                    )
                }
            }
        }
    }

    fun checkUpdate() {
        updates.checkNow()
    }

    fun installUpdate(context: android.content.Context) {
        updates.install(context)
        _form.update { it.copy(message = app.getString(R.string.install_prompt_opened)) }
    }
}
