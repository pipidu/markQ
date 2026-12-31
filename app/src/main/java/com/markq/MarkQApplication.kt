package com.markq

import android.app.Application
import android.content.Context
import androidx.room.Room
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.markq.data.MarkRepository
import com.markq.data.UpdateChecker
import com.markq.data.UpdateManager
import com.markq.data.local.AttachmentStore
import com.markq.data.local.MIGRATION_1_2
import com.markq.data.local.MIGRATION_2_3
import com.markq.data.local.MIGRATION_3_4
import com.markq.data.local.MIGRATION_4_5
import com.markq.data.local.MarkDatabase
import com.markq.data.local.PlaceNameResolver
import com.markq.data.local.SettingsStore
import com.markq.data.remote.AliDohDns
import com.markq.data.remote.NominatimGeocoder
import com.markq.data.remote.SyncEngine
import com.markq.data.remote.WebDavClient
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

class AppContainer(app: Application) {
    val http: OkHttpClient = OkHttpClient.Builder()
        .dns(AliDohDns(app))
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val db: MarkDatabase = Room.databaseBuilder(app, MarkDatabase::class.java, "markq.db")
        .addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            com.markq.data.local.MIGRATION_5_6,
            com.markq.data.local.MIGRATION_6_7,
        )
        .build()

    val settings = SettingsStore(app)
    val files = AttachmentStore(app)
    val dav = WebDavClient(http)
    val nominatim = NominatimGeocoder(http, app.cacheDir.resolve("nominatim-cache.json"))
    val places = PlaceNameResolver(app, nominatim)
    val sync = SyncEngine(dav, db.entries(), db.attachments(), db.templates(), db.cursors(), files, settings)
    val repository = MarkRepository(db, settings, files, sync, app)
    val updateChecker = UpdateChecker(http, app, settings)
    val updateManager = UpdateManager(updateChecker, app)
}

/**
 * MarkQ runtime hosted inside the merged application.
 * Settings live in DataStore `markq_settings`; the timetable keeps `kcb_settings`.
 */
object MarkQRuntime : ImageLoaderFactory {
    lateinit var app: Application
        private set
    lateinit var container: AppContainer
        private set
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val isReady: Boolean get() = ::container.isInitialized

    fun init(application: Application) {
        if (isReady) return
        app = application
        container = AppContainer(application)
        container.updateManager.startOnLaunch()
        appScope.launch {
            runCatching { container.settings.migrateSecrets() }
        }
        appScope.launch {
            container.repository.pruneCache(
                keepUpdateApk = container.updateManager.state.value.readyToInstall,
            )
        }
        appScope.launch {
            container.settings.settings.collect { cfg ->
                com.markq.data.remote.BackgroundSyncScheduler.apply(
                    application,
                    cfg.backgroundSync && cfg.hasNickname && (cfg.hasServer || cfg.hasPrivateBackup),
                )
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val application = app
        return ImageLoader.Builder(application)
            .okHttpClient(container.http)
            .memoryCache {
                MemoryCache.Builder(application)
                    .maxSizeBytes(24 * 1024 * 1024)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(application.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(com.markq.data.local.CacheJanitor.MAX_IMAGE_CACHE_BYTES)
                    .build()
            }
            .build()
    }
}

fun Context.markQContainer(): AppContainer = MarkQRuntime.container
