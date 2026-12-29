# Dokumentasi Arsitektur & Pengembangan — RAILY

> **Raily** adalah aplikasi **Personal World Intelligence Briefing & Intellectual Newspaper** yang dirancang untuk menggantikan kebiasaan membuka banyak media sosial dan portal berita di pagi hari. Raily memadukan koran internasional bergaya *broadsheet*, taklimat intelijen institusional, jurnalisme data, dan jurnal intelektual pribadi dalam sesi baca terstruktur berdurasi 20–30 menit (**tanpa infinite scroll, tanpa algoritma engagement, tanpa widget cuaca**).

---

## Peta Dokumentasi (`docs/`)

| Dokumen | Fokus Pembahasan | Target Pembaca |
| :--- | :--- | :--- |
| **[01-frontend-android.md](./01-frontend-android.md)** | Arsitektur Android (Kotlin + Jetpack Compose), MVVM, peta lengkap seluruh file `app/`, Design System Broadsheet, Room DB v3, Readability4J, Vico Charts, keamanan APK, dan panduan build Windows/OneDrive. | Android Engineer, UI/UX Designer |
| **[02-backend-api-pipeline.md](./02-backend-api-pipeline.md)** | Arsitektur Backend (Python FastAPI + PostgreSQL 16 + Alembic + APScheduler), 12 tabel provenance & editorial, 5+ Source Adapters resmi, Hard-Fail QA Gate, Prompt-Injection Fence, jadwal 06:00/14:00/22:00 WIB, dan Docker Compose. | Backend Engineer, AI Systems Engineer, DevOps |
| **[03-tech-stack-dan-opensource.md](./03-tech-stack-dan-opensource.md)** | Daftar lengkap seluruh bahasa, framework, library open-source beserta versi persis dan lisensinya, sumber data publik (tanpa kunci & berkunci), serta komponen yang sengaja dihapus/dilarang. | Tech Lead, Auditor Lisensi, Developer Baru |
| **[04-tanggung-jawab-developer-berikutnya.md](./04-tanggung-jawab-developer-berikutnya.md)** | Daftar tanggung jawab (*responsibilities*) per peran, Roadmap Fase 4–10, Known Issues & technical debt, aturan editorial/epistemik, dan aturan Git/Security hygiene. | Seluruh Developer Penerus, QA, Release Manager |
| **[05-qa-dan-kesiapan-produksi.md](./05-qa-dan-kesiapan-produksi.md)** | Laporan QA akhir Fase 4–10, hasil 29 pengujian otomatis (Backend + Android), penilaian keamanan & editorial, instruksi deployment HTTPS + backup Postgres, dan checklist sign-off produksi. | QA Engineer, DevOps, Release Manager |

---

## Filosofi & Prinsip Inti Produk

1. **Dua Lingkungan Editorial yang Terpisah Tegas**:
   - **General (Memahami Dunia)**: Menjelaskan perkembangan penting di Kongres AS, Gedung Putih & lembaga federal, 50 negara bagian AS (dengan *Geographic Diversity Engine*), Tiongkok & Partai Komunis Tiongkok (PKT), Indonesia (DPR, Kemenkeu, BI, BPS), ekonomi internasional, dan kawasan global lainnya.
   - **Personal (Surat Kabar Intelektual)**: Ekonomi politik, sejarah institusi, buku & penerbitan ilmiah, jurnalisme data/grafik, filsafat/psikologi perilaku, ekonomi politik teknologi/AI, analisis kultural (film/gim/komik dari kacamata institusi), serta temuan intelektual tak terduga (*serendipity*). **Bukan** aplikasi tugas kuliah/mahasiswa.
2. **Bahasa Indonesia Natural + Dukungan Bilingual (`ID | EN`)**:
   - Default utama adalah Bahasa Indonesia yang natural dan presisi, sambil mempertahankan nama institusi resmi internasional (`Congressional Budget Office`, `Federal Register`, `Politburo Standing Committee`, `National Development and Reform Commission`, `Federal Reserve`).
   - Pengguna tetap dapat berpindah instan `ID | EN` dari masthead koran.
3. **Disiplin Epistemik & Anti-Halusinasi**:
   - Memisahkan secara tegas **Fakta Terverifikasi**, **Pernyataan Resmi Institusi**, **Data Statistik**, **Temuan Akademik**, **Interpretasi**, dan **Sengketa/Belum Terkonfirmasi**.
   - RUU yang baru diperkenalkan di Kongres AS **tidak boleh pernah** ditulis seolah-olah sudah menjadi undang-undang berlaku (*Public Law*).
   - Pernyataan resmi pemerintah/partai (termasuk PKT/State Council) selalu dilabeli sebagai `OFFICIAL_STATEMENT`, bukan fakta terverifikasi independen.
   - Setiap artikel wajib menyertakan bagian **"Baca versi lain / Telusuri sumber asli"** dengan tautan HTTPS nyata dan penjelasan perspektif sumber.
4. **Sesi Baca Terbatas (*Finite Reading*) & Siklus 8 Jam**:
   - Edisi disusun ulang oleh scheduler backend pada **06:00, 14:00, dan 22:00 WIB (`Asia/Jakarta`)**.
   - Peristiwa yang **tidak mengalami perubahan material** tidak boleh diterbitkan ulang sebagai berita baru (*deterministic SHA-256 status fingerprinting*).

---

## Arsitektur Sistem Menyeluruh (End-to-End)

```mermaid
flowchart LR
    subgraph Sources["Sumber Primer & Riset Global (HTTPS Only)"]
        S1["Congress.gov API v3"]
        S2["Federal Register API v1"]
        S3["China Official / GDELT gov.cn"]
        S4["Indonesia Policy & World Bank v2"]
        S5["US 50 States / Open Library / Wikimedia"]
    end

    subgraph Backend["Backend Python (backend/) — FastAPI + PostgreSQL 16"]
        SCH["APScheduler\n06:00 / 14:00 / 22:00 WIB"]
        ADP["Modular Source Adapters\nSHA-256 + Status Classification"]
        SYN["AI Editorial Synthesizer\n(Untrusted-Data XML Fence)"]
        QA["Hard-Fail Editorial QA Gate\nAnti-Hallucination & Dedup Fingerprint"]
        DB[("PostgreSQL 16\n12 Normalized Tables\n(Alembic Migrations)")]
        API["FastAPI REST API\nBearer Auth + /healthz + /v1/*"]
    end

    subgraph Android["Front-End Android (app/) — Kotlin + Jetpack Compose"]
        VM["MeridianViewModel\n(MVVM + StateFlow)"]
        REPO["MeridianRepository\n(Offline-First Cache)"]
        ROOM[("Room SQLite v3\nBookmarks, Prefs, API Cache")]
        READ["Readability4J + Compose\nMarkdown Reader"]
        UI["Broadsheet UI\nBriefing · Explore · Library\n(Vico Charts · ID/EN · Light/Dark)"]
    end

    S1 & S2 & S3 & S4 --> ADP
    SCH --> ADP --> SYN --> QA --> DB --> API
    API -. "Target Fase 6\n(Live Edition Sync)" .-> REPO
    S5 --> REPO
    REPO <--> ROOM
    REPO --> VM --> UI
    READ --> UI
```

---

## Struktur Direktori Root Repository

```text
raily/
├── app/                              # Front-End Android (Kotlin + Jetpack Compose)
│   ├── build.gradle.kts              # Konfigurasi SDK, R8/ProGuard, KSP Room, dependencies
│   ├── proguard-rules.pro            # Aturan obfuscation/keep untuk release APK
│   ├── schemas/                      # Export schema Room Database (v3.json)
│   └── src/
│       ├── main/java/com/example/    # Seluruh kode sumber Android (data, domain, ui)
│       ├── main/res/                 # Font broadsheet, XML security config, tema, ikon
│       └── test/                     # 15 Unit & Robolectric tests
├── backend/                          # Back-End Editorial & API (Python FastAPI)
│   ├── app/                          # FastAPI app, ORM models, adapters, editorial QA, scheduler
│   ├── migrations/                   # Skrip migrasi Alembic (12 tabel PostgreSQL)
│   ├── tests/                        # 10 Pytest suite (QA gate, adapters, API, ORM)
│   ├── Dockerfile                    # Image produksi Python 3.12 non-root + healthcheck
│   ├── docker-compose.yml            # Orkestrasi Postgres 16 + FastAPI API + Scheduler
│   ├── requirements.txt              # Dependensi Python (termasuk tzdata untuk Windows)
│   ├── pyproject.toml                # Konfigurasi pytest & pyright
│   └── pyrightconfig.json            # Konfigurasi static type checking IDE
├── docs/                             # Folder dokumentasi proyek ini (Anda di sini)
├── gradle/                           # Gradle Wrapper + Version Catalog (libs.versions.toml)
├── .vscode/settings.json             # Pengaturan Python interpreter lokal untuk IDE
└── .gitignore                        # Mengecualikan .env, .venv, keystore, & file AI Studio
```

---

## Status Kematangan Proyek Saat Ini

| Komponen | Status Saat Ini | Catatan Verifikasi |
| :--- | :--- | :--- |
| **Android Front-End (UI Broadsheet + Navigasi 3 Tab + Demo Edition)** | **Terimplementasi & Terverifikasi** | `testDebugUnitTest assembleDebug` sukses; 15/15 unit & Robolectric test lulus; debug APK `22.08 MB`; 0 compiler warning. |
| **Android Hardening (Keamanan, Room v3, R8)** | **Terimplementasi & Terverifikasi** | HTTPS-only `network_security_config.xml`, `allowBackup=false`, Room `MIGRATION_2_3` + schema export, 2 MB cap di Readability4J, R8 aktif di release. |
| **Backend Scaffold (FastAPI + 12 Tabel + 5 Adapters + QA Gate + Scheduler)** | **Fondasi Selesai & Terverifikasi** | `pytest` 10/10 lulus; `alembic upgrade/downgrade --sql` lulus; `tzdata` & validasi URL/prompt-injection aktif. |
| **Live LLM Editorial Synthesis & Database Persistence Pipeline** | **Belum Selesai (Tugas Fase 4–5)** | Masih menggunakan `UnconfiguredLLMProvider` agar gagal secara transparan tanpa fabrikasi artikel. |
| **Integrasi Android ↔ Backend Live Editions (`/v1/editions/*`)** | **Belum Selesai (Tugas Fase 6)** | Android saat ini memakai `DemoEditionCatalog` (berlabel eksplisit `isDemonstration = true`) + live wire GDELT/World Bank/Open Library/Wikimedia. |
| **Status Kesiapan Produksi** | **BELUM SIAP PRODUKSI (`NO-GO`)** | Menunggu penyelesaian Fase 4–7 & QA perangkat fisik (lihat [04-tanggung-jawab-developer-berikutnya.md](./04-tanggung-jawab-developer-berikutnya.md)). |
