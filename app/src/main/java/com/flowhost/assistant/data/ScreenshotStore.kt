package com.flowhost.assistant.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
        val name = "FH_$stamp.jpg"
        val file = File(directory(), name)
        val temp = File(directory(), "$name.tmp")
        try {
            FileOutputStream(temp).use {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) { "rasm yozilmadi" }
            }
            check(temp.renameTo(file)) { "fayl saqlanmadi" }
        } finally {
            temp.delete()
        }
        // Also drop a copy in the phone's own Gallery, in its own "FlowHost" album, so the
        // screenshots are reachable without opening this app (e.g. to share from Gallery).
        runCatching { copyToGallery(bitmap, name) }
        return file
    }

    private fun copyToGallery(bitmap: Bitmap, name: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FlowHost")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
            context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "FlowHost").apply { mkdirs() }
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        }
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
