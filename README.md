<div align="center">

# R A I L Y

### Single-Page World Intelligence Feed with Editorial Masthead

*Feed vertikal satu halaman bergaya editorial dengan kepala koran klasik `The Raily` — untuk memahami kebijakan pemerintah, ekonomi global, terobosan sains, dan riset teknologi dalam Bahasa Indonesia & Inggris tanpa teks teknis atau lisensi.*

<p>
  <img src="https://img.shields.io/badge/Version-v2.2.0-C82E29?style=flat-square" alt="Version 2.2.0" />
  <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Jetpack%20Compose-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Python%20FastAPI-009688?style=flat-square&logo=fastapi&logoColor=white" alt="Python FastAPI" />
  <img src="https://img.shields.io/badge/Database-PostgreSQL%2016%20%2B%20Room%20v5-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL 16 and Room v5" />
  <img src="https://img.shields.io/badge/Tests-40%2F40%20Passing-266B4B?style=flat-square" alt="40 of 40 Tests Passing" />
  <img src="https://img.shields.io/badge/Bahasa-ID%20%7C%20EN-1F4E8C?style=flat-square" alt="Bilingual ID EN" />
</p>

<p>
  <a href="https://github.com/Rubeniacs/Raily/releases/download/latest/raily-v2.2.0.apk">
    <img src="https://img.shields.io/badge/Download%20APK-Raily%20v2.2.0%20(Latest)-C82E29?style=for-the-badge&logo=android&logoColor=white" alt="Download Raily v2.2.0 APK" />
  </a>
  &nbsp;
  <a href="https://github.com/Rubeniacs/Raily/releases/download/v1.0.0-demo/raily-v1.0.0-demo.apk">
    <img src="https://img.shields.io/badge/Download%20Demo-Raily%20v1.0.0%20Demo-1F4E8C?style=for-the-badge&logo=android&logoColor=white" alt="Download Raily v1.0.0 Demo APK" />
  </a>
</p>

[Semua Releases](https://github.com/Rubeniacs/Raily/releases) · [Dokumentasi](./docs/README.md) · [Front-End](./docs/01-frontend-android.md) · [Back-End](./docs/02-backend-api-pipeline.md) · [Tech Stack](./docs/03-tech-stack-dan-opensource.md) · [Handover Developer](./docs/04-tanggung-jawab-developer-berikutnya.md) · [Laporan QA & Produksi](./docs/05-qa-dan-kesiapan-produksi.md)

</div>

---

## Unduh Aplikasi Raily (Versi Terbaru & Versi Demo)

Aplikasi Android dibangun otomatis oleh GitHub Actions dan tersedia dalam dua pilihan di halaman unduhan:

| Versi | File APK | Tautan Unduh Langsung | Keterangan |
| :--- | :--- | :--- | :--- |
| **`v2.2.0` (Terbaru)** | `raily-v2.2.0.apk` | **[Unduh `raily-v2.2.0.apk`](https://github.com/Rubeniacs/Raily/releases/download/latest/raily-v2.2.0.apk)** | Versi terbaru — Masthead atas `The Raily` (`General · Dunia` & `Personal · Jurnal`, tanpa durasi baca/bar open-source) + *scrolling feed* satu halaman `v2.0.0`, tanggal & kurasi terbaru |
| **Latest Alias** | `raily.apk` | **[Unduh `raily.apk`](https://github.com/Rubeniacs/Raily/releases/download/latest/raily.apk)** | Tautan permanen ke build terbaru (`v2.2.0`) |
| **`v1.0.0-demo` (Versi Demo)** | `raily-v1.0.0-demo.apk` | **[Unduh `raily-v1.0.0-demo.apk`](https://github.com/Rubeniacs/Raily/releases/download/v1.0.0-demo/raily-v1.0.0-demo.apk)** | Versi demo arsip awal |
| **Semua Rilis** | Releases | **[Buka Halaman GitHub Releases](https://github.com/Rubeniacs/Raily/releases)** | Lihat seluruh rilis (`v2.2.0` & `v1.0.0-demo`) beserta catatan lengkap |

### Cara Instal di HP Android

1. Jika sebelumnya pernah menginstal Raily versi lama di HP, **uninstall dulu aplikasi Raily lama** agar tidak terjadi konflik *signing* APK.
2. Ketuk tombol **[Download APK — Raily v2.2.0](https://github.com/Rubeniacs/Raily/releases/download/latest/raily-v2.2.0.apk)** di atas langsung dari browser HP Android Anda.
3. Buka file `raily-v2.2.0.apk` setelah unduhan selesai.
4. Aktifkan **Izinkan dari sumber ini (*Allow from this source*)** bila diminta Android, lalu ketuk **Instal**.
5. **Syarat**: Android **7.0 (API 24)+** dengan koneksi internet aktif. Aplikasi langsung bekerja mandiri (*standalone*) tanpa perlu konfigurasi API key apa pun.

---

## Pengalaman Pengguna & Keunggulan Raily

- **Masthead Klasik `The Raily` + *Scrolling Feed* Satu Halaman (`v2.0.0`)**: Bagian atas memakai kepala koran crimson serif `The Raily` (`ID | EN`, tanggal hari ini, `◆ EDISI PAGI · 06:00 WIB ◆` tanpa teks durasi baca, serta `General · Dunia` | `Personal · Jurnal` tanpa bilah sumber open-source), sedangkan bagian bawah tetap mempertahankan *scrolling feed* satu halaman yang bersih dan mulus (tanpa bilah 3-tab bawah) di atas latar benturan dua gelombang lingkaran geometri (*Morning Newsprint* & *Evening Charcoal*).
- **Headline & Tanggal Terkurasi Ketat**: Seluruh kiriman diurutkan dari yang paling mutakhir (*newest-first*), otomatis menyaring artikel usang (>90 hari) serta konten hiburan/fandom, dan menampilkan tanggal manusiawi yang utuh (`Hari ini · 30 Des 2026`, `28 Des 2026`) tanpa terpotong.
- **Tipografi Baca Bersih & Tanpa Label Teknis**: Seluruh teks artikel menggunakan perataan kiri-kanan (*justified*) dengan spasi indentasi di awal paragraf, bebas potongan kode HTML/markdown/lisensi mentah, tanpa teks `CC-BY`, tanpa bar status sumber teknis, dan tanpa teks durasi baca. Mendukung **Baca Artikel Penuh**, **Simpan Markah (*Saved*)**, **Catatan Pribadi (*My Note*)**, **Bagikan (*Share*)**, pencarian instan, filter **`Semua | Harian | Bulanan`**, serta pilihan bahasa **`ID | EN`**.
- **Mesin Kurasi 150 Pertanyaan Riset di Balik Layar**: Di belakang antarmuka editorial yang tenang, Raily menyaring sumber primer dunia secara otomatis — mencakup legislasi & regulasi pemerintah (AS, Indonesia, Tiongkok), bank sentral & ekonomi global (*Federal Reserve, BIS, Bank of England, WTO*), makalah ilmiah terbaru (*Nature, NASA, arXiv, OpenAlex*), serta rilis rekayasa resmi dari perusahaan teknologi utama.

---

## Arsitektur Sistem End-to-End

```mermaid
flowchart LR
    subgraph Sources["Sumber Primer & Terbuka (HTTPS Only)"]
        S1["US Congress.gov · Federal Register API v1 · Federal Reserve"]
        S2["The Conversation (ID & Global) · Global Voices (ID & Global) · Wikinews"]
        S3["arXiv API · OpenAlex Peer-Reviewed Works"]
        S4["OpenAI · Google DeepMind · NVIDIA · Microsoft Research · Apple ML"]
        S5["IMF · BIS · WTO · World Bank Open Data v2"]
    end

    subgraph Backend["Back-End (backend/) — FastAPI + PostgreSQL 16"]
        ENG["150-Question Silent Filter\nChange Detection & Dedup"]
        QA["Hard-Fail Editorial QA Gate\nPUBLISHED vs QUARANTINED"]
        PG[("PostgreSQL 16\n18 Tabel (Alembic 0001 → 0003)")]
        API["FastAPI REST API\nBearer Auth · Rate Limit 429\n/v1/briefing/today · /v1/notes"]
    end

    subgraph Android["Front-End (app/) — Single-Page Compose Feed"]
        FETCH["IntelligenceV2Fetcher\nDual-Mode (Backend + Direct)\n& Prose Sanitizer"]
        ROOM[("Room SQLite v5\nOffline Feed Cache, Bookmarks\n& Personal Notes")]
        READ["In-App Full Reader\n(Readability4J)"]
        UI["Single-Page Vertical Feed\nPoster Canvas · ID | EN\nJustified + Indented Prose"]
    end

    S1 & S2 & S3 & S4 & S5 --> ENG --> QA --> PG --> API --> FETCH
    S1 & S2 & S3 & S4 & S5 --> FETCH
    FETCH <--> ROOM --> UI
    READ --> UI
```

---

## Ringkasan Teknologi

### Front-End Android (`app/` — `com.raily.editorial`, `v2.2.0`)

- **Antarmuka**: Jetpack Compose Material 3, masthead klasik `The Raily` (`General · Dunia` | `Personal · Jurnal`) + *single-page vertical scrolling feed* (`v2.0.0`), `NewsprintBackdrop` gelombang geometri dua warna, tipografi `Newsreader` & `Public Sans`, mode Siang/Malam, serta switcher **`ID | EN`**.
- **Mode Baca & Sanitasi Konten**: Ekstraktor artikel penuh berbasis **Readability4J** (`1.0.8`) dan pembersih teks internal yang menghapus seluruh tag HTML, *shortcode*, templat wiki, dan teks teknis sebelum dirender.
- **Penyimpanan Lokal**: **Room SQLite v5** (`exportSchema = true`, migrasi non-destruktif `MIGRATION_2_3`, `MIGRATION_3_4`, dan `MIGRATION_4_5`) untuk cache *feed* offline, daftar kiriman tersimpan, dan catatan pribadi pengguna.
- **Keamanan**: `network_security_config.xml` wajib HTTPS, `allowBackup="false"`, batas ukuran respons `2 MB`, R8/ProGuard pada build rilis, dan nol kredensial rahasia di dalam APK.

### Back-End Kurasi (`backend/` — FastAPI `v1.0.0`)

- **Database & Migrasi**: PostgreSQL 16 + SQLAlchemy 2.0 Async + Alembic (`0001_initial_schema` → `0002_seed_50_us_states` → `0003_v2_intelligence_desk`, total **18 tabel** terstruktur untuk dokumen, jejak perubahan peristiwa, legislasi, makalah ilmiah, proyek teknologi, kiriman briefing, dan catatan riset).
- **Adapter Modular & Mesin Seleksi**: Mengambil pembaruan terjadwal (`06:00`, `14:00`, `22:00 WIB` via APScheduler), mendeteksi perubahan status memakai *fingerprint* SHA-256, dan memvalidasi kualitas lewat *Hard-Fail QA Gate*.
- **Keamanan & Deployment**: Autentikasi Bearer *timing-safe* (`secrets.compare_digest`), *sliding-window rate limiter* (`HTTP 429`), Dockerfile non-root, konfigurasi HTTPS otomatis (`backend/deploy/Caddyfile`), skrip pencadangan PostgreSQL (`backend/deploy/backup_postgres.sh`), dan CI/CD GitHub Actions (`.github/workflows/ci-full.yml` & `android-release.yml`).

---

## Menjalankan Proyek Secara Lokal

### 1. Back-End Python (Test & Server Lokal)

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt

# Jalankan seluruh 17 test backend
.\.venv\Scripts\python.exe -m pytest -v

# Verifikasi migrasi SQL Alembic (0001 -> 0003)
.\.venv\Scripts\alembic.exe upgrade head --sql

# Jalankan server FastAPI lokal
.\.venv\Scripts\uvicorn.exe app.main:app --reload --port 8000
```

### 2. Back-End Produksi via Docker Compose

```bash
cd backend
cp .env.example .env
# Isi POSTGRES_PASSWORD, RAILY_API_TOKEN, dan opsional LLM_API_KEY di backend/.env
docker compose up --build -d
curl -fsS http://127.0.0.1:8000/healthz
```

### 3. Front-End Android

1. Buka repositori ini di **Android Studio** (JDK 21 / Embedded JBR; `compileSdk 36`, `targetSdk 35`, `minSdk 24`).
2. Atau jalankan tes & build APK melalui PowerShell Windows:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:JAVA_HOME\bin\java.exe" "-Dorg.gradle.appname=gradlew" `
  -classpath "gradle\wrapper\gradle-wrapper.jar" `
  org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug
```

Untuk menyambungkan APK ke server backend pribadi Anda saat kompilasi rilis:

```bash
./gradlew assembleRelease \
  -PRAILY_BACKEND_BASE_URL="https://api.raily.yourdomain.com" \
  -PRAILY_BACKEND_TOKEN="<RAILY_API_TOKEN>"
```

---

## Status Pengujian & Kualitas

| Lapisan | Cakupan Pengujian | Status |
| :--- | :--- | :--- |
| **Back-End (`pytest -v`)** | 18 tabel SQLAlchemy, Alembic `0001→0003`, registri 150 pertanyaan, *change detection* & deduplikasi, klasifikasi sains/teknologi, QA Gate, Bearer auth, & rate limiter | **17 / 17 PASSED** |
| **Android (`testDebugUnitTest`)** | Kurasi & interleaving *feed* `ID | EN`, ekstraksi multi-paragraf, format tanggal natural, sanitasi HTML/kode/lisensi, serialisasi JSON cache offline, & skema Room v5 | **22 / 22 PASSED** |
| **CI/CD & Rilis Otomatis** | `.github/workflows/ci-full.yml` (hygiene + Backend + Android) & `.github/workflows/android-release.yml` (publikasi `raily.apk`) | **Aktif di `main`** |
