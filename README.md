<div align="center">

# R A I L Y

### Personal World Intelligence Briefing & Intellectual Newspaper

*Koran internasional bergaya broadsheet, taklimat intelijen institusional, jurnalisme data, dan jurnal intelektual pribadi — dirancang untuk sesi baca pagi 20–30 menit yang terstruktur, tenang, dan berbasis sumber primer.*

<p>
  <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Jetpack%20Compose-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Python%20FastAPI-009688?style=flat-square&logo=fastapi&logoColor=white" alt="Python FastAPI" />
  <img src="https://img.shields.io/badge/Database-PostgreSQL%2016%20%2B%20Room%20v3-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL 16 and Room v3" />
  <img src="https://img.shields.io/badge/Bahasa-ID%20%7C%20EN-C82E29?style=flat-square" alt="Bilingual ID EN" />
  <img src="https://img.shields.io/badge/Siklus%20Edisi-06%3A00%20%C2%B7%2014%3A00%20%C2%B7%2022%3A00%20WIB-181614?style=flat-square" alt="8-Hour WIB Cycles" />
</p>

[Unduh APK Android (Latest)](https://github.com/Rubeniacs/Raily/releases/tag/latest) · [Dokumentasi Lengkap](./docs/README.md) · [Arsitektur Front-End](./docs/01-frontend-android.md) · [Arsitektur Back-End](./docs/02-backend-api-pipeline.md) · [Tech Stack & Open-Source](./docs/03-tech-stack-dan-opensource.md) · [Panduan Developer](./docs/04-tanggung-jawab-developer-berikutnya.md)

</div>

---

## Unduh & Instal di HP Android

Anda dapat mengunduh file **`raily.apk`** secara langsung melalui halaman **GitHub Releases** (dibangun otomatis oleh GitHub Actions setiap ada pembaruan di branch `main`):

1. Buka **[Halaman Release Raily (Latest)](https://github.com/Rubeniacs/Raily/releases/tag/latest)** dari browser HP Android Anda, atau klik tautan unduh langsung:
   - **`https://github.com/Rubeniacs/Raily/releases/download/latest/raily.apk`**
2. Setelah selesai diunduh, buka file `raily.apk` dari *File Manager* / notifikasi unduhan.
3. Jika Android meminta izin instalasi dari browser, aktifkan **Izinkan dari sumber ini (*Allow from this source*)**, lalu ketuk **Instal**.
4. Syarat minimal: **Android 7.0 (API 24) atau lebih baru** dengan koneksi internet untuk memuat berita open-source live.

---

## Mengapa Raily Dibangun?

Kebanyakan aplikasi berita dan media sosial dioptimalkan untuk *click-through rate*, *infinite scroll*, dan sensasi harian. **Raily** mengambil pendekatan sebaliknya:

- **Bukan agregator headline biasa** — Raily dirancang agar sistem editorial melakukan riset awal dari dokumen primer, menyintesis konteks institusional, menjelaskan mekanismenya dalam Bahasa Indonesia yang natural, dan selalu menautkan sumber asli (*"Baca versi lain / Telusuri sumber asli"*).
- **Sesi baca terbatas (*finite reading*)** — Ada awal dan akhir yang jelas setiap edisi. Tanpa *infinite scroll*, tanpa fitur media sosial, tanpa notifikasi manipulatif, dan tanpa widget cuaca.
- **Disiplin epistemik ketat** — Memisahkan secara eksplisit antara **Fakta Terverifikasi**, **Pernyataan Resmi Institusi**, **Data Statistik**, **Temuan Akademik**, **Interpretasi**, dan **Sengketa**. RUU yang baru diajukan di Kongres AS tidak pernah ditulis seolah sudah menjadi undang-undang berlaku (*Public Law*), dan pernyataan resmi partai/pemerintah tidak otomatis dianggap fakta independen.

---

## Dua Lingkungan Editorial & Tiga Destinasi Utama

| Lingkungan Editorial | Fokus Utama |
| :--- | :--- |
| **General — Memahami Dunia** | Kongres AS (tahapan RUU & komite), Gedung Putih & Federal Register, 50 Negara Bagian AS (*Geographic Diversity Engine* lintas 4 wilayah Sensus), Tiongkok & PKT (pemisahan organ Politburo vs State Council vs NDRC/PBOC), Indonesia (DPR, Kemenkeu, BI, BPS), serta ekonomi & institusi internasional. |
| **Personal — Surat Kabar Intelektual** | Ekonomi politik & analisis institusi, sejarah perkembangan negara/korporasi, buku & penerbitan ilmiah, grafik jurnalisme data, filsafat & psikologi perilaku, ekonomi politik teknologi/AI, analisis kultural (film/gim/komik), dan temuan intelektual tak terduga (*serendipity*). |

Navigasi aplikasi dikunci secara ringkas pada **3 destinasi utama**:

1. **`Briefing` (`Edisi`)** — Pengalaman baca pagi bergaya koran (*General* & *Personal*, filter **Harian / Bulanan**, grafik Vico, video institusional terkurasi, live wire GDELT, dan penanda selesai edisi).
2. **`Explore` (`Jelajah`)** — Penelusuran riset terstruktur menurut institusi, 50 negara bagian AS, pemilu global, arsip sejarah, dan pencarian buku *Open Library*.
3. **`Library` (`Pustaka`)** — Artikel & buku tersimpan, arsip riwayat edisi 8 jam, preferensi minat Personal, dan monitor status sumber terbuka.

---

## Arsitektur Sistem

```mermaid
flowchart LR
    subgraph Sources["Sumber Primer & Data Terbuka (HTTPS Only)"]
        S1["Congress.gov API v3"]
        S2["Federal Register API v1"]
        S3["China Official (gov.cn / Xinhua)"]
        S4["Indonesia Policy & World Bank v2"]
        S5["GDELT DOC 2.0 · Open Library · Wikimedia"]
    end

    subgraph Backend["Back-End (backend/) — Python FastAPI + PostgreSQL 16"]
        SCH["APScheduler\n06:00 · 14:00 · 22:00 WIB"]
        ADP["Modular Source Adapters\nSHA-256 · Status Classification"]
        SYN["Editorial Synthesizer\nPrompt-Injection XML Fence"]
        QA["Hard-Fail Editorial QA Gate\nAnti-Hallucination & Dedup"]
        PG[("PostgreSQL 16\n12 Tabel Provenance\n(Alembic)")]
        API["FastAPI REST API\nBearer Auth · /healthz · /v1/*"]
    end

    subgraph Android["Front-End (app/) — Kotlin + Jetpack Compose"]
        REPO["MeridianRepository\nOffline-First Cache"]
        ROOM[("Room SQLite v3\n6 Tabel + MIGRATION_2_3")]
        VM["MeridianViewModel\nMVVM + StateFlow"]
        READ["Readability4J +\nCompose Markdown Reader"]
        UI["Broadsheet UI\nNewsprint / Charcoal · ID | EN\nVico Charts"]
    end

    S1 & S2 & S3 & S4 --> ADP
    SCH --> ADP --> SYN --> QA --> PG --> API
    API -. "Target Fase 6\n(Live Edition Sync)" .-> REPO
    S5 --> REPO
    REPO <--> ROOM
    REPO --> VM --> UI
    READ --> UI
```

---

## Fitur Utama & Teknologi Open-Source

### Front-End Android (`app/`)

- **Design System Broadsheet**: Kanvas *Morning Newsprint* (`#FAF5E8`) & *Evening Charcoal* (`#151412`), tipografi `Newsreader`, `Public Sans`, `Barlow Condensed`, dan `IBM Plex Mono`, garis kolom *hairline*, serta switcher **`ID | EN`** instan di masthead.
- **Mode Baca Bersih Offline-Cached**: Ditenagai **[Readability4J](https://github.com/dankito/Readability4J)** (`1.0.8`, terinspirasi arsitektur ReadYou) + **[Multiplatform Markdown Renderer M3](https://github.com/mikepenz/multiplatform-markdown-renderer)** (`0.35.0`), lengkap dengan kontrol font `A−` / `A+`, proteksi HTTPS-only, dan batas HTML `2 MB`.
- **Visualisasi Jurnalisme Data**: Grafik native Compose berbasis **[Vico](https://github.com/patrykandpatrick/vico)** (`2.1.3`) dengan satuan, periode, sumber, dan interpretasi yang eksplisit.
- **Penyimpanan Offline & Keamanan**: Room SQLite v3 (`exportSchema = true`, migrasi non-destruktif `MIGRATION_2_3`), `network_security_config.xml` HTTPS-only, `allowBackup="false"`, R8 minification & ProGuard, serta **nol API key rahasia di APK**.

### Back-End Editorial (`backend/`)

- **FastAPI + PostgreSQL 16 + SQLAlchemy 2.0 Async + Alembic**: 12 tabel ternormalisasi (`sources`, `institutions`, `documents`, `events`, `us_states`, `editions`, `articles`, `legislative_records`, `executive_actions`, `evidences`, `citations`, `state_coverage`).
- **5+ Modular Source Adapters**: `CongressGovAdapter`, `FederalRegisterAdapter`, `ChinaOfficialAdapter`, `IndonesiaOfficialAdapter`, `WorldBankMacroAdapter`, ditambah *Geographic Diversity Engine* untuk 50 negara bagian AS.
- **Hard-Fail Editorial QA Gate & Dedup**: Mengkarantina artikel yang tidak memiliki bukti terstruktur, salah klaim status RUU, memuat placeholder/domain palsu, atau tanpa tautan HTTPS *"Baca versi lain"*; serta menekan publikasi ulang peristiwa yang tidak berubah via *SHA-256 status fingerprinting*.
- **Penjadwalan 8 Jam & Kontainer Produksi**: APScheduler pada `06:00`, `14:00`, dan `22:00 WIB` (`Asia/Jakarta` dengan `tzdata`), container Docker non-root + `HEALTHCHECK`, serta validasi Bearer token konstan (`secrets.compare_digest`).

---

## Struktur Direktori

```text
raily/
├── app/                     # Aplikasi Android (Kotlin + Jetpack Compose + Room v3)
├── backend/                 # Layanan FastAPI, PostgreSQL 16, Alembic, Adapters, QA Gate, Scheduler
├── docs/                    # Dokumentasi mendalam arsitektur, tech stack, & handover developer
│   ├── README.md
│   ├── 01-frontend-android.md
│   ├── 02-backend-api-pipeline.md
│   ├── 03-tech-stack-dan-opensource.md
│   └── 04-tanggung-jawab-developer-berikutnya.md
└── gradle/                  # Gradle Wrapper & Version Catalog (libs.versions.toml)
```

---

## Menjalankan Proyek Secara Lokal

### 1. Front-End Android

1. Buka folder `raily/` di **Android Studio** (gunakan embedded JBR / JDK 21; `compileSdk 36`, `targetSdk 35`, `minSdk 24`).
2. Sync Gradle dan jalankan pada emulator atau perangkat Android.

Atau via PowerShell (Windows):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:JAVA_HOME\bin\java.exe" -classpath "gradle\wrapper\gradle-wrapper.jar" `
  org.gradle.wrapper.GradleWrapperMain testDebugUnitTest assembleDebug
```

### 2. Back-End Python (Lokal)

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt

# Jalankan unit & API test (10/10 tests)
.\.venv\Scripts\python.exe -m pytest -v

# Verifikasi migrasi SQL Alembic (offline)
.\.venv\Scripts\alembic.exe upgrade head --sql

# Jalankan server FastAPI
.\.venv\Scripts\uvicorn.exe app.main:app --reload --port 8000
```

### 3. Back-End Lengkap via Docker Compose

```bash
cd backend
cp .env.example .env
# Isi POSTGRES_PASSWORD, RAILY_API_TOKEN, CONGRESS_GOV_API_KEY, dan LLM_API_KEY di .env
docker compose up --build -d
```

Endpoint verifikasi cepat: `GET http://localhost:8000/healthz`

---

## Status Pengembangan & Kualitas

| Area | Status | Verifikasi Terakhir |
| :--- | :--- | :--- |
| **Android Broadsheet UI, Navigasi 3 Tab, & Hardening** | Selesai (Fase 1–2) | `testDebugUnitTest assembleDebug` lulus (**15/15 tests**, 0 warning, debug APK `22.08 MB`) |
| **Backend FastAPI, 12 Tabel Alembic/ORM, 5 Adapters, QA Gate, Scheduler** | Selesai (Fase 3) | `pytest -v` lulus (**10/10 tests**), `alembic upgrade/downgrade --sql` lulus |
| **Live LLM Synthesis, Persistensi DB, & Endpoint `/v1/editions/*`** | Tahap Berikutnya (Fase 4–5) | `UnconfiguredLLMProvider` aktif (fail-closed tanpa halusinasi) |
| **Sinkronisasi Android ↔ Backend & QA Perangkat Fisik** | Tahap Berikutnya (Fase 6–10) | Android memakai `DemoEditionCatalog` (berlabel eksplisit `isDemonstration = true`) + live open feeds |

> **Catatan Kesiapan Produksi**: Raily saat ini berada pada status **fondasi terverifikasi (belum rilis produksi)** hingga Fase 4–10 diselesaikan. Lihat panduan rinci peran dan checklist lengkap di **[docs/04-tanggung-jawab-developer-berikutnya.md](./docs/04-tanggung-jawab-developer-berikutnya.md)**.
