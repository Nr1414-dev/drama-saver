package com.dramasaver.app.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

/**
 * Client API DramaBear.
 *
 * Fakta yang sudah diverifikasi (6 Des 2026, via browser.open):
 * - ID drama = angka di URL poster (`/c/<id>.webp`, contoh Giantess Tribe 10547).
 * - `GET https://dramabear.app/api/eps/<id>` mengembalikan JSON:
 *   `[{"host": "acdn-v-us.stardust-tv.com", "urls": ["...m3u8", ...]}]`
 * - ID 10547 mengembalikan 60 URL, semuanya .m3u8 (bukan .mp4 langsung).
 * - `browser.open` bisa membaca API ini; curl dari VM kena Cloudflare 403.
 */
object DramaBearApi {

    const val API_BASE = "https://dramabear.app/api/eps/"
    const val SITE_BASE = "https://dramabear.app/"

    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    data class EpisodesResult(val host: String, val urls: List<String>)

    /** Hasil parsing input pengguna: id drama + Referer yang dipakai saat download. */
    data class ParsedInput(val dramaId: String, val referer: String)

    /**
     * Menerima tiga format input:
     * - angka ID saja: `10547`
     * - link drama lengkap: `https://dramabear.app/drama/<slug>` (slug biasanya
     *   diakhiri `-<id>`, mis. `...-giantess-tribe-10547`)
     * - URL poster: `https://dramabear.app/c/10547.webp`
     * Mengembalikan null kalau tidak ada ID yang bisa dibaca dari input.
     */
    fun parseInput(raw: String): ParsedInput? {
        val input = raw.trim()
        if (input.isEmpty()) return null

        // Angka saja.
        if (input.all { it.isDigit() }) return ParsedInput(input, SITE_BASE)

        // URL poster /c/<id>.webp
        Regex("/c/(\\d+)").find(input)?.let {
            return ParsedInput(it.groupValues[1], SITE_BASE)
        }

        // Link drama /drama/<slug> — ambil angka di ujung slug.
        Regex("/drama/([^/?#]+)").find(input)?.let {
            val slug = it.groupValues[1]
            val trailing = Regex("(\\d+)$").find(slug)?.groupValues?.get(1)
            if (trailing != null) {
                return ParsedInput(trailing, "https://dramabear.app/drama/$slug")
            }
            return null
        }

        // Fallback: angka terakhir yang muncul di string.
        val last = Regex("\\d+").findAll(input).lastOrNull() ?: return null
        return ParsedInput(last.value, SITE_BASE)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Memanggil API episode. Fungsi ini blocking — panggil dari Dispatchers.IO.
     * Mengembalikan Result gagal dengan pesan yang jelas (bukan crash) kalau:
     * API mengembalikan HTTP error (termasuk 403 Cloudflare), daftar kosong
     * (ID tidak ditemukan), atau tidak ada koneksi.
     */
    fun fetchEpisodes(dramaId: String): Result<EpisodesResult> {
        return try {
            val request = Request.Builder()
                .url(API_BASE + dramaId)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .header("Referer", SITE_BASE)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val extra = if (response.code == 403) {
                        " — kemungkinan diblokir Cloudflare, coba lagi nanti."
                    } else {
                        ""
                    }
                    return Result.failure(
                        Exception("API gagal (HTTP ${response.code})$extra")
                    )
                }
                val body = response.body?.string().orEmpty()
                val arr = JSONArray(body)
                if (arr.length() == 0) {
                    return Result.failure(
                        Exception("ID $dramaId tidak ditemukan (API mengembalikan daftar kosong).")
                    )
                }
                val obj = arr.getJSONObject(0)
                val host = obj.optString("host", "")
                val urlsJson = obj.optJSONArray("urls")
                    ?: return Result.failure(Exception("API tidak mengembalikan daftar episode."))
                val urls = (0 until urlsJson.length()).map { urlsJson.getString(it) }
                if (urls.isEmpty()) {
                    return Result.failure(Exception("ID $dramaId tidak punya episode."))
                }
                Result.success(EpisodesResult(host, urls))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tidak bisa menghubungi dramabear.app: ${e.message}"))
        }
    }
}
