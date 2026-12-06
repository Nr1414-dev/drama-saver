package com.dramasaver.app.data

import com.dramasaver.app.model.DramaItem
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.util.concurrent.TimeUnit

/**
 * Daftar drama untuk tab Beranda — diambil dari HTML halaman DramaBear.
 *
 * HASIL RISET (6 Des 2026, dicek satu per satu via browser.open):
 * - TIDAK ADA API daftar publik. Yang mengembalikan 404:
 *   `/api/list`, `/api/trending`, `/api/foryou`, `/api/search?q=...`.
 *   Satu-satunya endpoint API yang jalan adalah `/api/eps/<id>`.
 * - Karena itu Beranda mem-parse HTML `https://dramabear.app/` (seksi:
 *   New releases, Family Drama, Romance, Billionaire & CEO,
 *   Cheating & Betrayal, Heir & Heiress — terverifikasi dari isi halaman)
 *   ditambah `https://dramabear.app/new` (daftar rilisan baru, 48 judul
 *   saat dicek) untuk daftar yang lebih panjang.
 * - Tiap kartu drama adalah link `<a href="/drama/<slug>">` berisi poster
 *   `<img src="/c/<id>.webp">`. Angka ID di URL poster itulah yang dipakai
 *   untuk memanggil API episode. Kartu tanpa ID di poster dilewati, karena
 *   episodenya tidak bisa dimuat tanpa ID.
 * - Parser ini sengaja defensif (beberapa sumber judul/poster, dedupe
 *   berdasarkan slug): kalau tampilan web DramaBear berubah, yang terjadi
 *   adalah daftar kosong + pesan error yang jelas, bukan crash.
 */
object HomeRepository {

    private const val HOME_URL = "https://dramabear.app/"
    private const val NEW_URL = "https://dramabear.app/new"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** Mengambil HTML satu halaman; null kalau HTTP tidak sukses. */
    private fun fetchHtml(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", DramaBearApi.USER_AGENT)
            .header("Accept", "text/html")
            .header("Referer", DramaBearApi.SITE_BASE)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    /** Judul yang terduplikasi ("JudulJudul") dipotong jadi satu. */
    private fun dedupeTitle(raw: String): String {
        val t = raw.trim()
        if (t.length >= 2 && t.length % 2 == 0) {
            val half = t.substring(0, t.length / 2)
            if (t.substring(t.length / 2) == half) return half
        }
        return t
    }

    /**
     * Parse satu halaman (beranda / /new) menjadi daftar drama, menjaga
     * urutan tampil di halaman. Seksi diambil dari <h2> terdekat sebelumnya.
     */
    private fun parsePage(html: String, baseUri: String, defaultSection: String): List<DramaItem> {
        val doc: Document = Jsoup.parse(html, baseUri)
        val items = LinkedHashMap<String, DramaItem>()
        var section = defaultSection
        for (el in doc.body().select("h2, a[href^=/drama/]")) {
            if (el.tagName() == "h2") {
                val text = el.text().trim()
                if (text.isNotEmpty() && text != "Browse by trope" && text != "Browse by platform") {
                    section = text
                }
                continue
            }
            val slug = el.attr("href")
                .removePrefix("/drama/")
                .substringBefore("?")
                .substringBefore("#")
                .trim()
            if (slug.isEmpty() || slug.contains("/")) continue
            if (items.containsKey(slug)) continue

            val img = el.select("img").firstOrNull()
            val posterRaw = img?.let {
                it.attr("abs:src")
                    .ifBlank { it.attr("abs:data-src") }
                    .ifBlank { it.attr("abs:data-lazy-src") }
                    .ifBlank { it.attr("abs:srcset").substringBefore(" ").substringBefore(",") }
            }.orEmpty()
            // ID drama hanya bisa dibaca dari URL poster /c/<id>.webp.
            val id = Regex("/c/(\\d+)").find(posterRaw)?.groupValues?.get(1) ?: continue

            val title = img?.attr("alt")?.trim()?.takeIf { it.isNotEmpty() }
                ?: dedupeTitle(el.text())
            if (title.isBlank()) continue

            val poster = posterRaw.ifBlank { "https://dramabear.app/c/$id.webp" }
            items[slug] = DramaItem(id, slug, title, poster, section)
        }
        return items.values.toList()
    }

    /**
     * Memuat daftar Beranda: beranda dulu, lalu /new untuk tambahan.
     * Fungsi ini blocking — panggil dari Dispatchers.IO.
     */
    fun fetchHome(): Result<List<DramaItem>> {
        return try {
            val homeHtml = fetchHtml(HOME_URL)
                ?: return Result.failure(
                    Exception(
                        "Tidak bisa memuat dramabear.app (gagal / diblokir Cloudflare). " +
                            "Coba lagi nanti, atau pakai tab Cari Episode."
                    )
                )
            val items = LinkedHashMap<String, DramaItem>()
            for (item in parsePage(homeHtml, HOME_URL, "Rilisan Baru")) {
                items[item.slug] = item
            }
            // /new gagal tidak menggagalkan semuanya — pakai hasil beranda saja.
            try {
                fetchHtml(NEW_URL)?.let { html ->
                    for (item in parsePage(html, NEW_URL, "Rilisan Baru")) {
                        items.putIfAbsent(item.slug, item)
                    }
                }
            } catch (_: Exception) {
                // Abaikan, hasil beranda tetap dipakai.
            }
            val list = items.values.toList()
            if (list.isEmpty()) {
                return Result.failure(
                    Exception(
                        "Daftar drama kosong — tampilan web DramaBear mungkin berubah. " +
                            "Pakai tab Cari Episode dengan link / ID."
                    )
                )
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(Exception("Tidak bisa menghubungi dramabear.app: ${e.message}"))
        }
    }
}
