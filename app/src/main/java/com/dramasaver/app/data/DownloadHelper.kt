package com.dramasaver.app.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

/**
 * Download episode lewat Android DownloadManager.
 *
 * Header Referer wajib: server video DramaBear menolak request tanpa
 * `Referer: https://dramabear.app/drama/<slug>` (catatan kerja sebelumnya).
 * Kalau slug tidak diketahui, dipakai `https://dramabear.app/`.
 *
 * BATASAN JUJUR (lihat juga README): URL episode DramaBear adalah playlist
 * .m3u8, bukan file .mp4. DownloadManager mengunduh file .m3u8 itu apa adanya
 * ke Download/DramaSaver/. File .m3u8 hanya berisi daftar segmen video —
 * MVP ini TIDAK meng-convert .m3u8 menjadi .mp4.
 */
object DownloadHelper {

    const val FOLDER = "DramaSaver"

    data class Progress(val status: Int, val downloadedBytes: Long, val totalBytes: Long) {
        val percent: Int
            get() = if (totalBytes > 0) ((downloadedBytes * 100) / totalBytes).toInt() else 0
        val isDone: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL
        val isFailed: Boolean get() = status == DownloadManager.STATUS_FAILED
        val isRunning: Boolean
            get() = status == DownloadManager.STATUS_RUNNING ||
                status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_PAUSED
    }

    /** Ekstensi dari URL (mis. "m3u8" atau "mp4"); fallback "m3u8". */
    fun fileExtension(url: String): String {
        val path = url.substringBefore("?")
        val ext = path.substringAfterLast(".", "")
        return if (ext.isNotEmpty() && ext.length <= 5 && ext.all { it.isLetterOrDigit() }) {
            ext.lowercase()
        } else {
            "m3u8"
        }
    }

    fun fileName(dramaId: String, episodeNumber: Int, url: String): String =
        "$dramaId-ep$episodeNumber.${fileExtension(url)}"

    /** Mengantre download satu episode. Mengembalikan downloadId DownloadManager. */
    fun enqueue(
        context: Context,
        dramaId: String,
        episodeNumber: Int,
        url: String,
        referer: String,
    ): Long {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(url))
            .addRequestHeader("Referer", referer)
            .addRequestHeader("User-Agent", DramaBearApi.USER_AGENT)
            .setTitle("Drama $dramaId — Ep $episodeNumber")
            .setDescription(url.substringAfterLast("/").take(40))
            .setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "$FOLDER/${fileName(dramaId, episodeNumber, url)}",
            )
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
        return dm.enqueue(request)
    }

    /** Membaca status download terakhir dari DownloadManager. Null kalau ID tidak ada. */
    fun query(context: Context, downloadId: Long): Progress? {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = dm.query(DownloadManager.Query().setFilterById(downloadId))
        cursor.use {
            if (!it.moveToFirst()) return null
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val downloaded = it.getLong(
                it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            )
            val total = it.getLong(
                it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            )
            return Progress(status, downloaded, total)
        }
    }
}
