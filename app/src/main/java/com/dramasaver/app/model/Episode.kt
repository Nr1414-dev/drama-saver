package com.dramasaver.app.model

/**
 * Satu episode drama dari DramaBear.
 *
 * @param dramaId id drama di DramaBear (angka, mis. 10547).
 * @param number nomor episode (1, 2, ...), sesuai urutan di array `urls` API.
 * @param url link video episode itu. Di DramaBear (dicek 6 Des 2026, ID 10547)
 *        URL ini adalah playlist .m3u8, bukan file .mp4 langsung.
 * @param isM3u8 true kalau URL berakhiran .m3u8.
 */
data class Episode(
    val dramaId: String,
    val number: Int,
    val url: String,
    val isM3u8: Boolean,
)
