# Markaz Sunnah — Android

Aplikasi Android resmi **Markazsunnah.com**: beranda artikel kajian, pencarian hadis,
pembaca hadis, dan penanda bacaan.

Aplikasi ini merupakan fork dari [SunnahApp](https://github.com/AlfaazPlus/SunnahApp)
oleh Faisal Khan, yang dirilis di bawah lisensi **GPL-3.0**. Seluruh kode pada
repositori ini juga dilisensikan dengan GPL-3.0; lihat [`LICENSE`](LICENSE).

## Status fitur

- **Beranda artikel** — feed artikel terbaru dari WordPress `markazsunnah.com`,
  lengkap dengan gambar utama, kategori, ringkasan, dan tanggal.
- **Detail artikel** — dirender lewat WebView dengan tipografi yang nyaman,
  dukungan teks Arab RTL yang konsisten, tautan keluar, dan tombol bagikan.
- **Kategori artikel** — daftar kategori beserta jumlah artikel; memilih kategori
  otomatis menyertakan seluruh subkategorinya.
- **Pencarian artikel** — `orderby=relevance` plus title boost, sehingga judul
  yang cocok tampil lebih dulu.
- **Bookmark offline artikel** — simpan HTML artikel ke perangkat, buka kembali
  tanpa jaringan, dan kelola dari layar “Artikel Tersimpan”.
- **Video** — postingan video TagDiv/YouTube otomatis dimuat lewat halaman asli
  di WebView dengan dukungan fullscreen.
- **Navigasi** — empat tab dengan ikon saja, dapat digeser (swipe) kiri/kanan.
- **Hadis** — seluruh fitur SunnahApp: koleksi kitab, pembaca hadis, pencarian,
  riwayat baca, penanda, dan koleksi pribadi.
- **Terjemahan hadis Indonesia** — 30.153 hadis dalam Bahasa Indonesia dibundel
  di `assets/translations/in.pb.gz`, diimpor offline saat pengguna memilih
  Bahasa Indonesia.
- **Bahasa Indonesia** — lokalisasi UI lengkap (`values-in`) dan opsi bahasa di
  Settings serta onboarding.
- **Terjemahan hadis mengikuti bahasa** — terjemahan default mengikuti bahasa
  aplikasi/sistem sampai pengguna memilih sendiri.
- **Tema** — mode terang/gelap, warna brand Markaz Sunnah (navy & emas).
- **Deep link internal** — artikel dibuka di layar native, bukan browser.

Fitur berikutnya: notifikasi artikel baru, pencarian hadis lanjutan, dan
integrasi tautan syarah hadis yang lebih terkurasi.

## Build

Prasyarat: JDK 17 dan Android SDK 36.

```bash
./gradlew :app:assembleDebug
```

APK debug dihasilkan di `app/build/outputs/apk/debug/`.

Untuk build release, siapkan keystore dan konfigurasi signing terlebih dahulu.

## Coba di PC (emulator)

Skrip ini menyalakan emulator Android, meng-install APK debug, dan membuka
aplikasi — tanpa perlu HP.

```bash
./scripts/try-on-pc.sh                 # build + boot emulator + install + buka
./scripts/try-on-pc.sh --no-build      # pakai APK yang sudah ada
./scripts/try-on-pc.sh --headless      # tanpa jendela
./scripts/try-on-pc.sh --screenshot    # headless + screenshot ke /tmp
./scripts/try-on-pc.sh --skip-onboarding  # lewati onboarding saat instalasi baru
./scripts/try-on-pc.sh --stop          # matikan emulator
```

Skrip memakai AVD yang sudah ada (termasuk yang dibuat Android Studio di
`~/.config/.android/avd`). Jika belum ada, skrip membuat AVD `markazsunnah`
dari system image x86_64 yang terpasang. Override dengan `MARKAZ_AVD`,
`MARKAZ_IMAGE`, atau `MARKAZ_GPU`.

## Mode dev (build + install otomatis)

`try-on-pc.sh` hanya build sekali lalu install. Untuk pengembangan, gunakan:

```bash
./scripts/dev.sh
./scripts/dev.sh --clear            # hapus data aplikasi dulu
./scripts/dev.sh --skip-onboarding  # lewati onboarding otomatis
```

Setiap perubahan di `app/src` (atau file Gradle) memicu build incremental,
install ulang APK, dan membuka aplikasi kembali. Ini bukan hot reload seperti
`npm run dev`; Android/Compose tidak menyediakannya lewat CLI. Untuk perubahan
UI Compose yang benar-benar live, gunakan **Live Edit** di Android Studio
(buka project, jalankan ke emulator, lalu edit composable — perubahan tampil
tanpa install ulang). Perubahan logika Kotlin tetap butuh rebuild.

## Struktur modul artikel

```
app/src/main/java/com/alfaazplus/sunnah/articles/
├── data/
│   ├── ArticleModels.kt      # DTO WordPress + model UI
│   ├── WordPressApi.kt       # Retrofit client markazsunnah.com/wp-json/wp/v2
│   └── ArticleRepository.kt  # pengambilan artikel, media, kategori
└── ui/
    ├── ArticlesHomeScreen.kt # feed artikel
    ├── ArticleDetailScreen.kt# detail artikel (WebView)
    ├── ArticlesViewModel.kt  # state feed + pagination
    └── ArticleFormatting.kt  # format tanggal
```

Catatan teknis:

- Feed memakai `_fields` agar payload kecil, lalu gambar utama diambil sekaligus
  lewat endpoint `media?include=...` (menghindari `_embed` yang berat).
- Detail artikel memakai `_embed` untuk mendapatkan nama penulis dan gambar utama.
- `applicationId` adalah `com.markazsunnah.app`; namespace Kotlin masih
  `com.alfaazplus.sunnah` agar sinkronisasi dengan upstream tetap mudah.

## Terjemahan hadis Indonesia

`app/src/main/assets/translations/in.pb.gz` berisi 30.153 terjemahan hadis
Indonesia untuk 7 kitab yang dibundel (83,7% dari total hadis di app). Sumber
teksnya adalah `hadith.db` di workspace pengembangan, yang dibangun dari
`fawazahmed0/hadith-api` (Unlicense). Pencocokan ke id hadis app dilakukan lewat
nomor dan teks Arab, karena penomoran Muslim/Malik berbeda dari dataset sumber.

Saat pengguna memilih **Bahasa Indonesia** di Settings/onboarding, worker
menyalin asset ini tanpa internet lalu mengimpor ke Room. Jika korpus hadis
belum pernah diimpor (misalnya pengguna langsung membuka Settings sebelum tab
Hadis), worker mengimpor korpus terlebih dahulu agar foreign key valid.
Judul kitab/bab untuk locale `in` disalin dari metadata Inggris; teks hadisnya
sendiri sudah Indonesia.

### Host resource sendiri

Bundle terjemahan juga dipublikasikan ke branch `resources` repo ini dan
disajikan lewat `raw.githubusercontent.com`. Aplikasi memakai sumber
**“Markaz Sunnah (GitHub)”** secara default; sumber lain (AlfaazPlus, GitHub
upstream, jsDelivr) masih bisa dipilih di Settings. Lihat
[`docs/resource-host.md`](docs/resource-host.md) dan
`scripts/publish-resources.sh`.

## Lisensi dan atribusi

- Kode asli: SunnahApp, Copyright (c) Faisal Khan — GPL-3.0.
- Modifikasi dan fitur Markaz Sunnah: Markazsunnah.com — GPL-3.0.
- Aplikasi ini **open source dan tidak diprivatisasi**; source code versi rilis
  harus tersedia untuk publik.

Sumber data hadis:

- Teks Arab: domain publik.
- Terjemahan inti 7 kitab: [`fawazahmed0/hadith-api`](https://github.com/fawazahmed0/hadith-api)
  (CC0/Unlicense).
- Penambal terjemahan Indonesia: dataset Tazkia/`irsyadulibad` dan mirror
  terkait. Hak cipta terjemahan tetap melekat pada penerjemah asal; cantumkan
  atribusi dan jangan klaim sebagai karya sendiri.
- Nama kitab/bab berbahasa Indonesia diterjemahkan dari metadata Inggris;
  istilah syar'i dipertahankan.
- Rencana lapisan syarah: HadeethEnc (dengan atribusi dan ketentuan mereka).
