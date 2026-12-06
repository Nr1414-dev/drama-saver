package com.dramasaver.app.model

/**
 * Satu drama di daftar Beranda DramaBear.
 *
 * @param id id drama di DramaBear (angka, mis. 10547) — diambil dari URL
 *        poster `/c/<id>.webp` di kartu drama. ID inilah yang dipakai untuk
 *        memanggil API episode `/api/eps/<id>`.
 * @param slug bagian path di link drama (`/drama/<slug>`).
 * @param title judul drama.
 * @param posterUrl URL poster (biasanya `https://dramabear.app/c/<id>.webp`).
 * @param section nama seksi di halaman utama (mis. "New releases", "Romance").
 */
data class DramaItem(
    val id: String,
    val slug: String,
    val title: String,
    val posterUrl: String,
    val section: String,
)
