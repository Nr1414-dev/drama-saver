# Drama Saver — MVP

Aplikasi Android sederhana untuk menyimpan video drama dari DramaBear.
Bahasa UI: Indonesia. Tema gelap.

- **Nama app:** Drama Saver
- **Package:** `com.dramasaver.app`
- **Teknologi:** Kotlin, Gradle (Kotlin DSL), Jetpack Compose + Material3, OkHttp, Jsoup, Coil
- **minSdk 24, targetSdk 34, compileSdk 34**
- **Versi MVP:** 1.0.0-mvp (versionCode 1)
- **Versi saat ini:** 1.1.0 (versionCode 2) — lihat bagian v1.1 di bawah.

## v1.1 — Beranda: daftar drama langsung muncul pas buka (6 Des 2026)

Alasan: Hadi komplain v1.0 tidak ada gunanya dibanding buka web langsung —
pas dibuka app cuma menampilkan kolom input kosong ("Kalau gini mah mnding
buka aja webnya"). v1.1 menambahkan tab **Beranda** sebagai halaman utama.

### Riset endpoint daftar (dicek 6 Des 2026, satu per satu)

- **TIDAK ADA API daftar publik.** Yang mengembalikan 404: `/api/list`,
  `/api/trending`, `/api/foryou`, `/api/search?q=...`. Satu-satunya endpoint
  API yang jalan adalah `/api/eps/<id>`.
- **Fallback yang dipakai (jujur): parse HTML halaman utama DramaBear.**
  `HomeRepository` (Jsoup) mengambil `https://dramabear.app/` + halaman
  `https://dramabear.app/new`, lalu membaca kartu drama
  `<a href="/drama/<slug>">` beserta poster `<img src="/c/<id>.webp">`.
  Angka ID di URL poster dipakai untuk memanggil API episode. Kartu tanpa
  ID di poster dilewati (episodenya tidak bisa dimuat tanpa ID).
- Seksi yang terverifikasi dari isi halaman utama: New releases, Family
  Drama, Romance, Billionaire & CEO, Cheating & Betrayal, Heir & Heiress.
  Halaman `/new` saat dicek berisi 48 judul rilisan baru.
- Kalau tampilan web DramaBear berubah, parser mengembalikan daftar kosong
  + pesan error yang jelas — bukan crash, bukan layar hitam.

### Fitur v1.1

1. **Tab Beranda (default saat app dibuka):** otomatis memuat daftar drama
   (loading indicator + pesan error jelas kalau gagal). Tiap item: poster
   (Coil), judul, seksi, dan ID. Dikelompokkan per seksi sesuai urutan di
   halaman utama.
2. **Ketuk drama di Beranda -> langsung ke daftar episode-nya** (tab Cari
   Episode, judul drama tampil di header, bukan cuma "Drama <id>").
3. **Pencarian judul di Beranda:** kolom "Cari judul drama..." memfilter
   daftar yang sudah di-load secara lokal (tidak ada API search).
4. Tab tetap: Beranda (0), Cari Episode (1), Tersimpan (2). Fitur v1.0
   lain (download per episode, Tersimpan, Putar streaming, catatan .m3u8)
   tidak diubah.

### Hasil akhir v1.1 — APK sudah ada (6 Des 2026 ~10:29 WIB)

- Repo: https://github.com/Nr1414-dev/drama-saver (branch main, commit `1b1091c`)
- Workflow GitHub Actions "Build APK (debug)", run ID **47603095488** — **HIJAU
  di percobaan pertama** (tidak ada perbaikan CI yang dibutuhkan).
- **File APK final: `apk-dari-github/DramaSaver.apk`** (11 MB, SHA-256
  `7287bddc09ca1bc136c3303d31f46de455cf06aedab6b4c5754eabed1544ada7`,
  terverifikasi sebagai Android package). Menimpa APK v1.0; hanya hasil
  download yang di-rename dari `app-debug.apk`, isi app tidak diubah.
- Cara install: hapus dulu Drama Saver v1.0 di HP, install APK v1.1 ini.
  Pas dibuka, tab Beranda langsung menampilkan daftar drama.

## API DramaBear (sudah diverifikasi 6 Des 2026)

- ID drama = angka di URL poster (`/c/<id>.webp`, contoh Giantess Tribe 10547).
- `GET https://dramabear.app/api/eps/<id>` mengembalikan JSON:
  `[{"host": "acdn-v-us.stardust-tv.com", "urls": ["...m3u8", ...]}]`
- **ID 10547 dicek langsung: 60 URL, semuanya `.m3u8`** — bukan file .mp4.
  Host: `acdn-v-us.stardust-tv.com`.
- Download / streaming memakai header `Referer: https://dramabear.app/drama/<slug>`
  (kalau slug tidak diketahui, dipakai `https://dramabear.app/`).

## Fitur MVP — hanya ini

1. **Cari Episode:** input menerima link drama lengkap
   (`https://dramabear.app/drama/<slug>`), URL poster (`/c/<id>.webp`),
   atau angka ID saja (contoh: `10547`). Tombol "Cari Episode" memanggil
   API di atas dan menampilkan daftar episode (Ep 1, Ep 2, ...).
   Kalau API gagal / ID tidak ditemukan / kena Cloudflare, tampil pesan
   error yang jelas — bukan layar hitam polos.
2. **Putar (streaming):** tiap episode bisa diputar langsung lewat VideoView
   + MediaController, memakai URL .m3u8-nya dengan header Referer.
   Ini cara nonton yang benar-benar jalan untuk episode DramaBear.
3. **Download:** tiap episode bisa di-download lewat DownloadManager dengan
   header Referer, tersimpan di folder `Download/DramaSaver/` dengan nama
   `<id>-ep<N>.m3u8` (ekstensi mengikuti URL; kalau suatu hari URL-nya
   .mp4, namanya jadi `<id>-ep<N>.mp4`). Progress download tampil sederhana
   (persen + MB terunduh).
4. **Tersimpan:** daftar file video di `Download/DramaSaver/`, bisa diputar
   (VideoView) dan dihapus (ada konfirmasi dulu).
5. **Izin penyimpanan:** app meminta izin baca video saat pertama dibuka
   (READ_MEDIA_VIDEO di Android 13+, READ_EXTERNAL_STORAGE di bawahnya).

## BATASAN JUJUR — baca dulu, ini penting

- **URL episode DramaBear adalah playlist .m3u8, bukan file video .mp4.**
  File `.m3u8` hanya berisi daftar segmen video yang merujuk ke server.
- **MVP ini TIDAK meng-convert .m3u8 menjadi .mp4.** Tombol Download
  menyimpan file playlist .m3u8 itu apa adanya ke `Download/DramaSaver/`.
- **File .m3u8 yang tersimpan umumnya TIDAK bisa diputar offline** —
  segmen videonya tetap ada di server, bukan di HP. Kalau diputar dari
  tab Tersimpan dan gagal, app menampilkan pesan yang menjelaskan hal ini.
- **Untuk nonton, pakai tombol Putar di daftar episode** (streaming .m3u8,
  butuh internet). Itulah jalur yang benar-benar memutar videonya.
- Kalau nanti mau video .mp4 offline beneran, itu butuh downloader HLS
  (unduh semua segmen lalu gabung — biasanya pakai ffmpeg), dan itu DI LUAR
  MVP ini.
- Tidak ada login, tidak ada scraping kuota, tidak ada fitur lain.

## Struktur proyek

```
drama-saver-mvp/
├── settings.gradle.kts
├── build.gradle.kts            # plugin AGP 8.5.2 / Kotlin 2.0.20
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/             # gradle-wrapper.jar + .properties (Gradle 8.7)
├── .github/workflows/build-apk.yml
├── README.md
└── app/
    ├── build.gradle.kts        # Compose BOM 2024.09.00, OkHttp 4.12.0
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml # MainActivity (launcher) + VideoPlayerActivity
        ├── java/com/dramasaver/app/
        │   ├── MainActivity.kt          # UI utama Compose (3 tab: Beranda/Cari/Tersimpan)
        │   ├── model/Episode.kt         # data class episode
        │   ├── model/DramaItem.kt       # data class drama di Beranda (v1.1)
        │   ├── data/
        │   │   ├── DramaBearApi.kt      # OkHttp + parsing input + API eps
        │   │   ├── HomeRepository.kt    # parse HTML beranda + /new (Jsoup, v1.1)
        │   │   ├── DownloadHelper.kt    # DownloadManager + Referer
        │   │   └── SavedRepository.kt   # daftar file Download/DramaSaver/
        │   └── ui/
        │       ├── DramaViewModel.kt    # state + polling progress download
        │       └── VideoPlayerActivity.kt # VideoView + MediaController
        └── res/values/                 # themes, colors, strings
```

## Cara build

### Opsi A — via GitHub Actions (cara yang direkomendasikan)

Build lokal di VM ini **tidak bisa** (Gradle butuh TCP loopback Java yang
dicegat sandbox, error type tag 109 — sudah terbukti di proyek Muse Holder,
jangan diulang). Jalur yang jalan:

1. Repo GitHub `Nr1414-dev/drama-saver`, push seluruh isi folder ini.
2. Buka tab **Actions** di repo — workflow `Build APK (debug)` jalan otomatis
   setiap push ke `main` (atau jalankan manual via **Run workflow**).
3. Setelah selesai, unduh artifact **`drama-saver-debug-apk`** — di dalamnya
   ada `app-debug.apk`.
4. Kirim APK ke HP, buka file-nya di HP, izinkan "Install dari sumber tidak
   dikenal" kalau diminta, lalu install.

### Opsi B — lokal di Android Studio

1. Buka folder ini di Android Studio (Hedgehog atau lebih baru).
2. Biarkan Gradle sync selesai (butuh internet untuk mengunduh dependency).
3. Jalankan **Run ▶** ke emulator / HP, atau **Build → Build App Bundle(s) /
   APK(s) → Build APK(s)** untuk APK debug.

## Cara pakai (di HP)

1. Buka **Drama Saver**, izinkan akses video saat diminta.
2. Tab **Beranda** langsung menampilkan daftar drama — ketuk satu drama
   untuk melihat episode-nya. Atau di tab **Cari Episode**, tempel link
   DramaBear / URL poster / angka ID (contoh: `10547`), ketuk **Cari Episode**.
3. Daftar episode muncul. Ketuk **Putar** untuk nonton streaming, atau
   **Download** untuk menyimpan file-nya ke `Download/DramaSaver/`.
4. Di tab **Tersimpan**, lihat file yang sudah di-download, ketuk **Putar**
   (file .mp4 diputar offline; file .m3u8 umumnya tidak bisa offline —
   lihat batasan di atas) atau **Hapus**.

## Hasil akhir — APK sudah ada (6 Des 2026 ~10:10 WIB)

- Repo: https://github.com/Nr1414-dev/drama-saver (branch main, commit terakhir 2eaed39)
- Workflow GitHub Actions "Build APK (debug)", run ID **47601711078** — **HIJAU**.
- Perbaikan CI yang dibutuhkan sampai hijau (2 putaran): (1) `Modifier.weight`
  di dalam `SearchTab`/`SavedTab` tidak ter-resolve karena fungsi itu bukan
  ColumnScope — diubah jadi `ColumnScope` receiver; (2) `fun setInput`
  bentrok JVM signature dengan setter properti `input` — di-rename jadi
  `updateInput`.
- Build lokal di VM ini tetap tidak dicoba (Gradle butuh TCP loopback Java
  yang dicegat sandbox — sudah terbukti di proyek Muse Holder).
- **File APK final: `apk-dari-github/DramaSaver.apk`** (9,7 MB, SHA-256
  `ad5cc95f1544630861987c3cca983bd455a91bbd2bb2e7ae8cd1dc61cca7b188`,
  terverifikasi sebagai Android package). Hanya hasil download yang
  di-rename dari `app-debug.apk`, isi app tidak diubah.
- Cara install: kirim file `DramaSaver.apk` ke HP, buka file-nya, izinkan
  "Install dari sumber tidak dikenal" kalau diminta, install. Lalu coba
  dengan ID contoh `10547` (Giantess Tribe, 60 episode).
