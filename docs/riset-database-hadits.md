# Riset Database Hadis Berbahasa Indonesia

**Tanggal riset:** 1 Desember 2026
**Konteks:** mencari alternatif yang lebih lengkap/berkualitas daripada
[`irsyadulibad/hadits-database`](https://github.com/irsyadulibad/hadits-database)
untuk aplikasi **markazsunnah** (React Native + WordPress API saat ini).

Semua angka pada dokumen ini **diverifikasi sendiri** dengan mengunduh datasetnya
lalu menghitung baris/hadits — bukan sekadar mengutip README. Perintah verifikasi
ada di bagian akhir.

---

## 1. TL;DR — Rekomendasi

Tidak ada satu dataset Indonesia pun yang lengkap di semua sisi (jumlah kitab +
derajat sahih + bab + sanad + syarah + lisensi jelas + aktif dirawat). Yang paling
mendekati adalah **kombinasi tiga lapis**:

| Lapis | Sumber | Isi terverifikasi | Kenapa |
|---|---|---|---|
| **Inti (kanonik)** | [`fawazahmed0/hadith-api`](https://github.com/fawazahmed0/hadith-api) (+ mirror parquet [`quranlab/hadith`](https://huggingface.co/datasets/quranlab/hadith)) | 7 kitab, **36.391** hadis, Arab + Indonesia, **derajat sahih/hasan/dhaif per perawi**, struktur kitab/bab, penomoran ala sunnah.com | Lisensi **CC0/Unlicense**, aktif (push Juni 2026), endpoint per-hadith, ada `sunnah_url` |
| **Perluasan kitab** | [`edi-mj/hadits-dataset`](https://github.com/edi-mj/hadits-dataset) (mirror CSV dari **hadits.tazkia.ac.id**) atau [`setiajiep/ngaji-core`](https://github.com/setiajiep/ngaji-core) | Tazkia: **14 kitab, 67.002** hadis, 0 terjemahan kosong · ngaji-core: **18 kitab, 77.906** hadis (tapi **11,1% terjemahan kosong**) | Menambal kitab yang absen di fawazahmed0: Ahmad, Darimi, Syafi'i, Riyadhus Shalihin, dll. |
| **Syarah / penjelasan** | [`HadeethEnc.com`](https://hadeethenc.com) (bulk: config `hadeethenc-id` di quranlab) | **2.997** hadis pilihan, tiap hadis: teks ID, teks Arab, **derajat**, **penjelasan/syarah**, **poin pelajaran**, rujukan | Kualitas ilmiah paling tinggi per-hadis; sumber IslamHouse/Kementerian Agama Saudi |

**Kalau hanya boleh pilih satu:** `fawazahmed0/hadith-api`.
**Kalau targetnya "selengkap mungkin" dan siap kerja ekstra:** `ngaji-core` (18 kitab),
tapi wajib mengisi 8.636 terjemahan kosong dan problem lisensi belum jelas.

---

## 2. Kondisi dataset contoh (irsyadulibad/hadits-database)

| Aspek | Temuan |
|---|---|
| Cakupan | 12 file SQL, total **65.191** hadis (Bukhari 7.008, Muslim 5.362, Ahmad 26.363, dll.) |
| **Cacat utama** | **Riyadhus Shalihin hanya 372 hadis** — padahal kitab aslinya ±1.896. Dataset ini terpotong, bukan lengkap. |
| Sumber | `carihadis.com` — **domainnya sekarang sudah mati** (redirect ke halaman parkir/lander). Jadi dataset ini tidak mungkin di-update dari sumbernya. |
| Format | Dump phpMyAdmin (MariaDB) tahun 2020. Tabel: `id, kitab, arab, terjemah`. |
| Metadata | Tidak ada derajat sahih, tidak ada bab, tidak ada sanad, tidak ada takhrij. Kolom `kitab` isinya cuma nama kitab (mis. `shahih_bukhari`), bukan judul bab. |
| Penomoran | Gaya **"9 imam"** (Bukhari 7.008) — beda dengan penomoran sunnah.com (7.589). |
| Aktif? | Commit terakhir Agustus 2021. |

Kesimpulan: repo ini oke sebagai *starter*, tetapi **bukan** database yang lengkap
dan sudah yatim (sumber mati, tidak dirawat).

---

## 3. Peta besar: tiga "keluarga data" hadis Indonesia

Hampir semua produk hadis Indonesia memakai salah satu dari tiga jalur ini. Penting
dipahami karena **penomorannya tidak kompatibel**.

### Keluarga A — korpus "Ensiklopedi Hadits 9 Imam" (penomoran 9-imam)
Dipakai oleh: `hadits.in`, `tafsirq.com/hadits`, `carihadis.com` (alm.),
`hadits.tazkia.ac.id`, dan turunannya (`gadingnst`, `renomureza`, `superXdev`,
`irsyadulibad`, `edi-mj`).

- Bukhari = **7.008**, Muslim = **5.362**, Ahmad = 15.070 (versi ringkas) atau 26.363 (versi penuh).
- Gaya terjemahan khas: `Telah menceritakan kepada kami [Al Humaidi Abdullah bin Az Zubair] dia berkata, ...`
- Kelebihan: banyak kitab (sampai 14 di Tazkia), terjemahan konsisten satu korpus.
- Kekurangan: **tidak ada derajat hadis**, tidak ada sanad terpisah, lisensi tidak jelas.

### Keluarga B — jalur sunnah.com (penomoran sunnah.com)
Dipakai oleh: `fawazahmed0/hadith-api` → `quranlab/hadith` → `ngaji-core` (untuk 7 kitab inti).

- Bukhari = **7.589/7.593**, Muslim = **7.563**, Abu Dawud = 5.274.
- Kelebihan: **ada `grades`** (Al-Albani, Abu Ghuddah, Zubair Ali Zai, dll.), `sections`
  (kitab/bab) lengkap dengan rentang nomor, ada edisi Arab berharakat **dan** tanpa harakat
  (memudahkan pencarian), ada URL sunnah.com per hadis.
- Kekurangan: hanya 7 kitab; **tidak ada** Ahmad, Darimi, Syafi'i, Riyadhus Shalihin,
  Arba'in Nawawi, Hadis Qudsi (versi Indonesia).

### Keluarga C — HadeethEnc (kurasi + syarah)
- **2.997** hadis dalam bahasa Indonesia (dari ±4.000 total), masing-masing dengan:
  `title`, `hadeeth` (ID), `attribution` (mis. "Muttafaq 'alaih"), `grade`,
  `explanation` (syarah ID), `hints` (poin pelajaran), `categories`, plus versi Arab.
- Ini **bukan** pengganti database kitab — ini lapisan penjelasan. Nilainya justru
  paling tinggi untuk fitur "hadis hari ini + penjelasan + pelajaran".

### Di luar itu (Arab saja, untuk pengayaan)
- [`emadjumaah/hadith-kg`](https://huggingface.co/datasets/emadjumaah/hadith-kg) — **715.790 hadis,
  425 koleksi klasik, 577.024 rantai sanad, 49.819 biografi perawi, 127.863 penilaian
  jarh wa ta'dil**, SQLite, **CC BY 4.0**. Ini "mesin takhrij" — sangat kuat untuk
  melengkapi data Indonesia dengan sanad & penilaian perawi.
- [`mhashim6/Open-Hadith-Data`](https://github.com/mhashim6/Open-Hadith-Data) — matn Arab
  Musnad Ahmad & Darimi, lisensi ODbL/DbCL (justru dua kitab yang absen di fawazahmed0).
- `sunnah.com` — otoritatif, tapi **tidak menyediakan terjemahan Indonesia**; ToS-nya
  melarang scraping/redistribusi massal.
- **Aplikasi proprietary** (mis. "Ensiklopedi Hadits" Lidwa Pusaka, aplikasi desktop
  HaditsSoft) menyediakan 9 imam + syarah, tetapi datanya **tidak terbuka** dan tidak
  bisa dipakai sebagai sumber — hanya sebagai pembanding fitur.

---

## 4. Perbandingan angka per kitab (terverifikasi)

| Kitab | irsyadulibad | Tazkia (edi-mj) | ngaji-core | fawazahmed0 | hadits.in / gadingnst |
|---|---:|---:|---:|---:|---:|
| Shahih Bukhari | 7.008 | 7.008 | 7.593 | 7.589 | 7.008 |
| Shahih Muslim | 5.362 | 5.362 | 7.563 | 7.563 | 5.362 |
| Sunan Abu Dawud | 4.590 | 4.590 | 5.274 | 5.274 | 4.590 |
| Jami' Tirmidzi | 3.891 | 3.891 | 3.998 | 3.998 | 3.891 |
| Sunan Nasa'i | 5.662 | 5.662 | 5.765 | 5.765 | 5.662 |
| Sunan Ibnu Majah | 4.332 | 4.332 | 4.343 | 4.343 | 4.332 |
| Musnad Ahmad | 26.363 | 26.363 | 26.363 | – | 15.070 |
| Muwatta Malik | 1.594 | 1.595 | 1.860 | 1.859 | 1.594 |
| Sunan Darimi | 3.367 | 3.367 | 3.406 | – | 3.367 |
| Musnad Syafi'i | 1.800 | 1.800 | 1.800 | – | – |
| Riyadhus Shalihin | **372** ⚠️ | – | 1.896 | – | – |
| Sunan Daruquthni | – | 4.790 | – | – | – |
| Shahih Ibnu Khuzaimah | – | 1.808 | – | – | – |
| Shahih Ibnu Hibban | – | 2.769 ⚠️ | – | – | – |
| Al-Mustadrak | – | 673 ⚠️ | – | – | – |
| Bulughul Maram | – | – | 1.767 | – | – |
| Misykatul Mashabih | – | – | 4.428 | – | – |
| Al-Adab Al-Mufrad | – | – | 1.326 | – | – |
| Syamail Muhammadiyah | – | – | 402 | – | – |
| Arba'in Nawawi | – | – | 42 | – | – |
| Hadis Qudsi 40 | – | – | 40 | – | – |
| Arba'in Syah Waliyullah | – | – | 40 | – | – |
| **TOTAL** | **65.191** | **67.002** | **77.906** | **36.391** | **50.866** |

⚠️ = kitab terpotong/tidak lengkap (Riyadhus 372 dari ±1.896; Mustadrak 673 dari ±8.800;
Ibnu Hibban 2.769 dari ±7.500).

---

## 5. Tabel keputusan lengkap

| Proyek | Kitab | Jumlah ID | Arab | Derajat | Bab | Sanad | Lisensi | Format | Aktif | Catatan |
|---|---|---:|---|---|---|---|---|---|---|---|
| **fawazahmed0/hadith-api** | 7 | 36.391 | ✅ (2 versi) | ✅ per perawi | ✅ + rentang nomor | ❌ (menyatu di teks) | **CC0/Unlicense** | JSON + CDN API | ✅ 2026 | Paling rapi & aman; kurang kitab |
| **quranlab/hadith** (HF) | 7 + HadeethEnc | 36.391 + 2.997 | ✅ | ✅ | ✅ `book_number`, `in_book_number` | ❌ | "other", campur per baris | Parquet | ✅ | Repack paling enak untuk data science; ada `sunnah_url` |
| **ngaji-core** | 18 | **77.906** | ✅ | ❌ | ⚠️ judul bab sering Arab | ❌ | ❌ tidak ada | SQLite FTS5 (342 MB) | ✅ 2026 | Terlengkap, tapi **11,1% terjemahan kosong** (Darimi 100% kosong) |
| **Tazkia / edi-mj** | 14 | 67.002 | ✅ | ❌ | ❌ (per nomor) | ❌ | ❌ (non-komersial, atribusi) | CSV | ✅ | 0 terjemahan kosong; 2 kitab parsial |
| **hadits.in** | 9 | ~50.866 | ✅ | ❌ | ✅ kitab+bab | ❌ | ❌ tertutup | API web | ✅ | API hidup (`/api/cari`, `/api/struktur`), ID+EN |
| **gadingnst/hadith-api** | 9 | ~50.866 | ✅ | ❌ | ❌ | ❌ | MIT (kode) | JSON | ⚠️ 2023 | 408★; sumber `tafsirq.com` |
| **renomureza/hadis-api-id** | 9 | ~50.866 | ✅ | ❌ | ❌ | ❌ | MIT (kode) | JSON | ⚠️ 2023 | Sama dengan gadingnst, "beberapa perbaikan" |
| **superXdev/hadits-api** | 9 | ~50.866 | ✅ | ❌ | ❌ | ❌ | – | JSON + API | ⚠️ | Sumber `hadits.in` |
| **irsyadulibad** (contoh) | 12 | 65.191 | ✅ | ❌ | ❌ | ❌ | – | SQL | ❌ 2021 | Sumber mati; Riyadhus terpotong |
| **HadeethEnc** | kurasi | 2.997 | ✅ | ✅ | ✅ kategori | ❌ | ⚠️ cek ketentuan | REST API / parquet | ✅ | Syarah + pelajaran; kualitas terbaik |
| **emadjumaah/hadith-kg** | 425 | ❌ (Arab) | ✅ | ✅ | ✅ | ✅ **577k rantai** | **CC BY 4.0** | SQLite 1,6–2,9 GB | ✅ | Untuk takhrij/perawi, bukan teks ID |
| **Open-Hadith-Data** | 2 (Ahmad, Darimi) | ❌ | ✅ | ❌ | ❌ | ❌ | ODbL/DbCL | teks | ⚠️ | Menambal kitab yang hilang |

---

## 6. Tujuh temuan yang perlu diketahui sebelum memilih

1. **Penomoran tidak kompatibel.** Bukhari bisa 7.008 (9-imam) atau 7.589 (sunnah.com).
   Kalau aplikasi menampilkan "HR. Bukhari no. X", Anda **wajib** memilih satu kanon
   dan menyimpan kolom nomor alternatif + tabel mapping. Jangan campur tanpa peta.
2. **Semua terjemahan Indonesia di Keluarga A berasal dari satu korpus yang sama.**
   Terbukti dari uji kemiripan: 4.262 dari 7.008 teks Bukhari di Tazkia identik
   (setelah normalisasi) dengan fawazahmed0, hanya bergeser nomor (Tazkia #6 = fawaz #7;
   Tazkia #7003 = fawaz #7558). Artinya: menambah kitab dari Tazkia **tidak** menambah
   variasi mutu, hanya menambah cakupan.
3. **fawazahmed0 sebenarnya "cuma" realignment** korpus terjemahan itu ke penomoran
   sunnah.com + penambahan `grades`. Tapi justru itu nilai tambahnya: derajat sahih
   per perawi (Al-Albani dkk.) yang tidak dimiliki dataset Indonesia mana pun.
4. **ngaji-core = fawazahmed0 (7 kitab) + 11 koleksi lain.** Angka 7 kitabnya persis sama
   (7.593 / 7.563 / 5.274 / 3.998 / 5.765 / 4.343 / 1.860). Kelebihan aslinya ada di
   Ahmad 26.363, Misykat 4.428, Riyadhus 1.896, Bulughul 1.767, Adab Mufrad 1.326.
   Tapi: **8.636 baris terjemahannya kosong** (Darimi 3.406 = 100% kosong, Muslim 2.636,
   Abu Dawud 868, Bukhari 731). Tanpa pembersihan, aplikasi akan menampilkan teks kosong.
5. **Tidak ada dataset Indonesia yang punya syarah** kecuali HadeethEnc (2.997 hadis).
   Ini peluang diferensiasi produk: "hadis + penjelasan + pelajaran" hampir tidak ada
   di aplikasi hadis Indonesia gratis.
6. **Lisensi adalah risiko terbesar, bukan teknologi.** Teks Arab = domain publik.
   Terjemahan Indonesia hampir pasti turunan korpus "Ensiklopedi Hadits" yang berhak
   cipta. `irsyadulibad`, `gadingnst`, `renomureza`, `edi-mj` semuanya hasil scraping.
   Untuk aplikasi komersial, perlu izin/atribusi jelas atau terjemahan sendiri.
7. **Sumber contoh Anda sudah mati.** `carihadis.com` kini domain parkir, dan
   `irsyadulibad` commit terakhir 2021. Jangan bangun produk jangka panjang di atasnya.

---

## 7. Rekomendasi arsitektur untuk markazsunnah

### 7.1 Strategi data (bertahap)

**Fase 1 — fondasi cepat (1–2 hari)**
- Ambil `fawazahmed0` edisi `ind-*` + `ara-*` untuk 7 kitab (30,9 MB + 44,4 MB JSON, bisa
  dikompres jadi ±15 MB).
- Tambahkan `hadeethenc-id` (2.997 hadis) untuk fitur syarah & "hadis hari ini".
- Hasil: 36.391 hadis + 2.997 syarah, sudah ada derajat & bab. Cukup untuk rilis pertama.

**Fase 2 — perluasan kitab (3–5 hari)**
- Tambah Ahmad, Darimi, Syafi'i, Riyadhus Shalihin, Bulughul, Arba'in dari Tazkia (CSV)
  atau ngaji-core.
- **Aturan emas:** jangan campur penomoran. Simpan `id_kanonik` (mis. `bukhari:7589`)
  dan kolom `nomor_9imam` terpisah.
- Isi terjemahan kosong ngaji-core dengan mencocokkan **teks Arab** ke Tazkia/fawazahmed0
  (hash teks Arab setelah normalisasi harakat) — 8.636 baris itu sebagian besar bisa
  ditambal otomatis.

**Fase 3 — pengayaan (opsional)**
- `emadjumaah/hadith-kg` (SQLite, CC BY 4.0) untuk: sanad, nama perawi, penilaian
  jarh wa ta'dil, dan takhrij lintas kitab. Simpan sebagai DB terpisah, join lewat
  teks Arab/hadith number.
- Tampilkan "hadis ini juga diriwayatkan di ..." — fitur yang belum ada di kompetitor.

### 7.2 Teknis di React Native

- **Offline-first:** SQLite + FTS5. Pakai `react-native-quick-sqlite` atau `op-sqlite`
  (lebih cepat dari `react-native-sqlite-storage`), DB diunduh sekali saat first-run
  (hosting sendiri, mis. Supabase Storage/R2) — jangan bundle 300 MB di APK.
- **Ukuran realistis:** 7 kitab (Arab+ID+grades) ≈ 35–45 MB terkompresi;
  18 kitab ≈ 90–120 MB terkompresi (SQLite 342 MB mentah).
- **Indeks pencarian:** FTS5 dengan `tokenize='unicode61 remove_diacritics 2'` untuk
  Arab, plus tabel FTS terpisah untuk Indonesia (stemming bahasa Indonesia tidak
  tersedia di FTS5 — pakai `porter` hanya untuk Inggris; untuk ID cukup unicode61 +
  normalisasi manual: lower-case, buang tanda baca).
- **Skema minimal yang disarankan:**

```sql
CREATE TABLE kitab (
  id INTEGER PRIMARY KEY,
  slug TEXT UNIQUE,            -- 'bukhari'
  nama_id TEXT,                -- 'Shahih Bukhari'
  nama_ar TEXT,
  penomoran TEXT,              -- 'sunnah' | '9imam'
  total INTEGER
);
CREATE TABLE hadis (
  id INTEGER PRIMARY KEY,
  kitab_id INTEGER REFERENCES kitab(id),
  nomor INTEGER,               -- nomor kanonik
  nomor_alt INTEGER,           -- nomor penomoran lain
  bab_no INTEGER, bab_judul TEXT,
  arab TEXT, arab_tanpa_harakat TEXT,
  indonesia TEXT,
  derajat_json TEXT,           -- [{"perawi":"Al-Albani","derajat":"Sahih"}]
  sunnah_url TEXT,
  syarah TEXT, pelajaran_json TEXT,   -- dari HadeethEnc
  UNIQUE(kitab_id, nomor)
);
CREATE VIRTUAL TABLE hadis_fts USING fts5(
  indonesia, arab_tanpa_harakat, content='hadis', content_rowid='id',
  tokenize='unicode61 remove_diacritics 2'
);
```

- **Jangan** menaruh seluruh 342 MB ngaji-core di APK; sediakan unduhan per-kitab
  (mis. "Unduh Musnad Ahmad, 26.363 hadis, 28 MB") supaya user hemat kuota.

### 7.3 Fitur pembeda yang datanya sudah tersedia gratis
1. **Filter derajat hadis** (Sahih/Hasan/Dhaif) — hanya mungkin dengan `grades`
   fawazahmed0/hadith-kg. Kompetitor Indonesia hampir tidak punya.
2. **Hadis hari ini + syarah + poin pelajaran** — dari HadeethEnc.
3. **"Hadis serupa / juga diriwayatkan di"** — dari `hadith-kg`.
4. **Pencarian Arab tanpa harakat** — fawazahmed0 menyediakan edisi `ara-*1` khusus
   untuk ini (fitur yang sering diminta pengguna).

---

## 8. Catatan lisensi & kepatuhan (baca sebelum rilis komersial)

| Sumber | Status | Yang harus dilakukan |
|---|---|---|
| Teks Arab semua dataset | Domain publik | Bebas |
| `fawazahmed0/hadith-api` | Repo CC0/Unlicense | Bebas, tapi **hak terjemahan tetap milik penerjemah asal**; cantumkan sumber |
| `quranlab/hadith` | "other" — lisensi per-baris | Cek `LICENSES.md`; atribusi wajib |
| `emadjumaah/hadith-kg` | CC BY 4.0 | **Wajib atribusi** ke Emad Jumaah |
| `Open-Hadith-Data` | ODbL/DbCL | Share-alike untuk database turunan — hati-hati |
| Terjemahan Indonesia (Tazkia, hadits.in, tafsirq, carihadis) | **Berhak cipta**, hasil scraping | Minta izin tertulis atau gunakan hanya non-komersial dengan atribusi |
| HadeethEnc / IslamHouse | Ketentuan penggunaan sendiri | Cek terms; jangan modifikasi teks syarah |
| sunnah.com | ToS melarang scraping/redistribusi | Boleh **link** ke halaman mereka, jangan salin massal |

Rekomendasi praktis: untuk rilis komersial, pakai **teks Arab (bebas) + terjemahan
yang Anda miliki izinnya**, dan tampilkan syarah HadeethEnc dengan atribusi + tautan.
Jika belum ada izin terjemahan, rilis sebagai **non-komersial/freemium dengan atribusi
jelas** dulu, sambil mengajukan izin ke penerbit terjemahan.

---

## 9. Langkah berikutnya (konkret)

1. **Prototipe 1 hari:** unduh 7 kitab fawazahmed0 + `hadeethenc-id`, bangun SQLite
   dengan skema di atas, ukur performa FTS5 di perangkat low-end.
2. **Uji mutu terjemahan:** ambil 50 hadis acak, bandingkan fawazahmed0 vs Tazkia vs
   ngaji-core; catat typo/istilah yang tidak konsisten (mis. "Al Humaidi" vs "Al Humaidy").
3. **Bangun tabel mapping nomor** (sunnah.com ↔ 9-imam) dengan mencocokkan hash teks Arab.
4. **Putuskan lisensi** — ini yang menentukan boleh/tidaknya aplikasi komersial.
5. **Baru** pertimbangkan `hadith-kg` untuk fitur sanad/takhrij (butuh waktu lebih).

---

## 10. Lampiran: tautan sumber

**Indonesia / relevan langsung**
- https://github.com/fawazahmed0/hadith-api — 7 kitab, ID+AR, grades, CC0
- https://huggingface.co/datasets/quranlab/hadith — parquet repack (config `*-id`, `hadeethenc-id`)
- https://github.com/setiajiep/ngaji-core — 18 kitab, 77.906, SQLite FTS5
- https://github.com/edi-mj/hadits-dataset — mirror CSV Tazkia (14 kitab)
- https://hadits.tazkia.ac.id — sumber Tazkia (Institut Tazkia)
- https://hadeethenc.com — syarah multibahasa termasuk Indonesia
- https://hadits.in — Ensiklopedi Hadits (9 kitab, API internal)
- https://github.com/gadingnst/hadith-api — 408★, JSON 9 kitab
- https://github.com/renomureza/hadis-api-id — 75★, JSON 9 kitab
- https://github.com/superXdev/hadits-api — 9 kitab via API
- https://github.com/irsyadulibad/hadits-database — dataset contoh (12 kitab)
- https://github.com/azharimm/hadits-api — API 9 imam (butuh DB eksternal)

**Arab / pengayaan**
- https://huggingface.co/datasets/emadjumaah/hadith-kg — 715.790 hadis, sanad, perawi, CC BY 4.0
- https://github.com/mhashim6/Open-Hadith-Data — matn Ahmad & Darimi
- https://github.com/AhmedBaset/hadith-json — Arab + Inggris + derajat (referensi mutu)

---

## 11. Perintah verifikasi ulang

```bash
# 1) Hitung hadis per kitab fawazahmed0 (edisi Indonesia)
for b in bukhari muslim abudawud tirmidhi nasai ibnmajah malik; do
  curl -s "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ind-$b.min.json" \
  | python3 -c "import json,sys;d=json.load(sys.stdin);print('$b',len(d['hadiths']),sum(1 for h in d['hadiths'] if h.get('grades')))"
done

# 2) Hitung HadeethEnc Indonesia (jumlah per kategori)
#    Wajib pakai User-Agent browser, kalau tidak dapat HTTP 403.
python3 - <<'EOF'
import json, subprocess
UA = "Mozilla/5.0 (X11; Linux x86_64) Chrome/126"
def get(u):
    return subprocess.run(["curl","-s","-A",UA,u],capture_output=True,text=True).stdout
total = 0
for cid in range(1, 60):
    try:
        d = json.loads(get(f"https://hadeethenc.com/api/v1/hadeeths/list/?language=id&category_id={cid}&page=1&per_page=1"))
        total += (d.get("meta") or {}).get("total_items", 0)
    except Exception:
        pass
print("total hadis Indonesia di HadeethEnc:", total)
EOF

# 3) Hitung ngaji-core setelah unduh 4 part rilis v1.0.0
python3 -c "
import sqlite3;c=sqlite3.connect('ngaji.db')
print(c.execute('select collection_name,count(*) from hadiths group by 1').fetchall())
print(c.execute(\"select count(*) from hadiths where translation_id is null or trim(translation_id)=''\").fetchone())"

# 4) Hitung CSV Tazkia
python3 -c "
import csv,glob
for f in glob.glob('*.csv'):
    print(f, sum(1 for r in csv.reader(open(f,encoding='utf-8-sig'),delimiter=';') if r and '#' in r[0]))"
```
