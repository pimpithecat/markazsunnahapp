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
   - Format: `{ "hadith_id": "matan arab ternormalisasi", ... }`
   - `server/hadith_meta.json.gz`
   - Format: `{ "hadith_id": { "c": "koleksi", "b": "kitab", "n": "nomor" }, ... }`
   - Keduanya dibuat dari korpus aplikasi
     (`app/src/main/assets/prebuilt-hadiths`) oleh `server/build_index.py`.
   - Indeks teks **hanya memuat blok matan**, bukan sanad. Ini mencegah artikel
     cocok hanya karena rantai perawi yang sama.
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
  "version": 5,
  "count": 1207,
  "generated_at": "2026-12-05T10:00:00+00:00",
  "changed": true
}
```

Manifest harus memuat versi syarah:

```json
{"translations":{"in":2,"en":2,"ur":1,"bn":1,"fr":1},"syarah":5}
```

Aplikasi mengambil:

- `https://resources.markazsunnah.com/inventory/versions/resources_versions.json`
- `https://resources.markazsunnah.com/syarah/links.json`

## Cara kerja mapper

Script: `server/syarah_mapper.py`

1. Ambil semua artikel pada bagian yang relevan (paginasi).
2. Ambil detail setiap artikel.
3. Ambil **semua** paragraf Arab dari body artikel, bukan hanya yang terpanjang.
4. Normalisasi: buang harakat/tatweel, samakan alif/ya/ta-marbuta.
5. Cocokkan setiap paragraf dengan **matan** hadis (indeks teks hanya memuat
   blok `matn`; sanad tidak dipakai agar rantai perawi tidak menciptakan link
   palsu):
   - paragraf minimal 20 kata unik,
   - minimal 10 token yang sama,
   - containment ≥ 0.75 (75% kata paragraf ada di matan),
   - jika paragraf hanya mengutip sebagian matan (coverage < 0.20), wajib ada
     minimal 3 token khas (muncul di ≤150 hadis) agar frasa umum/rantai
     perawi tidak lolos,
   - paragraf pendek (8–19 kata) juga boleh cocok bila minimal 85% isinya ada
     di matan, menutupi ≥50% matan, dan punya minimal 3 token khas. Aturan ini
     memulihkan hadis-hadis pendek tanpa membuka jalan bagi rantai perawi.
   Kandidat dicari lewat token yang tidak terlalu umum, lalu diverifikasi
   dengan seluruh himpunan token.
6. Skor artikel = kemiripan teks + fokus artikel + prioritas kategori. Fokus
   mencegah artikel kompilasi panjang mengalahkan artikel syarah yang memang
   membahas hadis itu.
7. **Aturan seri:** artikel berjudul `HADIS KE-N AL-ARBAIN` (termasuk
   `AL-ARBAIN AL-QUDSI`) dipetakan ke hadis nomor N pada kitab seri tersebut.
   Nomor diambil dari judul dan dicocokkan dengan nomor kanonis di
   `hadith_meta.json.gz`; link hanya dibuat jika teks Arab artikel benar-benar
   tumpang tindih dengan hadis itu. Ini bukan daftar manual: artikel baru dalam
   seri yang sama otomatis ikut aturan ini.
8. Satu artikel bisa menghasilkan banyak `hadith_id`.
9. Jika ada beberapa artikel untuk satu hadis, ambil skor tertinggi; link seri
   selalu menang atas link teks biasa.
10. `syarah/overrides.json` digabung terakhir untuk koreksi manual (opsional).
11. Tulis `links.json` secara atomik. Versi di manifest hanya naik jika isi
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

# pakai cache detail artikel (mempercepat uji berulang; bukan untuk produksi)
python3 server/syarah_mapper.py \
  --out-dir /tmp/syarah-test --details-cache /tmp/articles.json
```

Jalankan setelah cron sinkronisasi artikel MarkazSunnah yang sudah ada.
Tidak perlu menambah cron baru jika cron artikel sudah berjalan; cukup panggil
script ini di akhir proses tersebut.

## Regenerasi indeks hadis

Hanya perlu jika korpus hadis aplikasi berubah (tidak direncanakan saat ini).
Membutuhkan `protoc`.

```bash
python3 server/build_index.py
```

Script ini membaca `app/src/main/assets/prebuilt-hadiths/*/corpus.pb.gz`,
menulis ulang `server/hadith_index.json.gz` dan `server/hadith_meta.json.gz`,
dan tidak menyentuh database user.

## Docker (opsional)

```dockerfile
FROM python:3.12-slim
WORKDIR /app
COPY server/syarah_mapper.py server/hadith_index.json.gz server/hadith_meta.json.gz ./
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
- Jika korpus hadis aplikasi berubah, jalankan `server/build_index.py` agar
  indeks teks dan nomor hadis tetap sinkron.
