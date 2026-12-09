# Markaz Sunnah — Mobile Design System Specification (`v2.0`)

> **Tagline:** *Menebar Sunnah Menuai Hikmah*  
> **Target Platform:** Mobile App (**Flutter** & **Jetpack Compose**), selaras 100% dengan identitas visual situs `https://markazsunnah.com`.  
> **File Terkait:** [`design-system.html`](./design-system.html) · [`tokens.json`](./tokens.json) · [`assets/css/tokens.css`](./assets/css/tokens.css) · [`assets/css/fonts.css`](./assets/css/fonts.css) · [`assets/css/app.css`](./assets/css/app.css)

---

## 1. Hubungan Web & Aplikasi Mobile

Web (`markazsunnah.com`) dan aplikasi mobile berbagi **fondasi merek yang identik** (warna `#041E42` + `#DABC7E`/`#CC9D39`, tipografi `Lusitana` + `Open Sans` + `Amiri`, radius, dan warna semantik). Perbedaan hanya pada **ergonomi platform mobile**:
- Navigasi bawah (*Bottom Navigation Bar* `64 dp`), *Top App Bar* (`56 dp`), dan *Bottom Sheet*.
- Target sentuh minimal `44–48 dp` dan *safe area* sistem (status bar & gesture bar).
- Dukungan penuh mode terang & mode gelap native (Material 3 / Flutter `ThemeData` / Jetpack Compose `ColorScheme`).

---

## 2. Aset Logo (`assets/img/`) — Terang, Gelap & Notifikasi

| File | Dimensi | Varian | Penggunaan Utama |
| :--- | :--- | :--- | :--- |
| `assets/img/cropped-Logo1.png` | 512 × 512 px | **App Mark (Terang)** | Adaptive App Icon, splash screen terang, avatar |
| `assets/img/cropped-Logo1-dark.png` | 512 × 512 px | **App Mark (Gelap)** | Splash & header mode gelap (tanpa kotak putih) |
| `assets/img/Logo1.png` | 1266 × 1916 px | **Lockup Vertikal (Terang)** | Onboarding, splash promosi, cover |
| `assets/img/Logo2.png` | 3702 × 1239 px | **Lockup Horizontal (Terang)** | Drawer header, banner horizontal |
| `assets/img/Logo2-dark.png` | 3702 × 1239 px | **Lockup Horizontal (Gelap)** | Header mode gelap (teks putih + Sunnah Gold) |
| `assets/img/logo_markazsunnah.png` | 1499 × 166 px | **Lockup + Tagline (Terang)** | Header resmi (*“Menebar Sunnah Menuai Hikmah”*) |
| `assets/img/logo_markazsunnah-dark.png` | 1499 × 166 px | **Lockup + Tagline (Gelap)** | Header resmi mode gelap |
| `assets/img/logo-markazsunnah.png` | 667 × 374 px | **Horizontal Ringkas** | Kartu berbagi (*share card*) |
| `assets/img/ic_stat_markazsunnah.png` | 96 × 96 px | **Notifikasi Bar / Tray (Monokrom)** | Android status bar (`drawable-xxxhdpi` / `ic_stat_markazsunnah`), siluet putih `#FFFFFF` + alfa transparan |

> **Aturan Ikon Notifikasi Android:** Salin `assets/img/ic_stat_markazsunnah.png` ke `android/app/src/main/res/drawable-xxxhdpi/ic_stat_markazsunnah.png` (Flutter/Compose) dan atur warna aksen notifikasi ke `#041E42`. Jangan memakai logo berwarna penuh karena Android akan memblokirnya menjadi kotak putih solid.

---

## 3. Sistem Warna (5 Kelompok · WCAG AA/AAA Terverifikasi)

### 3.1 Primary — Kitab Navy *(89,4% logo & `--td_theme_color` web)*
| Nama | Token | Light | Dark | Kontras (Light) | Peran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Primary Soft | `brandSoft` | `#E8EEF6` | `#297BA7E0` | — | Latar ikon, chip aktif, tombol ringan |
| Navy UI | `brandUi` | `#1E4D8C` | `#7BA7E0` *(7.0:1)* | **8.4:1 (AAA)** | Tautan, tab aktif, fokus, teks di `brandSoft` |
| **Brand Primary** `Logo` | `brandPrimary` | `#041E42` | `#041E42` | **16.5:1 (AAA)** | Identitas merek, tombol utama |
| Navy Deep | `brandDeep` | `#021229` | `#030811` | **18.7:1 (AAA)** | Hero gelap, kartu identitas |

### 3.2 Secondary — Sunnah & Hikmah Gold *(8,8%–9,1% logo)*
| Nama | Token | Light | Dark | Kontras | Peran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Gold Soft | `goldSoft` | `#FBF5E6` | `#29DABC7E` | — | Latar chip emas, blok dalil |
| **Sunnah Gold** `Logo` | `goldBrand` | `#DABC7E` | `#DABC7E` *(9.5:1)* | **9.0:1** di Navy | Lembaran kitab, aksen di latar navy & gelap |
| **Hikmah Gold** `Logo` | `goldTagline` | `#CC9D39` | `#DABC7E` | **6.7:1** di Navy | Tagline resmi, progress bar, garis aksen |
| Gold Ink | `goldInk` | `#825D12` | `#E8D2A0` | **6.0:1 (AA)** di `#FFF` | Teks & label emas kecil di latar terang |

### 3.3 Accent — Slate Steel
| Nama | Token | Light | Dark | Kontras (Light) | Peran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Accent Soft | `accentSoft` | `#E6F2F5` | `#2663B3D1` | — | Latar badge kategori |
| Slate Mid | `accentMid` | `#3B82A6` | `#63B3D1` | — | Elemen grafis & ilustrasi |
| Slate UI | `accentUi` | `#1B5E7A` | `#63B3D1` *(7.3:1)* | **7.2:1 (AAA)** | Aksi sekunder, kiblat, audio |
| Slate Deep | `accentDeep` | `#0E3B50` | `#0A2534` | **11.9:1 (AAA)** | Kartu & gradien aksen gelap |

### 3.4 Neutrals — Canvas & Ink
| Nama | Token | Light | Dark | Kontras | Peran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Canvas / Surface | `bg` / `surface` | `#FFFFFF` | `#060D18` / `#0E1B2E` | — | Kanvas utama & permukaan kartu |
| Elevated | `bgElev` | `#F7F9FC` | `#0B1526` | — | Panel, bottom sheet, tab bar |
| Muted | `muted` | `#4E5D70` | `#899BB3` *(6.9:1)* | **6.7:1 (AA)** | Metadata, tanggal, penulis |
| Ink | `ink` | `#0B1726` | `#EDF2F8` *(17.3:1)* | **18.0:1 (AAA)** | Teks baca utama |

### 3.5 Semantic — Status & Feedback
| Status | Token | Light (`fg` / `soft`) | Dark (`fg` / `soft`) | Kontras | Peran |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Success** | `success` | `#146C43` / `#E7F5EE` | `#4FD196` / `15%` | **6.5:1 / 9.0:1** | Tersimpan offline, berhasil |
| **Warning** | `warning` | `#9A5B00` / `#FEF5E6` | `#F5B841` / `15%` | **5.4:1 / 9.7:1** | Mode offline, perhatian |
| **Danger** | `danger` | `#B42318` / `#FDECEC` | `#F97066` / `16%` | **6.6:1 / 6.2:1** | Validasi error, hapus data |
| **Info** | `info` | `#175CD3` / `#EAF2FD` | `#6DA8F8` / `16%` | **6.0:1 / 7.1:1** | Info pembaruan, tips |

---

## 4. Tipografi & Aset Font Lokal (`assets/fonts/`)

Seluruh file font (`.ttf`) dibundel lokal di `assets/fonts/` dan didaftarkan lewat [`assets/css/fonts.css`](./assets/css/fonts.css) agar siap dipakai offline di Web, Flutter, maupun Jetpack Compose.

### 4.1 Font Latin (`markazsunnah.com` — Static TTF)
| Peran | Font | File di `assets/fonts/` | Ukuran Mobile (`sp`) | Line-Height | Penggunaan |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Display / Editorial | **Lusitana** | `Lusitana-Regular.ttf`, `Lusitana-Bold.ttf` | `22–28 sp` | `1.15–1.25` | Tajuk utama, judul artikel & kitab |
| UI & Body | **Open Sans** | `OpenSans-Regular.ttf`, `OpenSans-SemiBold.ttf`, `OpenSans-Bold.ttf`, `OpenSans-ExtraBold.ttf` | `14–18 sp` | `1.3–1.65` | Navigasi, paragraf artikel, metadata, label |

### 4.2 Empat Varian Font Arab (Sesuai Konteks — Static TTF)
| Nama Font | Gaya Tulisan | File di `assets/fonts/` | Token CSS | Cocok Untuk | Lisensi / Sumber |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **LPMQ Isep Misbah** | Naskh Standar Indonesia | `LPMQ-IsepMisbah.ttf` | `--font-arabic-mushaf-id` | Ayat Al-Qur’an, aplikasi mushaf standar Indonesia | Gratis (LPMQ Kemenag RI) |
| **Noto Naskh Arabic** | Naskh Modern Web | `NotoNaskhArabic-Regular.ttf`, `NotoNaskhArabic-SemiBold.ttf`, `NotoNaskhArabic-Bold.ttf` | `--font-arabic-ui` *(default)* | Artikel, kutipan hadits, teks Arab pada UI | Gratis / OFL (Google Fonts) |
| **Amiri** | Naskh Klasik (Bulaq) | `Amiri-Regular.ttf`, `Amiri-Bold.ttf` | `--font-arabic-classic` | Teks doa, kajian kitab klasik | Gratis / OFL (Google Fonts) |
| **Uthman Taha Naskh** | Naskh Mushaf Madinah | `UthmanTahaNaskh-Regular.ttf`, `UthmanTahaNaskh-Bold.ttf` | `--font-arabic-madinah` | Ayat Al-Qur’an (opsi Rasm Utsmani Madinah) | Gratis (KFGQPC) |

### 4.3 Registrasi Font di Flutter (`pubspec.yaml`)
```yaml
flutter:
  fonts:
    - family: Lusitana
      fonts:
        - asset: assets/fonts/Lusitana-Regular.ttf
        - asset: assets/fonts/Lusitana-Bold.ttf
          weight: 700
    - family: OpenSans
      fonts:
        - asset: assets/fonts/OpenSans-Regular.ttf
          weight: 400
        - asset: assets/fonts/OpenSans-SemiBold.ttf
          weight: 600
        - asset: assets/fonts/OpenSans-Bold.ttf
          weight: 700
        - asset: assets/fonts/OpenSans-ExtraBold.ttf
          weight: 800
    - family: LPMQIsepMisbah
      fonts:
        - asset: assets/fonts/LPMQ-IsepMisbah.ttf
    - family: NotoNaskhArabic
      fonts:
        - asset: assets/fonts/NotoNaskhArabic-Regular.ttf
          weight: 400
        - asset: assets/fonts/NotoNaskhArabic-SemiBold.ttf
          weight: 600
        - asset: assets/fonts/NotoNaskhArabic-Bold.ttf
          weight: 700
    - family: Amiri
      fonts:
        - asset: assets/fonts/Amiri-Regular.ttf
        - asset: assets/fonts/Amiri-Bold.ttf
          weight: 700
    - family: UthmanTahaNaskh
      fonts:
        - asset: assets/fonts/UthmanTahaNaskh-Regular.ttf
        - asset: assets/fonts/UthmanTahaNaskh-Bold.ttf
          weight: 700
```

---

## 5. Layout Mobile, Ikonografi & State

- **Grid & Margin:** margin tepi layar (`gutter`) `16 dp`, jarak antar bagian/kartu `12–16 dp`, padding internal kartu `14–16 dp`.
- **Tinggi Standar:** *Top App Bar* `56 dp`, *Bottom Navigation* `64 dp` (+ `SafeArea` / `navigationBarsPadding`), *Primary Button* `46 dp` (minimum sentuh `44–48 dp`), *Input Field* `44–48 dp`, *Chip* `28–32 dp`.
- **Ikonografi:** gunakan **Lucide** atau **Material Symbols Rounded** (`weight 400–500`, ketebalan garis ~`1.8 dp`), ukuran baku `16 dp` (inline meta), `20 dp` (tombol/chip), `24 dp` (navigasi/app bar).
- **5 State Wajib Setiap Layar/Komponen:**
  1. **Default** — tampil normal dengan kontras AA/AAA.
  2. **Loading** — *skeleton shimmer* (`#E9EFF6`→`#F6F9FC` light; `#13233B`→`#1C3152` dark) atau spinner pada tombol.
  3. **Disabled** — `disabledBg` (`#EEF2F7`) + `disabledInk` (`#8B99AB`), tanpa elevasi.
  4. **Error** — border & pesan `danger` (`#B42318`) + tindakan pemulihan (“Coba lagi”).
  5. **Empty** — ikon `44 dp` di kotak `brandSoft`, 1 judul ringkas, 1 kalimat penjelas, dan 1 tombol aksi.

---

## 6. Konten Khas Markaz Sunnah

1. **Blok Dalil Al-Qur’an / Hadits:** latar `gradPaper` (`#FCF7EA`→`#F6ECD2`, atau emas 10% di dark mode), garis tepi kiri `3 dp` warna `#CC9D39`, teks Arab `Amiri 24 sp` (`line-height 2.05`, RTL), terjemahan `Lusitana 14.5 sp`, dan sumber/takhrij `Open Sans 700 11 sp` warna `goldInk`.
2. **Kartu Artikel / Fatwa:** radius `18 dp`, chip kategori (`brandSoft`), judul `Lusitana 700 17 sp`, ringkasan maks 2 baris, footer penulis + estimasi baca + tombol bookmark.
3. **Audio Kajian Mini-Player:** latar `gradHero` (`#143A6E`→`#041E42`), tombol play bulat `40 dp` warna `#DABC7E` dengan ikon `#041E42`, judul 1 baris (`ellipsis`), dan progress bar `3 dp` warna `#DABC7E`.

---

## 7. Home Screen Widget (Jetpack Glance · Flutter `home_widget` · iOS WidgetKit)

Spesifikasi ini berlaku seragam untuk **Jetpack Compose (Jetpack Glance)** maupun **Flutter** (melalui bridge native `home_widget` → Glance/RemoteViews di Android & WidgetKit di iOS).

### 7.1 Anatomi, Ukuran Grid & Breakpoint Responsif
- **Resize Bebas:** Aktifkan `android:resizeMode="horizontal|vertical"` pada `appwidget-provider` XML (Android/Flutter `home_widget`) dan gunakan `SizeMode.Responsive(...)` di Jetpack Glance (serta `systemSmall` / `systemMedium` / `systemLarge` di iOS WidgetKit).
- **Radius Konsentris:** Radius luar mengikuti sistem (`@android:dimen/system_app_widget_background_radius`, fallback `24 dp` / iOS `ContainerRelativeShape`), padding internal `16 dp` (`12 dp` pada mode Compact), radius pill dalam `12 dp`.
- **Breakpoint Responsif (berdasarkan ukuran yang ditarik pengguna):**

| Ukuran Grid / Tinggi | Mode | Aturan Tampilan |
| :--- | :--- | :--- |
| **`4×1`** *(tinggi `< 110 dp`)* | **Compact** | Header ringkas (label saja, tanpa pill *Baca ›*), kutipan `maxLines = 2` (`ellipsis`), tanpa garis pemisah, sumber singkat |
| **`4×2`** *(tinggi `110–219 dp`, default)* | **Medium** | 3 zona penuh: pill label + pill *Baca ›*, kutipan `maxLines = 3` (`ellipsis`), divider `1 dp`, sumber + tombol *Share* |
| **`4×3+`** *(tinggi `≥ 220 dp`)* | **Expanded** | 3 zona penuh + menampilkan **teks Arab** (jika tersedia) dan terjemahan `maxLines = 5–6`, sumber lengkap + tombol *Share* |

- **Struktur 3 Zona (Default `4×2`):**
  1. **Header:** Pill label kiri (*Hadis Hari Ini* + ikon hati) dan pill CTA kanan (*Baca ›*).
  2. **Isi Utama:** Kutipan rata tengah (`14–15 sp`, `line-height 1.5`), wajib `ellipsis` agar tidak menabrak footer.
  3. **Footer:** Garis pemisah tipis (`1 dp`), sumber/takhrij di kiri (mis. `HR. Muslim: 2699`), dan tombol *Share* di kanan (area sentuh minimal `44 dp`).

### 7.2 Dua Varian Warna Widget
| Elemen | Varian Signature Navy *(Rekomendasi)* | Varian Terang *(Adaptif Light)* |
| :--- | :--- | :--- |
| Latar Kartu | Gradien `#072857` → `#041E42` → `#021229` | `#FFFFFF` + border `#1F041E42` |
| Pill Label Kiri | Latar `#24DABC7E` · teks & ikon `#DABC7E` | Latar `#FBF5E6` · teks & ikon `#825D12` |
| Pill CTA Kanan (*Baca ›*) | Latar `#1AFFFFFF` · teks `#EDF2F8` | Latar `#E8EEF6` · teks `#041E42` |
| Teks Hadits | `#EDF2F8` *(kontras 16.5:1)* | `#0B1726` *(kontras 18.0:1)* |
| Footer & Sumber | Divider `#1FEDF2F8` · teks `#DABC7E` | Divider `#1A041E42` · teks `#4E5D70` |

### 7.3 Catatan Implementasi Native
- **Font:** Karena `RemoteViews` / Jetpack Glance terbatas dalam pemuatan font kustom, gunakan font sistem default Android/iOS untuk teks Latin pada widget.
- **Interaksi & Deep Link:** Ketuk badan kartu atau pill *Baca ›* membuka layar detail hadits/artikel via *deep link*; ketuk ikon *Share* langsung memicu *system share sheet* dengan teks hadits + sumber + tautan `markazsunnah.com`.

---

## 8. Kontrak Token Siap Pakai (Flutter & Jetpack Compose)

### 7.1 Flutter (`markaz_tokens.dart`)

```dart
import 'package:flutter/material.dart';

abstract final class MarkazColors {
  // Primary — Kitab Navy
  static const brandSoft    = Color(0xFFE8EEF6);
  static const brandUi      = Color(0xFF1E4D8C);
  static const brandPrimary = Color(0xFF041E42); // Logo
  static const brandDeep    = Color(0xFF021229);

  // Secondary — Sunnah & Hikmah Gold
  static const goldSoft     = Color(0xFFFBF5E6);
  static const goldBrand    = Color(0xFFDABC7E); // Logo
  static const goldTagline  = Color(0xFFCC9D39); // Logo
  static const goldInk      = Color(0xFF825D12); // AA

  // Accent — Slate Steel
  static const accentSoft   = Color(0xFFE6F2F5);
  static const accentUi     = Color(0xFF1B5E7A); // AAA

  // Neutrals
  static const bgLight      = Color(0xFFFFFFFF);
  static const elevLight    = Color(0xFFF7F9FC);
  static const inkLight     = Color(0xFF0B1726);
  static const mutedLight   = Color(0xFF4E5D70);

  static const bgDark       = Color(0xFF060D18);
  static const surfaceDark  = Color(0xFF0E1B2E);
  static const inkDark      = Color(0xFFEDF2F8);
  static const mutedDark    = Color(0xFF899BB3);
  static const brandDark    = Color(0xFF7BA7E0);

  // Semantic Status
  static const successLight = Color(0xFF146C43);
  static const warningLight = Color(0xFF9A5B00);
  static const dangerLight  = Color(0xFFB42318);
  static const infoLight    = Color(0xFF175CD3);

  static const successDark  = Color(0xFF4FD196);
  static const warningDark  = Color(0xFFF5B841);
  static const dangerDark   = Color(0xFFF97066);
  static const infoDark     = Color(0xFF6DA8F8);
}

abstract final class MarkazRadii {
  static const xs   = 10.0;
  static const sm   = 14.0;
  static const md   = 18.0;
  static const lg   = 24.0;
  static const full = 999.0;
}
```

### 7.2 Jetpack Compose (`MarkazTheme.kt`)

```kotlin
package com.markazsunnah.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

object MarkazPalette {
    val BrandSoft    = Color(0xFFE8EEF6)
    val BrandUi      = Color(0xFF1E4D8C)
    val BrandPrimary = Color(0xFF041E42) // Logo
    val BrandDeep    = Color(0xFF021229)

    val GoldSoft     = Color(0xFFFBF5E6)
    val GoldBrand    = Color(0xFFDABC7E) // Logo
    val GoldTagline  = Color(0xFFCC9D39) // Logo
    val GoldInk      = Color(0xFF825D12) // AA

    val AccentUi     = Color(0xFF1B5E7A) // AAA
    val SuccessLight = Color(0xFF146C43)
    val WarningLight = Color(0xFF9A5B00)
    val DangerLight  = Color(0xFFB42318)
    val InfoLight    = Color(0xFF175CD3)
}

val MarkazLightColorScheme = lightColorScheme(
    primary            = MarkazPalette.BrandPrimary,
    onPrimary          = Color(0xFFF4F7FB),
    primaryContainer   = MarkazPalette.BrandSoft,
    onPrimaryContainer = MarkazPalette.BrandUi,
    secondary          = MarkazPalette.GoldInk,
    onSecondary        = Color.White,
    secondaryContainer = MarkazPalette.GoldSoft,
    onSecondaryContainer = MarkazPalette.GoldInk,
    tertiary           = MarkazPalette.AccentUi,
    background         = Color.White,
    onBackground       = Color(0xFF0B1726),
    surface            = Color.White,
    onSurface          = Color(0xFF0B1726),
    surfaceVariant     = Color(0xFFF7F9FC),
    onSurfaceVariant   = Color(0xFF4E5D70),
    error              = MarkazPalette.DangerLight,
    onError            = Color.White,
)

val MarkazDarkColorScheme = darkColorScheme(
    primary            = Color(0xFF7BA7E0),
    onPrimary          = MarkazPalette.BrandPrimary,
    primaryContainer   = Color(0xFF143A6E),
    onPrimaryContainer = Color(0xFFEDF2F8),
    secondary          = MarkazPalette.GoldBrand,
    onSecondary        = MarkazPalette.BrandPrimary,
    secondaryContainer = Color(0xFF2B2415),
    onSecondaryContainer = Color(0xFFE8D2A0),
    tertiary           = Color(0xFF63B3D1),
    background         = Color(0xFF060D18),
    onBackground       = Color(0xFFEDF2F8),
    surface            = Color(0xFF0E1B2E),
    onSurface          = Color(0xFFEDF2F8),
    surfaceVariant     = Color(0xFF0B1526),
    onSurfaceVariant   = Color(0xFF899BB3),
    error              = Color(0xFFF97066),
    onError            = Color(0xFF2B0705),
)
```
