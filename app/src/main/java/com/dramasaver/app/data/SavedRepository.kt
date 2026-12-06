package com.dramasaver.app.data

import android.os.Environment
import java.io.File

/** Daftar file video yang sudah di-download di folder Download/DramaSaver/. */
object SavedRepository {

    fun folder(): File = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        DownloadHelper.FOLDER,
    )

    private val VIDEO_EXTENSIONS = setOf("mp4", "m3u8", "mkv", "webm")

    /** File video di folder simpan, terbaru dulu. List kosong kalau folder belum ada. */
    fun listSaved(): List<File> {
        val dir = folder()
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in VIDEO_EXTENSIONS }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun delete(file: File): Boolean = file.delete()
}
