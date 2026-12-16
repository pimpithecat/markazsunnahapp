# Resource host MarkazSunnah

Aplikasi mengambil bundle terjemahan dari **`https://resources.markazsunnah.com/`**.
Sumber file tetap branch `resources` pada repo ini; server menariknya lewat
`git pull`, jadi tidak perlu rebuild aplikasi saat bundle berubah.

## Layout

```
resources/
├── translations/
│   ├── in.pb.gz      # CorpusBundle terjemahan Indonesia (MarkazSunnah)
│   ├── en.pb.gz      # Terjemahan Inggris (diunduh terpisah)
│   ├── ur.pb.gz
│   ├── bn.pb.gz
│   └── fr.pb.gz
├── syarah/
│   ├── links.json    # hadith_id -> artikel syarah (otomatis)
│   └── meta.json
└── inventory/versions/
    ├── resources_versions.json   # versi resource saat ini
    └── app_updates.json          # manifest update aplikasi (kosong dulu)
```

Manifest sekarang juga memuat versi mapping syarah:

```json
{"translations":{"in":2,"ur":1,"bn":1,"fr":1,"en":2},"syarah":5}
```

`resources_versions.json` adalah satu-satunya manifest versi; jangan
menambahkan file manifest kedua.

## Cara publish

```bash
./scripts/publish-resources.sh
```

Skrip menyalin semua `app/src/main/assets/translations/*.pb.gz` ke branch
`resources`, menaikkan versi `in`, lalu push. Setelah versi naik, aplikasi
akan menganggap bundle Indonesia punya update.

Untuk `syarah/links.json`, publish dilakukan oleh VPS: cron
`update-syarah.sh` menjalankan `server/syarah_mapper.py` dan hanya melakukan
commit/push jika isi mapping berubah. Jangan mengedit `links.json` manual.
File `app/src/main/assets/syarah_links.json` adalah fallback offline yang
diregenerasi dari script yang sama.

## Konfigurasi aplikasi

- `ApiConfig.MARKAZ_RESOURCES_ROOT` — `https://resources.markazsunnah.com/`
- `DownloadSourceUtils.getTranslationUrl()` — URL per bahasa
- `ResourceDownloadProxy.MARKAZ` — sumber default (bisa diganti ke
  AlfaazPlus/GitHub/JsDelivr di Settings)
- `ResourceUpdateManager` membaca `inventory/versions/resources_versions.json`
  dari root yang sama
- `SyarahLinkStore` membaca `syarah/links.json` dan memakai versi `syarah`
  pada manifest; file bawaan APK tetap menjadi fallback offline

## Update bundle di server

Domain `https://resources.markazsunnah.com/` sudah aktif. Alur update:

1. `./scripts/publish-resources.sh` → push branch `resources`.
2. Di server: `cd /home/wp/sites/resources.markazsunnah.com && git pull`.
3. Naikkan versi di `inventory/versions/resources_versions.json` (script sudah
   melakukannya untuk `in`).
4. Purge cache Cloudflare untuk file yang berubah.

Header yang dipakai: `.pb.gz` → `Cache-Control: public, max-age=86400`,
`resources_versions.json` → `no-cache`, dan **tanpa `Content-Encoding: gzip`**.

## Lisensi

- Bundle `in.pb.gz` dihasilkan dari dataset internal MarkazSunnah.
- Bundle `ur/bn/fr/en` dimirror dari inventory SunnahApp (proyek GPL-3.0) atau
  dihasilkan dari korpus yang sama. `en.pb.gz` tidak dibundel di APK dan baru
  diunduh saat pengguna memilih terjemahan Inggris.
- Aplikasi ini open source/GPL-3.0 dan tidak diprivatisasi; sertakan atribusi
  sumber data terjemahan di README rilis.
