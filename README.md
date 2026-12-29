<div align="center">

# R A I L Y

### Personal World Intelligence Briefing & Intellectual Newspaper

*Koran internasional bergaya broadsheet cetak, taklimat intelijen institusional, jurnalisme data, dan jurnal intelektual pribadi — 100% berbasis sumber open-source & dokumen primer untuk sesi baca pagi 20–30 menit yang tenang dan terstruktur.*

<p>
  <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Jetpack%20Compose-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Python%20FastAPI-009688?style=flat-square&logo=fastapi&logoColor=white" alt="Python FastAPI" />
  <img src="https://img.shields.io/badge/Database-PostgreSQL%2016%20%2B%20Room%20v4-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL 16 and Room v4" />
  <img src="https://img.shields.io/badge/Tests-29%2F29%20Passing-266B4B?style=flat-square" alt="29 of 29 Tests Passing" />
  <img src="https://img.shields.io/badge/Bahasa-ID%20%7C%20EN-C82E29?style=flat-square" alt="Bilingual ID EN" />
  <img src="https://img.shields.io/badge/Siklus%20Edisi-06%3A00%20%C2%B7%2014%3A00%20%C2%B7%2022%3A00%20WIB-181614?style=flat-square" alt="8-Hour WIB Cycles" />
</p>

**[Unduh APK Android (`raily.apk`)](https://github.com/Rubeniacs/Raily/releases/tag/latest)** · [Dokumentasi](./docs/README.md) · [Front-End](./docs/01-frontend-android.md) · [Back-End](./docs/02-backend-api-pipeline.md) · [Tech Stack](./docs/03-tech-stack-dan-opensource.md) · [Handover Developer](./docs/04-tanggung-jawab-developer-berikutnya.md) · [Laporan QA & Produksi](./docs/05-qa-dan-kesiapan-produksi.md)

</div>

---

## Unduh & Instal di HP Android

File **`raily.apk`** (`v1.0.0`) dibangun otomatis oleh GitHub Actions setiap kali ada pembaruan di branch `main`:

1. Buka **[Halaman Release Raily (Latest)](https://github.com/Rubeniacs/Raily/releases/tag/latest)** atau unduh langsung dari browser HP Android Anda:
   - **`https://github.com/Rubeniacs/Raily/releases/download/latest/raily.apk`**
2. Buka file `raily.apk` setelah unduhan selesai.
3. Jika Android meminta izin instalasi, aktifkan **Izinkan dari sumber ini (*Allow from this source*)**, lalu ketuk **Instal**.
4. **Syarat**: Android **7.0 (API 24)+** dengan koneksi internet aktif. Aplikasi langsung bekerja mandiri dengan sumber open-source tanpa memerlukan konfigurasi API key.

---

## Filosofi Produk & Apa yang Membedakan Raily

- **100% Berita & Dokumen Open-Source (Tanpa Media Komersial Tertutup & Tanpa Dummy)**: Seluruh berita langsung berasal dari sumber terbuka, Creative Commons, dan domain publik (`GDELT Project DOC 2.0`, `Global Voices CC-BY`, `Wikinews CC-BY`, `US Federal Register API v1`, `US Congress.gov RSS`, `The Conversation CC-BY-ND`, `Wikimedia CC-BY-SA`, `World Bank Open Data v2`, `Frankfurter ECB`, `Open Library`, `USGS`).
- **Tampilan Cetak Non-Card + Latar Gelombang Geometri Dua Warna**: Meninggalkan *card-stack UI* generik — menggunakan kanvas kertas arsip bertekstur dengan benturan dua medan gelombang lingkaran geometri multi-harmonik (*Vermilion Crimson × Deep Editorial Cobalt*), *full-bleed editorial photography* dengan *drop-cap* serif, spread 2-kolom berbatas *hairline*, indeks bernomor tabuler (`01`, `02`, `03`), dan pita *deep espresso ink*.
- **Sesi Baca Terbatas (*Finite Reading*)**: Memiliki awal dan akhir edisi yang jelas (`◆ AKHIR EDISI ◆`). Tanpa *infinite scroll*, tanpa fitur sosial, tanpa notifikasi adiktif, tanpa widget cuaca, dan tanpa filter kuartalan (fokus **Harian** & **Bulanan**).
- **Disiplin Epistemik & Hard-Fail QA Gate**: Memisahkan secara tegas `VERIFIED_FACT`, `OFFICIAL_STATEMENT`, `STATISTICAL_DATA`, `ACADEMIC_FINDING`, `INTERPRETATION`, dan `DISPUTED`. RUU Kongres AS yang belum disahkan tidak pernah ditulis sebagai *Public Law*, dan setiap artikel wajib menyertakan tautan HTTPS **"Baca versi lain / Telusuri sumber asli"**.

---

## Dua Lingkungan Editorial & Tiga Destinasi

| Lingkungan | Cakupan Utama |
| :--- | :--- |
| **General — Memahami Dunia** | Kongres AS (tahapan RUU & komite), Gedung Putih & Federal Register, 50 Negara Bagian AS (*Geographic Diversity Engine* di 4 wilayah Sensus), Tiongkok & institusi PKT, Indonesia & kebijakan publik, serta ekonomi internasional. |
| **Personal — Jurnal Intelektual** | Esai akademik lintas ekonomi politik, sejarah evolusi institusi, buku & penerbitan ilmiah, jurnalisme data/grafik, filsafat/psikologi perilaku, teknologi/AI, dan analisis kultural (bukan aplikasi tugas kuliah). |

Navigasi utama dikunci pada **3 destinasi**:

1. **`Briefing`** — Halaman koran pagi (*General* & *Personal*, filter `Harian | Bulanan`, grafik Vico live, dan penutup edisi terbatas).
2. **`Explore` (`Jelajah`)** — Direktori riset institusi live, monitor diversitas 50 negara bagian AS, kalender pemilu, almanak sejarah Wikimedia, dan pencarian buku Open Library.
3. **`Library` (`Pustaka`)** — Artikel tersimpan, arsip riwayat edisi 8 jam tersinkronisasi (Room v4), registri dokumen primer open-source, dan preferensi minat Personal.

---

## Arsitektur Sistem End-to-End (Fase 1–10)

```mermaid
flowchart LR
    subgraph Sources["100% Sumber Open-Source & Domain Publik (HTTPS Only)"]
        S1["GDELT DOC 2.0 · Global Voices (CC-BY) · Wikinews"]
        S2["US Congress.gov · Federal Register API v1 (Public Domain)"]
        S3["The Conversation (CC-BY-ND) · Wikimedia (CC-BY-SA)"]
        S4["World Bank v2 · Frankfurter ECB · Open Library · USGS"]
    end

    subgraph Backend["Back-End (backend/) — FastAPI + PostgreSQL 16"]
        SCH["APScheduler\n06:00 · 14:00 · 22:00 WIB"]
        ADP["8 Modular Source Adapters\nSHA-256 · Status Classification"]
        SYN["Pluggable Synthesizer\nGemini · OpenAI · Deterministic\n(Prompt-Injection XML Fence)"]
        QA["Hard-Fail QA Gate\nPUBLISHED vs QUARANTINED\n& Dedup Fingerprint"]
        PG[("PostgreSQL 16\n12 Tabel + Seed 50 US States\n(Alembic 0001 → 0002)")]
        API["FastAPI REST API\nBearer Auth · Rate Limit 429\n/v1/editions/* · /v1/articles/*"]
    end

    subgraph Android["Front-End (app/) — Kotlin + Jetpack Compose"]
        NET["RailyBackendClient +\nLiveEditorialFetcher\n(HTTPS-Only · 2 MB Cap)"]
        ROOM[("Room SQLite v4\n7 Tabel + MIGRATION_2_3 & 3_4\n(Offline-First Cache)")]
        VM["MeridianViewModel\nMVVM + StateFlow"]
        READ["Readability4J +\nMarkdown Renderer M3"]
        UI["Non-Card Broadsheet UI\nWave-Circle Backdrop · ID | EN\nVico Charts"]
    end

    S1 & S2 & S3 & S4 --> ADP
    SCH --> ADP --> SYN --> QA --> PG --> API
    API --> NET
    S1 & S2 & S3 & S4 --> NET
    NET <--> ROOM
    ROOM --> VM --> UI
    READ --> UI
```

---

## Ringkasan Teknologi & Fitur

### Front-End Android (`app/` — `com.raily.editorial`, `v1.0.0`)

- **UI & Visual**: Jetpack Compose Material 3, kanvas *Morning Newsprint* & *Evening Charcoal* dengan latar benturan gelombang lingkaran geometri, tipografi `Newsreader`, `Public Sans`, `Barlow Condensed`, `IBM Plex Mono`, dan switcher `ID | EN`.
- **Reader & Grafik Open-Source**: **[Readability4J](https://github.com/dankito/Readability4J)** (`1.0.8`), **[Multiplatform Markdown Renderer M3](https://github.com/mikepenz/multiplatform-markdown-renderer)** (`0.35.0`), **[Vico Charts](https://github.com/patrykandpatrick/vico)** (`2.1.3`), **Coil** (`2.7.0`), **OkHttp** (`4.10.0`).
- **Penyimpanan & Integrasi**: Room SQLite **v4** (`exportSchema = true`, migrasi non-destruktif `MIGRATION_2_3` & `MIGRATION_3_4`, tabel `edition_history`), `RailyBackendClient` untuk sinkronisasi ke FastAPI backend, serta fallback mulus ke `LiveEditorialFetcher` open-source langsung.
- **Keamanan APK**: `network_security_config.xml` HTTPS-only, `allowBackup="false"`, R8 minification & ProGuard, batas HTML `2 MB`, dan **nol API key rahasia di APK**.

### Back-End Editorial (`backend/` — FastAPI `v1.0.0`)

- **Database & Migrasi**: PostgreSQL 16 + SQLAlchemy 2.0 Async (`asyncpg`) + Alembic (`0001_initial_schema` 12 tabel provenance & editorial + `0002_seed_50_us_states` 50 negara bagian AS).
- **8 Source Adapters**: `IndonesiaOfficialAdapter`, `FederalRegisterAdapter`, `CongressGovAdapter`, `ChinaOfficialAdapter`, `WorldBankMacroAdapter`, `TheConversationAdapter`, `WikimediaHistoryAdapter`, dan `OpenLibraryBooksAdapter`.
- **AI Editorial & QA Pipeline**: `GeminiLLMProvider`, `OpenAICompatibleLLMProvider`, `DeterministicGroundedSynthesizer` (zero-fabrication), XML prompt-injection fence, SHA-256 duplicate suppression, dan karantina otomatis (`QUARANTINED`) oleh `run_editorial_qa_gate()`.
- **API, Keamanan & Produksi**: `/healthz`, `/v1/editions/latest`, `/v1/editions/history`, `/v1/articles/{id}`, `/v1/explore/institutions`, `/v1/explore/us-states/{code}`, `/v1/admin/cycles/trigger`, timing-safe Bearer auth (`secrets.compare_digest`), sliding-window rate limiter (`HTTP 429`), Dockerfile non-root, `backend/deploy/Caddyfile` (auto-HTTPS), `backend/deploy/backup_postgres.sh`, dan CI/CD GitHub Actions (`.github/workflows/ci-full.yml` + `android-release.yml`).

---

## Menjalankan Proyek Secara Lokal

### 1. Back-End Python (Lokal & Test)

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt

# Jalankan seluruh 12 test (DB pipeline, QA gate, dedup, auth, rate limit, API)
.\.venv\Scripts\python.exe -m pytest -v

# Verifikasi migrasi SQL Alembic (0001 -> 0002)
.\.venv\Scripts\alembic.exe upgrade head --sql

# Jalankan FastAPI lokal
.\.venv\Scripts\uvicorn.exe app.main:app --reload --port 8000
```

### 2. Back-End Produksi via Docker Compose

```bash
cd backend
cp .env.example .env
# Isi POSTGRES_PASSWORD, RAILY_API_TOKEN, dan LLM_API_KEY di backend/.env
docker compose up --build -d
curl -fsS http://127.0.0.1:8000/healthz
```

### 3. Front-End Android

1. Buka folder `raily/` di **Android Studio** (gunakan embedded JBR / JDK 21; `compileSdk 36`, `targetSdk 35`, `minSdk 24`).
2. Atau via PowerShell Windows:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:JAVA_HOME\bin\java.exe" -classpath "gradle\wrapper\gradle-wrapper.jar" `
  org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug
```

Untuk menyambungkan APK ke server backend pribadi Anda saat build:

```bash
./gradlew assembleRelease \
  -PRAILY_BACKEND_BASE_URL="https://api.raily.yourdomain.com" \
  -PRAILY_BACKEND_TOKEN="<RAILY_API_TOKEN>"
```

---

## Status Pengembangan & Verifikasi (Fase 1 – Fase 10)

| Fase | Komponen | Status | Hasil Verifikasi |
| :--- | :--- | :--- | :--- |
| **Fase 1–3** | Broadsheet UI, Navigasi 3 Tab, Hardening APK, Fondasi Backend 12 Tabel | **Selesai** | Terverifikasi |
| **Fase 4–5** | Persistensi DB, Pluggable LLM Synthesizer, QA Quarantine, Endpoint `/v1/*`, Rate Limit, Seed 50 US States | **Selesai** | **12/12 Pytest PASSED** · Alembic `0001→0002` & `downgrade` sukses |
| **Fase 6–7** | Android `RailyBackendClient`, Room v4 `MIGRATION_3_4`, 100% Berita Open-Source + 3 Adapter Personal, Desain Gelombang Geometri | **Selesai** | **17/17 Android Tests PASSED** · 0 warning · `raily.apk` (`22.19 MB`) |
| **Fase 8–10** | Full-Stack CI/CD, Auto-Release APK, `Caddyfile` HTTPS, Script Backup Postgres, & Laporan QA | **Selesai (Kandidat Produksi)** | Lihat **[docs/05-qa-dan-kesiapan-produksi.md](./docs/05-qa-dan-kesiapan-produksi.md)** untuk 2 langkah ops final (kredensial server produksi + uji 2 HP fisik). |
