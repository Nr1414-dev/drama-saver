# Drama Saver — MVP

Aplikasi Android sederhana untuk menyimpan video drama dari DramaBear.
Bahasa UI: Indonesia. Tema gelap.

- **Nama app:** Drama Saver
- **Package:** `com.dramasaver.app`
- **Teknologi:** Kotlin, Gradle (Kotlin DSL), Jetpack Compose + Material3, OkHttp
- **minSdk 24, targetSdk 34, compileSdk 34**
- **Versi MVP:** 1.0.0-mvp (versionCode 1)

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
        │   ├── MainActivity.kt          # UI utama Compose (2 tab)
        │   ├── model/Episode.kt         # data class episode
        │   ├── data/
        │   │   ├── DramaBearApi.kt      # OkHttp + parsing input + API eps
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
2. Di tab **Cari Episode**, tempel link DramaBear / URL poster / angka ID
   (contoh: `10547`), ketuk **Cari Episode**.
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
