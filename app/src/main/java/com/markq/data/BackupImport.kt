package com.markq.data

import android.content.Context
import android.net.Uri
import cn.sysu.kcb.R
import com.markq.data.local.AttachmentEntity
import com.markq.data.local.AttachmentStore
import com.markq.data.local.MarkDatabase
import com.markq.data.local.toEntity
import com.markq.data.remote.RemoteEntry
import com.markq.data.remote.RemoteTemplate
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

object BackupImport {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun read(
        context: Context,
        uri: Uri,
        db: MarkDatabase,
        files: AttachmentStore,
    ): Int = withContext(Dispatchers.IO) {
        val entries = LinkedHashMap<String, RemoteEntry>()
        val templates = LinkedHashMap<String, RemoteTemplate>()
        val blobs = LinkedHashMap<Pair<String, String>, ByteArray>()
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { context.getString(R.string.error_import_failed) }
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val item = zip.nextEntry ?: break
                    val name = item.name.trimStart('/')
                    when {
                        name.startsWith("entries/") && name.endsWith(".json") -> {
                            val body = zip.readBytes().toString(Charsets.UTF_8)
                            val remote = json.decodeFromString(RemoteEntry.serializer(), body)
                            entries[remote.id] = remote
                        }
                        name.startsWith("templates/") && name.endsWith(".json") -> {
                            val body = zip.readBytes().toString(Charsets.UTF_8)
                            val remote = json.decodeFromString(RemoteTemplate.serializer(), body)
                            templates[remote.id] = remote
                        }
                        name.startsWith("files/") -> {
                            val parts = name.split('/')
                            if (parts.size >= 3) {
                                blobs[parts[1] to parts[2]] = zip.readBytes()
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }
        }
        if (entries.isEmpty() && templates.isEmpty()) {
            error(context.getString(R.string.error_import_failed))
        }
        var imported = 0
        for (remote in entries.values) {
            val model = remote.toModel()
            db.entries().upsert(model.toEntity(dirty = true, remoteEtag = null))
            val keep = ArrayList<String>()
            for (att in model.attachments) {
                val bytes = blobs[model.id to att.id] ?: continue
                val stored = files.writeBytes(model.id, att.id, bytes)
                db.attachments().upsert(
                    AttachmentEntity(
                        id = att.id,
                        entryId = model.id,
                        name = att.name,
                        mime = att.mime,
                        kind = att.kind,
                        size = stored.size,
                        sha256 = stored.sha256.ifBlank { att.sha256 },
                        localPath = stored.file.absolutePath,
                        dirty = true,
                        remoteEtag = null,
                    ),
                )
                keep += att.id
            }
            if (keep.isEmpty()) {
                db.attachments().deleteForEntry(model.id)
            } else {
                db.attachments().deleteMissing(model.id, keep)
            }
            imported += 1
        }
        for (remote in templates.values) {
            db.templates().upsert(remote.toModel().toEntity(dirty = true, remoteEtag = null))
            imported += 1
        }
        imported
    }
}
