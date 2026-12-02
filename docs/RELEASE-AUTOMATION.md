# Rilis otomatis ke Google Play

Alur rilis MarkazSunnah: dari commit/tag sampai AAB masuk **internal testing**
tanpa upload manual. Semua yang butuh akun disiapkan sekali.

## 1. Yang otomatis

| Workflow | Kapan | Yang dikerjakan |
|---|---|---|
| `release.yml` | tag `v*` atau manual | cek tag = versionName, build AAB + APK ter-sign, verifikasi tanda tangan, upload ke **internal track**, simpan artefak 14 hari |
| `promote.yml` | manual | promosikan rilis dari internal ke production/closed, tanpa build ulang |
| `play-check.yml` | manual | baca track & release dari Play untuk memastikan service account benar |

`release.yml` berhenti di internal track. Setelah upload, workflow menunggu
Play selesai memproses versionCode tersebut sebelum selesai, supaya promosi
berikutnya tidak mengambil rilis lama. Promosi ke production lewat
`promote.yml` atau Play Console.

## 2. Persiapan sekali saja

### 2.1 Repo GitHub

Repo: <https://github.com/pimpithecat/markazsunnahapp> (publik, GPL-3.0).

### 2.2 Secrets GitHub

Settings › Secrets and variables › Actions:

| Nama | Isi |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | `base64 -w0 ~/.keys/markazsunnah-upload.jks` |
| `UPLOAD_STORE_PASSWORD` | password keystore (`~/.keys/markazsunnah-upload.txt`) |
| `UPLOAD_KEY_ALIAS` | `markazsunnah-upload` |
| `UPLOAD_KEY_PASSWORD` | password key |
| `PLAY_SERVICE_ACCOUNT_JSON` | file JSON service account Play |

`keystore.properties` dan `.jks` tidak boleh masuk repo (sudah di-`.gitignore`).
Backup `.jks` + password di password manager.

### 2.3 Akses Play Developer API

1. Buka <https://console.cloud.google.com/apis/library/androidpublisher.googleapis.com>
   → **Enable**.
2. Google Cloud → **IAM & Admin › Service accounts › Create service account**.
   Tanpa role tambahan.
3. Service account → **Keys › Add key › Create new key › JSON**.
   Simpan file JSON.
4. Play Console → **Setup › API access** → hubungkan project Google Cloud yang sama.
5. Play Console → **Users and permissions › Invite new users**:
   - email service account (`...@....iam.gserviceaccount.com`)
   - app permission: **MarkazSunnah** (`id.markazsunnah.app`)
   - centang **Release to testing tracks**
   - tambahkan **Release to production** kalau promosi juga mau otomatis

### 2.4 Play Console

- Buat aplikasi baru **MarkazSunnah** dengan package `id.markazsunnah.app`.
- **Play App Signing**: aktifkan (default untuk app baru).
- **Managed publishing: matikan** agar rilis otomatis langsung terbit di track.
- Buat track **Internal testing** dan tambahkan tester.
- Upload AAB pertama secara manual (Play API tidak bisa membuat app baru dari nol).
  Setelah itu workflow bisa mengunggah sendiri.

## 3. Alur rilis

```bash
# 1. naikkan versi
./scripts/bump-version.sh 1.0.1 2

# 2. tulis catatan rilis
#    docs/store/release-notes/1.0.1-2.txt  (blok <id>, <en>, ...)

# 3. commit & tag
git add -A
git commit -m "MarkazSunnah 1.0.1 (2)"
git tag v1.0.1
git push origin master --tags
```

`release.yml` akan:
1. menolak tag jika tidak sama dengan `versionName`;
2. membangun AAB + APK dengan upload key;
3. memverifikasi signature, package, version;
4. memecah catatan rilis ke `distribution/whatsnew/`;
5. upload ke **internal track**;
6. menyimpan artefak.

Untuk build uji tanpa upload: Actions › **Release artefacts** › Run workflow,
matikan `upload`.

## 4. Promosi

```bash
# via GitHub Actions › Promote a Play release
from_track = internal
to_track   = production
user_fraction = 0.1   # 10% staged rollout; kosong/1 = 100%
```

Atau Play Console › Internal testing → **Promote release**.

## 5. Lokal

```bash
./scripts/release.sh
```

Menghasilkan:

```
app/build/outputs/bundle/release/1.0.0-release.aab
app/build/outputs/apk/release/1.0.0-release.apk
```

## 6. Troubleshooting

| Gejala | Solusi |
|---|---|
| `Package not found` | packageName salah atau app belum ada di akun Play |
| `caller does not have permission` | service account belum diundang / izin track kurang |
| `Version code already used` | naikkan `versionCode` |
| `Precondition check failed` | ada draft/edit Play yang belum ditutup |
| Catatan rilis > 500 karakter | `play-whatsnew.sh` akan gagal lebih awal |
| Build release gagal karena unsigned | isi `keystore.properties` |

## 7. Lisensi GPL-3.0

Aplikasi ini open source dan tidak diprivatisasi. Repo publik sudah memenuhi
kewajiban source code GPL-3.0. Jangan hapus `LICENSE`/`NOTICE`, dan cantumkan
link source code di listing Play.
