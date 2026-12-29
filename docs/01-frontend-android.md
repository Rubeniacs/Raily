# 01 — Dokumentasi Detail Front-End (Android · Kotlin + Jetpack Compose)

Dokumen ini menjelaskan arsitektur, struktur file, sistem desain, lapisan data, mekanisme keamanan, dan prosedur build/testing untuk aplikasi Android **Raily** (`com.raily.editorial`).

---

## 1. Spesifikasi Build & Platform Android

Diambil langsung dari `app/build.gradle.kts` dan `gradle/libs.versions.toml`:

| Parameter | Nilai | Keterangan |
| :--- | :--- | :--- |
| **Application ID** | `com.raily.editorial` | Identitas paket APK/AAB |
| **Namespace Kode** | `com.example` | Namespace historis source code (kandidat refactor aman ke `com.raily.editorial` di fase mendatang) |
| **Compile SDK** | `36` | Android 16 SDK lokal |
| **Target SDK** | `35` | Android 15 (Google Play compliant) |
| **Min SDK** | `24` | Android 7.0 Nougat ke atas |
| **Kotlin / AGP** | Kotlin `2.4.21` · AGP `9.1.1` | Menggunakan Compose Compiler plugin & KSP `2.3.14` |
| **Java Compatibility** | `JavaVersion.VERSION_11` | Wajib kompilasi via JBR Android Studio (lihat Bagian 8) |
| **Release Optimization** | `isMinifyEnabled = true`, `isShrinkResources = true`, `isCrunchPngs = true` | R8 aktif dengan `app/proguard-rules.pro` |

---

## 2. Arsitektur Aplikasi (MVVM + Unidirectional Data Flow)

Aplikasi menggunakan pola **MVVM + Unidirectional Data Flow (UDF)** tanpa framework DI berat agar tetap ringan, cepat dikompilasi, dan mudah ditelusuri:

```text
UI Composable (BriefingScreen / ExploreScreen / LibraryScreen)
        │  Event callback (onSelectEnvironment, onToggleSaveEditorial, dll.)
        ▼
MeridianViewModel (AndroidViewModel)
        │  combine(uiFlags, repository flows, openLibState, readerState)
        │  -> StateFlow<MeridianUiState> (SharingStarted.WhileSubscribed)
        ▼
MeridianRepository
   ├── Local: MeridianDatabase (Room SQLite v3 — 6 tabel)
   └── Remote: OpenSourceApiClient (OkHttp) + ArticleReaderExtractor (Readability4J)
```

### Manajemen State Penting (`MeridianViewModel.kt`)
- **`MeridianUiState`**: Single source of truth untuk bahasa (`AppLanguage.ID` default / `EN`), destinasi navigasi (`BRIEFING`, `EXPLORE`, `LIBRARY`), lingkungan editorial (`GENERAL` / `PERSONAL`), filter waktu (`DAILY` / `MONTHLY`), query pencarian, artikel editorial yang sedang dibuka, state pembaca live Readability4J, dan status seluruh live feed.
- **Persistensi Preferensi Pengguna**:
  - `language` (`ID` / `EN`) dan `reader_font_scale` (`-1..2`) disimpan di tabel Room `user_prefs` dan otomatis dipulihkan saat startup.
  - `is_bedtime` (Light Newsprint vs Dark Charcoal) disimpan di `SharedPreferences("raily_theme_prefs")`, dengan default otomatis berbasis jam lokal (gelap pukul 18:00–05:59).

---

## 3. Peta Lengkap Struktur File Front-End (`app/src/main/java/com/example/`)

### A. Entry Point & Navigasi
- **`MainActivity.kt`**:
  - Mengaktifkan *edge-to-edge* dengan kontras status bar/navigation bar otomatis menyesuaikan mode siang/malam.
  - Memasang `BroadsheetThreeTabBar` dengan **3 destinasi utama**:
    1. **Briefing (`Edisi`)** — Pengalaman baca pagi utama (General & Personal).
    2. **Explore (`Jelajah`)** — Eksplorasi terstruktur (Institusi, 50 Negara Bagian AS, Pemilu, Era Sejarah, Pencarian Buku Open Library).
    3. **Library (`Pustaka`)** — Artikel tersimpan, buku, arsip edisi 8-jam sebelumnya, preferensi minat, dan status sumber terbuka.
  - Menangani `BackHandler` agar tombol Back dari Explore/Library kembali ke Briefing sebelum keluar aplikasi.
  - Mengelola modal/sheet global: `EditorialArticleReaderSheet`, `ArticleReaderSheet`, `QuestionDetailSheet`, `AlertEngineSheet`, `InterestProfileSheet`, dan `OpenSourceFeedsSheet`.

### B. Domain Layer (`domain/`)
- **`EditorialModels.kt`**: Model inti Raily sesuai Master Architecture:
  - `AppDestination` (`BRIEFING`, `EXPLORE`, `LIBRARY`)
  - `BriefingEnvironment` (`GENERAL`, `PERSONAL`)
  - `CadenceFilter` (`DAILY`, `MONTHLY` — **tidak ada Quarterly** sesuai keputusan produk)
  - `EpistemicClass` (`VERIFIED_FACT`, `OFFICIAL_STATEMENT`, `STATISTICAL_DATA`, `ACADEMIC_FINDING`, `INTERPRETATION`, `DISPUTED`)
  - `SourceCategory`, `EditorialArticle`, `EvidencePoint`, `AlternativeReadingLink`, `EditorialChartSpec`, `CuratedVideoItem`, `UsStateMonitorItem`, `HistoricalEditionRecord`, `DailyBriefingEdition`.
- **`Models.kt`**: Model pendukung untuk `AppLanguage`, `Horizon`, indikator makro, `ObservationSeries`, `DataPoint`, `ElectionRegion`, `HistoricalEra`, dan `InterestTopic`.
- **`AlertEngine.kt`**: Mesin evaluasi anomali sinyal berbasis ambang batas persentase, z-score historis, persistensi hari, dan tingkat kepercayaan.

### C. Data Layer (`data/`)
- **Lokal (`data/local/MeridianDatabase.kt`)**:
  - Database SQLite Room versi **3** (`meridian_local.db`) dengan `exportSchema = true` (tersimpan di `app/schemas/com.example.data.local.MeridianDatabase/3.json`).
  - Migrasi non-destruktif eksplisit **`MIGRATION_2_3`** (menambahkan tabel `user_prefs` tanpa menghapus bookmark/cache pengguna).
  - **6 Tabel Room**:
    1. `saved_questions` — Bookmark indikator/pertanyaan.
    2. `saved_books` — Bookmark artikel editorial & buku.
    3. `alert_rules` — Konfigurasi aturan deteksi anomali.
    4. `interest_prefs` — Topik minat Personal yang diaktifkan/nonaktifkan.
    5. `api_cache` — Cache JSON mentah untuk mode *offline-first* (GDELT, World Bank, Frankfurter FX, USGS, Wikimedia, dan ekstraksi artikel Readability4J).
    6. `user_prefs` — Preferensi persistensi `language` dan `reader_font_scale`.
- **Remote (`data/remote/`)**:
  - `OpenSourceApiClient.kt`: Klien OkHttp (timeout connect 10s, read 15s, call 20s) dengan parser defensif `org.json` untuk:
    - **GDELT Project DOC 2.0**: Live wire berita Bahasa Indonesia (`sourcelang:indonesian`) + Inggris (Indonesia/ASEAN & Global) dengan deduplikasi URL & judul.
    - **World Bank Open Data v2**: 7 seri indikator makro Indonesia (CPI, cadangan devisa, pertumbuhan PDB riil, utang pemerintah/PDB, transaksi berjalan, pengangguran, rasio Gini) + pembanding global.
    - **Frankfurter (ECB)**: Kurs referensi USD/IDR dan mata uang peer ASEAN/utama + deret 35 hari.
    - **USGS Earthquakes GeoJSON**: Data seismik domain publik Indonesia & global.
    - **Wikimedia On This Day**: Peristiwa sejarah harian berlisensi CC-BY-SA.
    - **Open Library Search API**: Pencarian buku real-time dengan sampul dan tautan katalog.
    - *(Catatan Technical Debt)*: Method `fetchOpenMeteoWeatherJson()` masih ada di file ini sebagai kode mati (*dead code*) karena UI cuaca sudah dihapus total — lihat `docs/04-tanggung-jawab-developer-berikutnya.md`.
  - `ArticleReaderExtractor.kt`: Ekstraktor baca bersih terinspirasi **ReadYou**, memakai **dankito/Readability4J** untuk menghapus iklan/navigasi HTML lalu mengonversi DOM bersih menjadi Markdown. Dilengkapi pengaman **HTTPS-only** dan **batas ukuran HTML 2 MB** untuk mencegah OOM.
  - `OpenSourceModels.kt`: DTO untuk seluruh respons API terbuka dan status feed (`IDLE`, `LOADING`, `LIVE`, `CACHED`, `ERROR`).
- **Repository (`data/repository/MeridianRepository.kt`)**: Mengorkestrasi pemuatan cache Room secara instan saat app dibuka, lalu me-refresh feed secara paralel (`coroutineScope` + `async`) serta menyimpan hasil ekstraksi artikel Readability4J ke cache lokal.
- **Catalog (`data/catalog/`)**:
  - `DemoEditionCatalog.kt`: Edisi demonstrasi Fase 2 yang lengkap dan jujur — memuat **6 artikel General** + **6 artikel Personal**, seluruhnya diberi tanda eksplisit `isDemonstration = true`, grafik Vico terverifikasi, 2 video institusional terkurasi, 16 negara bagian AS lintas 4 wilayah Sensus, dan 3 arsip edisi 8 jam.
  - `BilingualEditorialCatalog.kt`, `IndicatorCatalog.kt`, `ElectionsCatalog.kt`, `PersonalCatalog.kt`: Katalog referensi indikator makro, pemilu global, dan profil minat Personal.

### D. UI Layer (`ui/`)
- **Design System Broadsheet (`ui/theme/`)**:
  - `Color.kt`: Palet koran *Morning Newsprint* (`#FAF5E8` kertas, `#181614` tinta, `#C82E29` Crimson Masthead) dan *Evening Charcoal* (`#151412` kanvas, `#F3EEE3` tinta gading, `#E05752` aksen merah) serta kartu sorotan espresso (`#241C16`) dan warna kategori terkendali (`EditorialBlue`, `EditorialTeal`, `EditorialOchre`, `EditorialEmerald`, `EditorialPlum`).
  - `Type.kt` + `res/font/`: 4 keluarga font tipografi editorial:
    - `newsreader.ttf` (*Editorial Serif* — tajuk utama & masthead)
    - `public_sans.ttf` (*Humanist Sans-Serif* — isi artikel agar nyaman dibaca panjang)
    - `barlow_condensed.ttf` (*Condensed Display* — label rubrik & angka besar)
    - `ibm_plex_mono.ttf` (*Monospace* — angka tabular, timestamp WIB, kode dokumen, sumber)
  - `Theme.kt`: Menyediakan `LocalRailyPaper` CompositionLocal untuk token kertas, garis hairline, dan kontras mode siang/malam.
- **Layar Editorial Utama (`ui/editorial/`)**:
  - `BriefingScreen.kt`: Halaman depan bergaya koran — menampilkan tanggal, siklus edisi WIB, orientasi editorial singkat, estimasi waktu baca, switcher `General | Personal`, filter `Harian | Bulanan`, kartu artikel berhierarki, grafik Vico, video terkurasi, live wire GDELT, dan penutup edisi terbatas (*finite end-of-edition marker*).
  - `EditorialArticleReaderSheet.kt`: Layar baca panjang dengan pengatur ukuran font (`A- / A+`), badge kelas epistemik untuk tiap bukti (`VERIFIED_FACT`, `OFFICIAL_STATEMENT`, dll.), grafik data internal, bagian wajib **"Baca versi lain / Telusuri sumber asli"** lengkap dengan penjelasan perspektif tiap tautan, dan kotak *"Apa yang Perlu Dipantau Berikutnya"*.
  - `ExploreScreen.kt`: Riset terstruktur berdasarkan pilar institusi, peta 4 wilayah Sensus AS, kalender pemilu global, arsip sejarah, dan pencarian buku Open Library.
  - `LibraryScreen.kt`: Pustaka pribadi berisi artikel/buku tersimpan, riwayat edisi 8-jam, pengelolaan minat Personal, dan panel status sumber data.
- **Komponen Bersama (`ui/components/`)**:
  - `CommonComponents.kt`: `NewsprintBackdrop`, `HairlineDivider`, komponen masthead, switcher `ID | EN`, dan kontrol tema siang/malam.
  - `EditorialCharts.kt`: Pembungkus grafik native berbasis **Vico Compose M3 (`2.1.3`)** yang responsif di layar ponsel, selalu menampilkan judul, satuan, periode waktu, sumber, dan keterangan interpretasi.
  - `OpenSourceFeedsSheet.kt`: Sheet pemantau status & refresh manual seluruh feed terbuka.
- **Sheet Pendukung & Modul Legacy (`ui/general/`, `ui/personal/`)**:
  - `ArticleReaderSheet.kt`: Pembaca Markdown native berbasis `multiplatform-markdown-renderer-m3` untuk artikel live hasil ekstraksi Readability4J.
  - `GeneralScreen.kt`, `PersonalScreen.kt`, `ElectionsView.kt`, `OpenLibraryAndWikiCards.kt`: Sebagian komponennya masih digunakan ulang di `ExploreScreen` dan sheet modal; sisanya menjadi kandidat pembersihan setelah integrasi backend Fase 6.

---

## 4. Keamanan Front-End & Konfigurasi Manifest

1. **Zero Secret di APK**: Tidak ada API key `CONGRESS_GOV_API_KEY` atau `LLM_API_KEY` di dalam APK Android. Seluruh kunci rahasia hanya hidup di backend server.
2. **HTTPS-Only Network Policy**:
   - `app/src/main/res/xml/network_security_config.xml` menetapkan `cleartextTrafficPermitted="false"`.
   - `AndroidManifest.xml` menetapkan `android:usesCleartextTraffic="false"` dan `android:allowBackup="false"`.
3. **Hardening Reader**: `ArticleReaderExtractor` menolak URL non-HTTPS dan menghentikan pembacaan stream jika HTML melebihi `2 MB`.
4. **Minimisasi Serangan & Ukuran APK**: Library Firebase (termasuk `firebase-appcheck-debug`), Retrofit, dan Moshi yang tidak terpakai telah dihapus dari `app/build.gradle.kts`.

---

## 5. Daftar Pengujian Otomatis Front-End (`app/src/test/`)

Saat ini terdapat **15 unit & Robolectric tests** yang semuanya lulus:
- `MeridianCatalogAndAlertTest.kt`: Memverifikasi integritas katalog indikator, evaluasi `AlertEngine`, dan aturan filter.
- `OpenSourceParserTest.kt`: Memverifikasi parser defensif GDELT DOC 2.0 (ID & EN), World Bank, Frankfurter FX, USGS, Wikimedia, dan Readability4J HTML-to-Markdown.
- `ExampleRobolectricTest.kt` & `ExampleUnitTest.kt`: Verifikasi komponen Android di lingkungan Robolectric JVM.

---

## 6. Panduan Build & Test Android di Windows (Penting!)

Pada mesin pengembang Windows di dalam folder OneDrive, perhatikan 3 hal wajib berikut:
1. **Gunakan JBR Android Studio (JDK 21), BUKAN JDK 25 sistem**: Gradle 9.3.1 akan *hang* jika dijalankan memakai Oracle JDK 25 di PATH. Set `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`.
2. **Gunakan `gradle-wrapper.jar` secara langsung** karena repo menyimpan script POSIX `gradlew` tanpa `gradlew.bat`.
3. **Hindari lock OneDrive pada folder `app\build`** saat menjalankan CLI build dengan mengarahkan `buildDirectory` ke folder temp lokal (atau pause sinkronisasi OneDrive selama kompilasi).

Contoh perintah PowerShell untuk menjalankan test & build Debug APK:
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:JAVA_HOME\bin\java.exe" -classpath "gradle\wrapper\gradle-wrapper.jar" `
  org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug
```
