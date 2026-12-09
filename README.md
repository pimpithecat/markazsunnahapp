# MarkazSunnah — Android

Aplikasi Android resmi **Markazsunnah.com**: beranda artikel kajian, widget
**Hadis Hari Ini** di layar utama, pencarian hadis, pembaca hadis, dan penanda
bacaan.

Aplikasi ini merupakan fork dari [SunnahApp](https://github.com/AlfaazPlus/SunnahApp)
oleh Faisal Khan, yang dirilis di bawah lisensi **GPL-3.0**. Seluruh kode pada
repositori ini juga dilisensikan dengan GPL-3.0; lihat [`LICENSE`](LICENSE).

## Status fitur

- **Design System v2.0** — tema resmi MarkazSunnah (Kitab Navy + Sunnah Gold),
  Lusitana/Open Sans, empat font Arab (LPMQ, Noto Naskh, Amiri, Uthman Taha),
  mode terang/gelap, kartu, segmented tab, bottom sheet, skeleton/empty/error
  state, dan adaptive app icon putih bersih.
- **Beranda artikel** — feed artikel terbaru dari WordPress `markazsunnah.com`
  dengan kartu bergaya editorial, kategori Gold Soft, penulis + tanggal, dan
  gambar utama.
- **Detail artikel** — WebView dengan token warna Design System, teks Arab RTL,
  blok dalil bergaya kertas, gambar ber-aspect-ratio stabil, dan tombol bagikan.
- **Kategori artikel** — daftar kategori beserta jumlah artikel; memilih kategori
  otomatis menyertakan seluruh subkategorinya.
- **Pencarian artikel** — `orderby=relevance` plus title boost, sehingga judul
  yang cocok tampil lebih dulu.
- **Bookmark offline artikel** — simpan HTML artikel ke perangkat, buka kembali
  tanpa jaringan, dan kelola dari layar “Artikel Tersimpan”.
- **Widget Hadis Hari Ini** — widget Jetpack Glance responsif 4x2/4x3 (minimum
  4x2, bisa diperbesar vertikal) dengan latar navy–gold, matan tanpa sanad,
  ikon kitab MarkazSunnah, tombol Share di kanan atas, dan ketuk badan widget
  untuk membuka detail hadits. Tersedia 1-tap pin, menu “Widget Layar Utama”,
  serta promo sekali tampil.
- **Video** — postingan video TagDiv/YouTube otomatis dimuat lewat halaman asli
  di WebView dengan dukungan fullscreen.
- **Navigasi** — empat tab dengan ikon saja, dapat digeser (swipe) kiri/kanan.
- **Hadis** — koleksi kitab, pembaca hadis, pencarian, riwayat baca, penanda,
  dan koleksi pribadi.
- **Pencarian Arab** — akurat dengan atau tanpa harakat; multi-kata memakai
  semua kata secara default.
- **Syarah MarkazSunnah** — tautan artikel syarah di reader, termasuk seluruh
  42 hadis Arbain Nawawi. Mapping diperbarui otomatis dari resource host
  (`syarah/links.json`) tanpa update APK.
- **Notifikasi** — artikel baru dicek setiap 15 menit; pengingat hadis harian
  dicek setiap 6 jam dengan pengaman sekali per hari.
- **Terjemahan hadis Indonesia** — 30.153 hadis dalam Bahasa Indonesia dibundel
  di `assets/translations/in.pb.gz`, diimpor offline saat pengguna memilih
  Bahasa Indonesia.
- **Bahasa Indonesia** — lokalisasi UI lengkap (`values-in`) dan opsi bahasa di
  Settings serta onboarding.
- **Terjemahan hadis mengikuti bahasa** — terjemahan default mengikuti bahasa
  aplikasi/sistem sampai pengguna memilih sendiri.
- **Deep link internal** — artikel dan hadis dibuka di layar native, bukan
  browser.

## Design System

Sumber kebenaran ada di [`design-system/`](design-system/):

- `DESIGN.md` — spesifikasi lengkap dan contoh `MarkazTheme.kt`.
- `tokens.json` — warna, tipografi, spasi, radius, dan metrik.
- `design-system.html` — referensi visual komponen terang/gelap.
- `assets/fonts/` dan `assets/img/` — font serta logo resmi.

Implementasi Compose:

- `ui/theme/Color.kt` — `MarkazLightColorScheme`, `MarkazDarkColorScheme`,
  `MarkazExtendedColors`, dan `LocalMarkazColors`.
- `ui/theme/Type.kt` — Lusitana, Open Sans, dan empat font Arab.
- `ui/theme/Shape.kt` / `Dimens.kt` — radius dan metrik 4dp.
- `ui/components/common/MarkazComponents.kt` — segmented tabs, chip, skeleton,
  empty/error state.
- `ui/components/content/MarkazContentComponents.kt` — blok dalil, audio
  mini-player, dan brand lockup.

## Widget Hadis Hari Ini

- Implementasi: `widget/HadithOfTheDayWidget.kt` (Glance), receiver, dan
  `WidgetShareReceiver`.
- Data memakai sumber yang sama dengan kartu Hadis Hari Ini di aplikasi.
- Teks widget memakai matan (tanpa sanad/narrator) dengan fallback aman.
- Pembaruan: saat aplikasi dibuka, dari `HadithOfTheDayWorker`, dan
  `updatePeriodMillis` harian.
- Pin: menu “Widget Layar Utama” + promo satu kali; fallback panduan manual
  lewat `WidgetGuideActivity`.
- Provider: `res/xml/hadith_of_the_day_widget_info.xml` (minimum 4x2,
  `resizeMode="vertical"`).

## Build

Prasyarat: JDK 17 dan Android SDK 36.

```bash
./gradlew :app:assembleDebug
```

APK debug dihasilkan di `app/build/outputs/apk/debug/`.

Untuk build release, siapkan keystore dan konfigurasi signing terlebih dahulu:

```bash
./gradlew :app:testDebugUnitTest
./scripts/release.sh
```

Alur upload ke Google Play (internal lalu closed testing/alpha) dijelaskan di
[`docs/RELEASE-AUTOMATION.md`](docs/RELEASE-AUTOMATION.md).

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
    ├── ArticleCard.kt        # kartu artikel + spacing list bersama
    ├── ArticleListContent.kt # feed kategori/pencarian + state
    ├── SavedArticlesScreen.kt# artikel tersimpan/offline
    ├── ArticleDetailScreen.kt# detail artikel (WebView)
    ├── ArticlesViewModel.kt  # state feed + pagination
    └── ArticleFormatting.kt  # format tanggal
```

Catatan teknis:

- Feed memakai `_embed=1` agar nama penulis tersedia untuk footer kartu; gambar
  utama tetap diambil lewat endpoint `media?include=...`.
- Detail artikel memakai `_embed` untuk mendapatkan nama penulis dan gambar utama.
- `applicationId` adalah `id.markazsunnah.app`; namespace Kotlin masih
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

Bundle terjemahan dipublikasikan ke host sendiri
**`https://resources.markazsunnah.com/`** (source: branch `resources`). Aplikasi
memakai sumber ini secara default; sumber lain (AlfaazPlus, GitHub upstream,
jsDelivr) masih bisa dipilih di Settings. Lihat
[`docs/resource-host.md`](docs/resource-host.md) dan
`scripts/publish-resources.sh`.

## Lisensi dan atribusi

- Kode asli: SunnahApp, Copyright (c) Faisal Khan — GPL-3.0.
- Modifikasi dan fitur MarkazSunnah: Markazsunnah.com — GPL-3.0.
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
