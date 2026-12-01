# Resource host Markaz Sunnah

Aplikasi mengambil bundle terjemahan dari **branch `resources`** pada repo
`pimpithecat/markazsunnahapp`, disajikan lewat `raw.githubusercontent.com`.
Tidak perlu server sendiri untuk memulai; GitHub bertindak sebagai CDN.

## Layout

```
resources/
├── translations/
│   ├── in.pb.gz      # CorpusBundle terjemahan Indonesia (Markaz Sunnah)
│   ├── ur.pb.gz
│   ├── bn.pb.gz
│   └── fr.pb.gz
└── inventory/versions/
    ├── resources_versions.json   # versi resource saat ini
    └── app_updates.json          # manifest update aplikasi (kosong dulu)
```

`resources_versions.json`:

```json
{"translations":{"in":1,"ur":1,"bn":1,"fr":1}}
```

## Cara publish

```bash
./scripts/publish-resources.sh
```

Skrip menyalin semua `app/src/main/assets/translations/*.pb.gz` ke branch
`resources`, menaikkan versi `in`, lalu push. Setelah versi naik, aplikasi
akan menganggap bundle Indonesia punya update.

## Konfigurasi aplikasi

- `ApiConfig.MARKAZ_RESOURCES_ROOT` — root branch resource
- `DownloadSourceUtils.getTranslationUrl()` — URL per bahasa
- `ResourceDownloadProxy.MARKAZ` — sumber default baru (bisa diganti ke
  AlfaazPlus/GitHub/JsDelivr di Settings)
- `ResourceUpdateManager` membaca `inventory/versions/resources_versions.json`
  dari root yang sama

## Pindah ke domain sendiri

Jika nanti ingin `https://resources.markazsunnah.com/`, cukup:

1. Upload isi branch `resources` ke document root subdomain tersebut
2. Ganti `ApiConfig.MARKAZ_RESOURCES_ROOT` ke
   `https://resources.markazsunnah.com/`
3. Pastikan header cache: `Cache-Control: public, max-age=31536000, immutable`
   untuk file `.pb.gz`, dan `no-cache` untuk `resources_versions.json`

Tidak ada perubahan lain di aplikasi.

## Lisensi

- Bundle `in.pb.gz` dihasilkan dari dataset internal Markaz Sunnah.
- Bundle `ur/bn/fr` dimirror dari inventory SunnahApp (proyek GPL-3.0).
- Aplikasi ini open source/GPL-3.0 dan tidak diprivatisasi; sertakan atribusi
  sumber data terjemahan di README rilis.
