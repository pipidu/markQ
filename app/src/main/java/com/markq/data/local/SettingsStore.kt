package com.markq.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import com.markq.core.WebDavHostPrefs

private val Context.settingsDataStore by preferencesDataStore("markq_settings")

data class AppSettings(
    val nickname: String = "",
    val webdavUrl: String = "",
    val remoteDir: String = "",
    val username: String = "",
    val password: String = "",
    val lastSyncEpochMs: Long = 0L,
    val backgroundSync: Boolean = true,
    val githubUpdateMirror: Boolean = true,
    val linkBaseUrl: String = com.markq.core.MarkQLink.DEFAULT_LINK_BASE,
    val barColor: String = com.markq.core.UiThemeDefaults.BAR,
    val backgroundColor: String = com.markq.core.UiThemeDefaults.BACKGROUND,
    val fabColor: String = com.markq.core.UiThemeDefaults.FAB,
    val privateUrl: String = "",
    val privateDir: String = com.markq.core.MarkPrivateDav.DEFAULT_DIR,
    val privateUsername: String = "",
    val privatePassword: String = "",
) {
    val hasNickname: Boolean get() = nickname.isNotBlank()
    val hasServer: Boolean get() = webdavUrl.isNotBlank()
    val isConfigured: Boolean get() = hasNickname && hasServer
    val canUseMarks: Boolean get() = hasNickname
    val collectionUrl: String get() = com.markq.core.NutstoreDav.collectionUrl(webdavUrl, remoteDir)
    val privateCollectionUrl: String
        get() = com.markq.core.MarkPrivateDav.collectionUrl(webdavUrl, remoteDir, privateUrl, privateDir)
    val hasPrivateBackup: Boolean
        get() = privateCollectionUrl.isNotBlank() && (privateUrl.isNotBlank() || hasServer)

    fun toWebDavConfig() = com.markq.data.remote.WebDavConfig(
        baseUrl = collectionUrl,
        username = username,
        password = password,
        davRoot = webdavUrl.ifBlank { collectionUrl },
    )

    fun toPrivateWebDavConfig(): com.markq.data.remote.WebDavConfig? {
        if (!hasPrivateBackup) return null
        val url = privateCollectionUrl
        val root = privateUrl.trim().ifBlank { webdavUrl }.ifBlank { url }
        val user = if (privateUrl.isNotBlank()) privateUsername else username
        val pass = if (privateUrl.isNotBlank()) privatePassword else password
        return com.markq.data.remote.WebDavConfig(
            baseUrl = url,
            username = user,
            password = pass,
            davRoot = root,
        )
    }
}

class SettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.settingsDataStore
    private val boot = appContext.getSharedPreferences("markq_boot", Context.MODE_PRIVATE)
    private val secrets = MarkQSecrets(appContext)
    private val secretTick = MutableStateFlow(0)

    val settings: Flow<AppSettings> = combine(dataStore.data, secretTick) { prefs, _ ->
        AppSettings(
            nickname = prefs[NICKNAME].orEmpty(),
            webdavUrl = prefs[URL].orEmpty(),
            remoteDir = prefs[REMOTE_DIR].orEmpty(),
            username = prefs[USERNAME].orEmpty(),
            password = secrets.password().ifBlank { prefs[PASSWORD].orEmpty() },
            lastSyncEpochMs = prefs[LAST_SYNC] ?: 0L,
            backgroundSync = prefs[BACKGROUND_SYNC] ?: true,
            githubUpdateMirror = prefs[GITHUB_UPDATE_MIRROR] ?: true,
            linkBaseUrl = prefs[LINK_BASE_URL]?.trim()?.takeIf { it.isNotEmpty() }
                ?: com.markq.core.MarkQLink.DEFAULT_LINK_BASE,
            barColor = prefs[BAR_COLOR] ?: com.markq.core.UiThemeDefaults.BAR,
            backgroundColor = prefs[BG_COLOR] ?: com.markq.core.UiThemeDefaults.BACKGROUND,
            fabColor = prefs[FAB_COLOR] ?: com.markq.core.UiThemeDefaults.FAB,
            privateUrl = prefs[PRIVATE_URL].orEmpty(),
            privateDir = prefs[PRIVATE_DIR]?.trim()?.trim('/')?.takeIf { it.isNotEmpty() }
                ?: com.markq.core.MarkPrivateDav.DEFAULT_DIR,
            privateUsername = prefs[PRIVATE_USERNAME].orEmpty(),
            privatePassword = secrets.privatePassword().ifBlank { prefs[PRIVATE_PASSWORD].orEmpty() },
        ).also { writeBoot(it) }
    }

    fun bootSettings(): Pair<Boolean, AppSettings> {
        if (!boot.getBoolean("ready", false)) return false to AppSettings()
        return true to AppSettings(
            nickname = boot.getString("nickname", "").orEmpty(),
            webdavUrl = boot.getString("webdavUrl", "").orEmpty(),
            remoteDir = boot.getString("remoteDir", "").orEmpty(),
            lastSyncEpochMs = boot.getLong("lastSyncEpochMs", 0L),
            backgroundSync = boot.getBoolean("backgroundSync", true),
            githubUpdateMirror = boot.getBoolean("githubUpdateMirror", true),
            linkBaseUrl = boot.getString("linkBaseUrl", "").orEmpty()
                .ifBlank { com.markq.core.MarkQLink.DEFAULT_LINK_BASE },
            barColor = boot.getString("barColor", com.markq.core.UiThemeDefaults.BAR)
                ?: com.markq.core.UiThemeDefaults.BAR,
            backgroundColor = boot.getString("backgroundColor", com.markq.core.UiThemeDefaults.BACKGROUND)
                ?: com.markq.core.UiThemeDefaults.BACKGROUND,
            fabColor = boot.getString("fabColor", com.markq.core.UiThemeDefaults.FAB)
                ?: com.markq.core.UiThemeDefaults.FAB,
            privateUrl = boot.getString("privateUrl", "").orEmpty(),
            privateDir = boot.getString("privateDir", "").orEmpty()
                .ifBlank { com.markq.core.MarkPrivateDav.DEFAULT_DIR },
        )
    }

    private fun writeBoot(settings: AppSettings) {
        boot.edit()
            .putBoolean("ready", true)
            .putString("nickname", settings.nickname)
            .putString("webdavUrl", settings.webdavUrl)
            .putString("remoteDir", settings.remoteDir)
            .putLong("lastSyncEpochMs", settings.lastSyncEpochMs)
            .putBoolean("backgroundSync", settings.backgroundSync)
            .putBoolean("githubUpdateMirror", settings.githubUpdateMirror)
            .putString("linkBaseUrl", settings.linkBaseUrl)
            .putString("barColor", settings.barColor)
            .putString("backgroundColor", settings.backgroundColor)
            .putString("fabColor", settings.fabColor)
            .putString("privateUrl", settings.privateUrl)
            .putString("privateDir", settings.privateDir)
            .apply()
    }

    suspend fun current(): AppSettings {
        migrateSecrets()
        return settings.first().also { writeBoot(it) }
    }

    suspend fun migrateSecrets() {
        val prefs = dataStore.data.first()
        val migrated = MarkQSecretMigration.migrate(
            plainShared = prefs[PASSWORD],
            plainPrivate = prefs[PRIVATE_PASSWORD],
            encryptedShared = secrets.password(),
            encryptedPrivate = secrets.privatePassword(),
        )
        if (migrated.sharedPassword.isNotBlank() && secrets.password() != migrated.sharedPassword) {
            secrets.savePassword(migrated.sharedPassword)
        }
        if (migrated.privatePassword.isNotBlank() && secrets.privatePassword() != migrated.privatePassword) {
            secrets.savePrivatePassword(migrated.privatePassword)
        }
        if (prefs.contains(PASSWORD) || prefs.contains(PRIVATE_PASSWORD)) {
            dataStore.edit { stored ->
                stored.remove(PASSWORD)
                stored.remove(PRIVATE_PASSWORD)
            }
        }
        secretTick.value = secretTick.value + 1
    }

    suspend fun saveServer(
        nickname: String,
        url: String,
        username: String,
        password: String,
        remoteDir: String,
    ) {
        val nick = nickname.trim()
        require(nick.isNotEmpty()) { "nickname" }
        secrets.savePassword(password)
        dataStore.edit { prefs ->
            prefs[NICKNAME] = nick
            prefs[URL] = url.trim()
            prefs[REMOTE_DIR] = remoteDir.trim().trim('/')
            prefs[USERNAME] = username.trim()
            prefs.remove(PASSWORD)
        }
        secretTick.value = secretTick.value + 1
    }

    suspend fun savePrivateBackup(
        url: String,
        dir: String,
        username: String,
        password: String,
    ) {
        secrets.savePrivatePassword(password)
        dataStore.edit { prefs ->
            prefs[PRIVATE_URL] = url.trim()
            prefs[PRIVATE_DIR] = dir.trim().trim('/').ifBlank { com.markq.core.MarkPrivateDav.DEFAULT_DIR }
            prefs[PRIVATE_USERNAME] = username.trim()
            prefs.remove(PRIVATE_PASSWORD)
        }
        secretTick.value = secretTick.value + 1
    }

    suspend fun saveNickname(nickname: String) {
        val nick = nickname.trim()
        require(nick.isNotEmpty()) { "nickname" }
        dataStore.edit { it[NICKNAME] = nick }
    }

    suspend fun saveTheme(
        barColor: String? = null,
        backgroundColor: String? = null,
        fabColor: String? = null,
    ) {
        dataStore.edit { prefs ->
            barColor?.let { prefs[BAR_COLOR] = it }
            backgroundColor?.let { prefs[BG_COLOR] = it }
            fabColor?.let { prefs[FAB_COLOR] = it }
        }
    }

    suspend fun setLastSync(epochMs: Long) {
        dataStore.edit { it[LAST_SYNC] = epochMs }
    }

    suspend fun setBackgroundSync(enabled: Boolean) {
        dataStore.edit { it[BACKGROUND_SYNC] = enabled }
    }

    suspend fun setGithubUpdateMirror(enabled: Boolean) {
        dataStore.edit { it[GITHUB_UPDATE_MIRROR] = enabled }
    }

    suspend fun setLinkBaseUrl(value: String) {
        dataStore.edit { it[LINK_BASE_URL] = value.trim() }
    }

    suspend fun layoutReadyFor(): String? {
        return dataStore.data.first()[LAYOUT_READY_FOR]?.trim()?.takeIf { it.isNotEmpty() }
    }

    suspend fun setLayoutReadyFor(collectionUrl: String?) {
        dataStore.edit { prefs ->
            val value = collectionUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (value == null) prefs.remove(LAYOUT_READY_FOR) else prefs[LAYOUT_READY_FOR] = value
        }
    }

    suspend fun unquotedIfMatchHosts(): Set<String> {
        return WebDavHostPrefs.decode(dataStore.data.first()[UNQUOTED_IF_MATCH_HOSTS])
    }

    suspend fun setUnquotedIfMatchHosts(hosts: Set<String>) {
        dataStore.edit { prefs ->
            val encoded = WebDavHostPrefs.encode(hosts)
            if (encoded.isEmpty()) prefs.remove(UNQUOTED_IF_MATCH_HOSTS) else prefs[UNQUOTED_IF_MATCH_HOSTS] = encoded
        }
    }

    private companion object {
        val NICKNAME = stringPreferencesKey("nickname")
        val URL = stringPreferencesKey("webdav_url")
        val REMOTE_DIR = stringPreferencesKey("webdav_remote_dir")
        val USERNAME = stringPreferencesKey("webdav_username")
        val PASSWORD = stringPreferencesKey("webdav_password")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val BACKGROUND_SYNC = booleanPreferencesKey("background_sync")
        val GITHUB_UPDATE_MIRROR = booleanPreferencesKey("github_update_mirror")
        val LINK_BASE_URL = stringPreferencesKey("link_base_url")
        val BAR_COLOR = stringPreferencesKey("theme_bar_color")
        val BG_COLOR = stringPreferencesKey("theme_background_color")
        val FAB_COLOR = stringPreferencesKey("theme_fab_color")
        val LAYOUT_READY_FOR = stringPreferencesKey("webdav_layout_ready_for")
        val UNQUOTED_IF_MATCH_HOSTS = stringPreferencesKey("webdav_unquoted_if_match_hosts")
        val PRIVATE_URL = stringPreferencesKey("private_webdav_url")
        val PRIVATE_DIR = stringPreferencesKey("private_webdav_dir")
        val PRIVATE_USERNAME = stringPreferencesKey("private_webdav_username")
        val PRIVATE_PASSWORD = stringPreferencesKey("private_webdav_password")
    }
}
