package cn.sysu.kcb.data.repo

import android.content.Context
import java.io.File

object KcbDownloadSnapshot {
    const val FILE_NAME = "kcb-download-snapshot.json"

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = file(context).isFile && file(context).length() > 0L

    fun write(context: Context, json: String) {
        val target = file(context)
        target.writeText(json)
    }

    fun read(context: Context): String? {
        val target = file(context)
        if (!target.isFile) return null
        return target.readText().takeIf { it.isNotBlank() }
    }
}
