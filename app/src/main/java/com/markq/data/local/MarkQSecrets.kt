package com.markq.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class MarkQSecrets(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences by lazy { openPrefs(appContext) }

    fun password(): String = prefs.getString(KEY_SHARED, "").orEmpty()

    fun privatePassword(): String = prefs.getString(KEY_PRIVATE, "").orEmpty()

    fun savePassword(password: String) {
        prefs.edit().putString(KEY_SHARED, password).commit()
    }

    fun savePrivatePassword(password: String) {
        prefs.edit().putString(KEY_PRIVATE, password).commit()
    }

    companion object {
        const val PREFS_NAME = "markq_webdav"
        const val PREFS_PLAIN_NAME = "markq_webdav_plain"
        private const val KEY_SHARED = "webdav_password"
        private const val KEY_PRIVATE = "private_webdav_password"

        private fun openPrefs(context: Context): SharedPreferences = runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrElse {
            context.getSharedPreferences(PREFS_PLAIN_NAME, Context.MODE_PRIVATE)
        }
    }
}

object MarkQSecretMigration {
    data class Result(
        val sharedPassword: String,
        val privatePassword: String,
        val clearSharedPlain: Boolean,
        val clearPrivatePlain: Boolean,
    )

    fun migrate(
        plainShared: String?,
        plainPrivate: String?,
        encryptedShared: String,
        encryptedPrivate: String,
    ): Result {
        val nextShared = encryptedShared.ifBlank { plainShared.orEmpty() }
        val nextPrivate = encryptedPrivate.ifBlank { plainPrivate.orEmpty() }
        return Result(
            sharedPassword = nextShared,
            privatePassword = nextPrivate,
            clearSharedPlain = !plainShared.isNullOrEmpty() || encryptedShared.isNotBlank(),
            clearPrivatePlain = !plainPrivate.isNullOrEmpty() || encryptedPrivate.isNotBlank(),
        )
    }
}
