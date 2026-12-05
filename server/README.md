# Syarah link automation (server side)

Tujuan: artikel syarah baru di MarkazSunnah otomatis mendapat link ke hadis.
Aplikasi hanya perlu mengunduh `syarah/links.json` dari resource host; tidak
perlu update APK.

## Data yang dibutuhkan

1. **Daftar artikel** dari API MarkazSunnah:
   - `GET https://db.markazsunnah.com/v1/articles?source=markaz&section=syarah-hadis&limit=100&page=1`
   - Bagian yang diproses otomatis: `syarah-hadis`, `syarah-kitab`,
     `fikih-hadis`, `tematik`, `forty`.
   - `ilmu-hadis` tidak diproses otomatis karena banyak artikel definisi yang
     mengutip hadis secara umum dan bisa salah dipetakan. Tambahkan lewat
     `overrides.json` bila memang perlu.
   - Artikel tanpa teks hadis cukup dilewati; artikel tetap tampil di aplikasi
     sebagai artikel biasa.

2. **Detail artikel**:
   - `GET https://db.markazsunnah.com/v1/articles/post%3A8990`
   - `post%3A8990` = ID artikel yang di-URL-encode.

3. **Indeks hadis**:
   - `server/hadith_index.json.gz`
   - Format: `{ "hadith_id": "teks arab ternormalisasi", ... }`
   - Dibuat dari korpus aplikasi (`app/src/main/assets/prebuilt-hadiths`).
   - Tidak perlu database user, bookmark, atau data pribadi.

## Output yang diinginkan

Letakkan di root resource host:

```text
syarah/links.json
syarah/meta.json
inventory/versions/resources_versions.json
```

`links.json`:

```json
{
  "bukhari_urn_100010": {
    "id": 955,
    "title": "HADIS KE-1 AL-ARBAIN: NIAT DALAM BERAMAL, UNTUK APA?",
    "url": "https://markazsunnah.com/niat-dalam-beramal-untuk-apa/"
  }
}
```

`meta.json`:

```json
{
  "version": 1,
  "count": 222,
  "generated_at": "2026-12-05T10:00:00+00:00",
  "changed": true
}
```

Manifest harus memuat versi syarah:

```json
{"translations":{"in":2,"en":2,"ur":1,"bn":1,"fr":1},"syarah":1}
```

Aplikasi mengambil:

- `https://resources.markazsunnah.com/inventory/versions/resources_versions.json`
- `https://resources.markazsunnah.com/syarah/links.json`

## Cara kerja mapper

Script: `server/syarah_mapper.py`

1. Ambil semua artikel pada bagian yang relevan (paginasi).
2. Ambil detail setiap artikel.
3. Ambil teks Arab terpanjang dari body artikel (matan hadis/ayat).
4. Normalisasi: buang harakat/tatweel, samakan alif/ya/ta-marbuta.
5. Bandingkan token dengan indeks hadis:
   - minimal 20 kata Arab pada artikel,
   - minimal 10 token yang sama,
   - containment ≥ 0.75.
6. Satu artikel bisa menghasilkan banyak `hadith_id`.
7. Jika ada beberapa artikel untuk satu hadis, ambil skor tertinggi.
8. `syarah/overrides.json` digabung terakhir untuk koreksi manual (artikel
   tematik yang redaksinya berbeda).
9. Tulis `links.json` secara atomik. Versi di manifest hanya naik jika isi
   `links.json` berubah.

## Menjalankan

```bash
cd /path/ke/markazsunnahapp
python3 server/syarah_mapper.py \
  --out-dir /srv/resources \
  --manifest /srv/resources/inventory/versions/resources_versions.json
```

Opsi uji:

```bash
# hanya satu halaman / satu bagian
python3 server/syarah_mapper.py \
  --sections syarah-hadis --max-pages 1 \
  --out-dir /tmp/syarah-test --dry-run
```

Jalankan setelah cron sinkronisasi artikel MarkazSunnah yang sudah ada.
Tidak perlu menambah cron baru jika cron artikel sudah berjalan; cukup panggil
script ini di akhir proses tersebut.

## Docker (opsional)

```dockerfile
FROM python:3.12-slim
WORKDIR /app
COPY server/syarah_mapper.py server/hadith_index.json.gz ./
ENTRYPOINT ["python3", "syarah_mapper.py"]
```

Contoh cron:

```cron
0 3 * * * docker run --rm -v /srv/resources:/out markaz-syarah-mapper \
  --out-dir /out >> /var/log/markaz-syarah.log 2>&1
```

## Catatan penting

- Jangan menaruh database user di server mapping.
- Artikel yang tidak punya matan/referensi hadis tidak diberi link.
- Artikel yang redaksinya berbeda total perlu `overrides.json`; pencocokan teks
  otomatis tidak boleh menebak terlalu agresif.
- Jika korpus hadis aplikasi berubah (tidak direncanakan saat ini), indeks
  `hadith_index.json.gz` harus dibuat ulang agar ID tetap sama.
