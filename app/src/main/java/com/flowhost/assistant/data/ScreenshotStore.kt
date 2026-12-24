package com.flowhost.assistant.data

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ScreenshotStore(private val context: Context) {
    private fun directory(): File = File(context.getExternalFilesDir(null), "FlowHost/Screenshots").apply { mkdirs() }

    fun save(bitmap: Bitmap): File {
        cleanupOldFiles()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val file = File(directory(), "FH_$stamp.jpg")
        val temp = File(directory(), "${file.name}.tmp")
        try {
            FileOutputStream(temp).use {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) { "rasm yozilmadi" }
            }
            check(temp.renameTo(file)) { "fayl saqlanmadi" }
        } finally {
            temp.delete()
        }
        return file
    }

    fun list(): List<File> {
        cleanupOldFiles()
        return directory().listFiles()?.filter { it.isFile && it.extension.lowercase() in listOf("jpg", "jpeg", "png") }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    fun delete(file: File): Boolean {
        val root = directory().canonicalFile
        val target = file.canonicalFile
        if (!target.path.startsWith(root.path + File.separator)) return false
        return target.delete()
    }

    fun cleanupOldFiles() {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        directory().listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.forEach { it.delete() }
    }
}
