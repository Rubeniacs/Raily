# 04 — Tanggung Jawab Developer Berikutnya (Handover, Roadmap & Standar Produksi)

Dokumen ini adalah panduan operasional resmi bagi tim atau developer berikutnya yang melanjutkan pengembangan **Raily** dari status saat ini (*Phase 3 Foundation Verified / NO-GO for Production*) menuju rilis produksi penuh.

---

## 1. Status Jujur Saat Handover (Baseline)

Sebelum menulis kode baru, pahami kondisi riil repository hari ini:
- **Sudah selesai & teruji**:
  - Desain *broadsheet* koran di Android (3 destinasi: `Briefing`, `Explore`, `Library`), switcher `ID | EN`, mode siang/malam, filter `Harian | Bulanan`, Vico Charts, Readability4J + Compose Markdown Reader, Room DB v3 + `MIGRATION_2_3`, hardening keamanan APK, dan **15/15 Android unit/Robolectric tests lulus**.
  - Fondasi backend FastAPI + PostgreSQL 16 (12 tabel Alembic + 12 ORM model SQLAlchemy sinkron), 5 Source Adapters + *Geographic Diversity Engine* 50 negara bagian AS, *Hard-Fail Editorial QA Gate*, *Prompt-Injection Fence*, APScheduler 8 jam WIB, dan **10/10 Pytest lulus**.
- **Belum selesai (Alasan utama status masih `NO-GO FOR PRODUCTION`)**:
  - Pipeline sintesis LLM live (`LLMProvider` konkrit) belum tersambung ke database PostgreSQL.
  - Endpoint live edition (`GET /v1/editions/latest`, `GET /v1/editions/history`, `GET /v1/articles/{id}`) belum dibangun.
  - Aplikasi Android masih menampilkan `DemoEditionCatalog` (berlabel eksplisit `isDemonstration = true`) untuk artikel editorial panjangnya, belum melakukan sinkronisasi edisi dari FastAPI.
  - Belum ada pengujian performa dan UX pada perangkat Android fisik (*low-end* & *mid-range*).

---

## 2. Pembagian Tanggung Jawab (*Responsibilities*) per Peran

### A. Backend Engineer (Prioritas Utama — Fase 4 & 5)
1. **Menyambungkan Pipeline Ingest → Database PostgreSQL**:
   - Ubah `backend/app/scheduler.py` agar setiap dokumen hasil `adapter.fetch_recent()` disimpan secara idempoten ke tabel `sources`, `institutions`, dan `documents` (upsert berdasarkan `url` dan `content_hash_sha256`, naikkan `revision_number` jika hash berubah).
   - Catat perubahan status peristiwa di tabel `events` dengan `compute_event_fingerprint()`; pastikan peristiwa tanpa perubahan material **tidak** membuat artikel duplikat dan menaikkan `editions.unchanged_suppressed_count`.
   - Isi tabel referensi `us_states` (50 baris) melalui *seed migration* Alembic dan catat setiap liputan negara bagian ke `state_coverage`.
2. **Menyelesaikan Endpoint Produksi FastAPI (`backend/app/main.py` & `app/routers/`)**:
   - `GET /v1/editions/latest` — Mengembalikan edisi terbaru yang **lolos QA Gate (`qa_status = 'PUBLISHED'`)** lengkap dengan artikel `GENERAL` & `PERSONAL`, `evidences`, `citations`, `legislative_records`, dan `executive_actions`.
   - `GET /v1/editions/history?limit=20&offset=0` — Arsip edisi 8 jam secara kronologis (tanpa menimpa riwayat lama).
   - `GET /v1/articles/{article_id}` — Detail artikel lengkap beserta jejak provenance.
   - `GET /v1/explore/institutions` & `GET /v1/explore/states/{code}` — Mendukung tab `Explore` berbasis data riil.
3. **Menambahkan Rate Limiting, Logging Terstruktur, & Observability**:
   - Tambahkan rate limiter (mis. `slowapi` atau reverse-proxy limit) pada endpoint publik `/v1/*`.
   - Tambahkan *structured JSON logging* dan *dead-letter/alerting* ketika adapter gagal berturut-turut pada 2 siklus 8 jam.
4. **Memperluas Cakupan Source Adapters**:
   - Kongres AS: Tambahkan endpoint committee hearings, roll-call votes, dan publikasi CBO/GAO di `congress.py`.
   - Gedung Putih & Regulasi: Tambahkan dukungan Regulations.gov & putusan pengadilan federal yang menunda kebijakan eksekutif.
   - Tiongkok & PKT: Tambahkan dukungan dokumen asli berbahasa Mandarin (People's Daily, Qiushi, Xinhua, NDRC, PBOC, NBS) beserta perbandingan analisis independen.
   - Indonesia: Integrasikan sumber resmi primer (BPS Web API, siaran pers Bank Indonesia, Kemenkeu APBN KiTa, dokumen DPR RI).
   - Pilar **Personal**: Tambahkan adapter penemuan buku (penerbit akademik, ulasan serius), dataset jurnalisme data (Our World in Data, OECD, IMF), dan esai sejarah/ekonomi politik/analisis kultural (dengan daftar riwayat agar topik yang sama tidak diulang terus).

### B. AI & Editorial Systems Engineer (Fase 4 — Inti Produk)
1. **Mengimplementasikan `LLMProvider` Nyata (`backend/app/editorial/synthesizer.py`)**:
   - Implementasikan provider konkrit (mis. `GeminiLLMProvider` / `AnthropicLLMProvider` / `OpenAILLMProvider`) berbasis `settings.llm_provider`, `settings.llm_model`, dan `settings.llm_api_key` dengan *Structured JSON Output*.
   - **WAJIB** menggunakan `build_prompt_injection_safe_context()` untuk seluruh teks eksternal — jangan pernah menginterpolasi konten HTML/artikel web mentah langsung ke system prompt.
2. **Menjaga Kualitas Bahasa Indonesia & Disiplin Epistemik**:
   - Output artikel wajib berbahasa Indonesia natural (bukan terjemahan kaku kata-per-kata), tetap mempertahankan nama institusi resmi internasional (`Congressional Budget Office`, `Federal Register`, `Politburo Standing Committee`, `NDRC`, `Federal Reserve`), dan menjelaskan istilah teknis dalam Bahasa Indonesia.
   - Panjang artikel harus adaptif sesuai bobot peristiwa (update rutin ringkas, perkembangan institusional besar mendalam).
   - Setiap klaim utama harus tertaut ke `EvidenceClaim` dengan `epistemic_class` yang tepat dan menyertakan minimal 2 tautan **"Baca versi lain"** yang benar-benar diverifikasi (lakukan HTTP `HEAD`/`GET` check sebelum menyimpan URL agar tidak ada link rusak/halusinasi).
3. **Menjaga Hard-Fail QA Gate (`qa_gate.py`)**:
   - Jangan pernah melemahkan atau menonaktifkan `run_editorial_qa_gate()`.
   - Artikel yang gagal QA Gate harus disimpan dengan `qa_status = 'QUARANTINED'` beserta daftar `reasons` untuk diaudit, **tidak boleh** muncul di `/v1/editions/latest`.
   - Tambahkan pengecekan lanjutan: verifikasi angka statistik di teks artikel cocok dengan dokumen sumber, dan deteksi kemiripan semantik agar edisi Personal tidak mengulang topik intelektual yang baru saja dibahas.

### C. Android Engineer (Fase 6 & Pembersihan Technical Debt)
1. **Menyambungkan Aplikasi ke Backend FastAPI (`MeridianRepository.kt` & `RailyBackendClient.kt`)**:
   - Tambahkan konfigurasi `RAILY_BACKEND_BASE_URL` (via `BuildConfig` dari `.env` lokal / flavor staging & prod) dan header `Authorization: Bearer ...` (token sesi/klien yang aman, **bukan** API key LLM/Congress).
   - Implementasikan sinkronisasi `GET /v1/editions/latest` dan `GET /v1/editions/history` dengan strategi **offline-first**: simpan respons edisi ke Room DB (tambahkan entitas/tabel baru + **migrasi eksplisit `MIGRATION_3_4`** dan export `4.json` — **DILARANG** memakai `fallbackToDestructiveMigration()`).
   - Pertahankan badge penanda eksplisit jika aplikasi sedang jatuh ke mode fallback/demonstrasi saat backend belum dikonfigurasi.
2. **Pembersihan Technical Debt Front-End yang Teridentifikasi**:
   - **Hapus sisa kode mati cuaca (*dead code*)**: Hapus `fetchOpenMeteoWeatherJson()`, `parseOpenMeteoWeather()`, `wmoWeatherLabel()`, serta blok `FeedSourceId.OPEN_METEO_WEATHER` di `OpenSourceApiClient.kt`, `OpenSourceModels.kt`, dan `MeridianRepository.kt` agar tidak lagi memanggil API Open-Meteo di background.
   - **Bersihkan katalog & layar legacy**: Setelah `ExploreScreen` dan `LibraryScreen` tersambung penuh ke backend, audit dan rapikan file legacy di `ui/general/` (`GeneralScreen.kt`, `GeneralSheets.kt`) dan `ui/personal/` (`PersonalScreen.kt`, `PersonalSheets.kt`) yang sudah digantikan oleh `ui/editorial/`.
   - **Rapikan `gradle/libs.versions.toml`**: Hapus entri versi tidak terpakai (Firebase, CameraX, Play Services Location, Retrofit, Moshi) agar katalog dependensi tetap higienis.
   - **Refactor Namespace (Opsional, hati-hati)**: Pertimbangkan menyelaraskan namespace kode `com.example` menjadi `com.raily.editorial` pada commit khusus terpisah beserta pembaruan schema Room.
3. **Dukungan Media & Video Institusional (Bagian 27–28 Master Prompt)**:
   - Pastikan pemutaran/tautan video (sidang Kongres, taklimat bank sentral, kuliah akademik) menghormati hak cipta: hanya embed jika penyedia mengizinkan; jika tidak, tampilkan tautan langsung + penjelasan orisinal Bahasa Indonesia + transkrip bila tersedia.
   - Semua gambar editorial wajib memiliki atribusi sumber dan tidak memakai foto stok dekoratif yang tidak relevan.

### D. DevOps, Security & QA Engineer (Fase 7–10)
1. **Infrastruktur & Deployment Backend**:
   - Deploy `backend/` di lingkungan produksi HTTPS (TLS 1.2+/1.3 wajib, misalnya reverse proxy Caddy/Nginx atau managed platform dengan PostgreSQL 16 terkelola).
   - Aktifkan backup otomatis PostgreSQL harian + uji *restore* database secara berkala.
   - Siapkan pipeline CI (GitHub Actions) yang otomatis menjalankan:
     - Backend: `pytest -v`, `alembic upgrade head --sql`, dan static type check (`pyright` / `ruff`).
     - Android: `testDebugUnitTest`, `assembleDebug`, dan pemeriksaan lint/manifest security.
2. **Keamanan & Secret Management**:
   - Pastikan `.env`, `backend/.env`, `debug.keystore`, dan kunci rilis (`*.jks` / `*.keystore`) **tidak pernah** masuk Git.
   - Rotasi `RAILY_API_TOKEN` dan ganti mekanisme autentikasi statis ke token berjangka/JWT jika aplikasi dibuka untuk lebih dari satu pengguna.
   - Aktifkan *certificate pinning* opsional di `network_security_config.xml` untuk domain produksi Raily bila diperlukan.
3. **QA Perangkat Fisik & Audit Editorial (Syarat `GO FOR PRODUCTION`)**:
   - Uji di minimal 2 perangkat Android fisik (RAM 4 GB low-end & mid-range): waktu cold start (`< 2 detik`), kelancaran scroll `BriefingScreen`, rendering grafik Vico, ekstraksi Readability4J, mode offline/airplane mode, dan konsumsi memori.
   - Lakukan audit editorial manusia pada minimal **3 siklus edisi berturut-turut (`06:00`, `14:00`, `22:00 WIB`)** untuk memastikan 0 halusinasi URL, 0 kesalahan status RUU, 0 duplikasi peristiwa tak berubah, dan bahasa Indonesia yang berkualitas tinggi.

---

## 3. Roadmap Bertahap Menuju Produksi (Fase 4 – Fase 10)

| Fase | Target Utama | Kriteria Selesai (*Definition of Done*) |
| :--- | :--- | :--- |
| **Fase 4** | Live Ingest Persistence & LLM Editorial Synthesizer | `scheduler.py` menyimpan dokumen ke Postgres, menjalankan `LLMProvider` nyata dengan XML fence + verifikasi URL, dan meloloskan/mengkarantina artikel lewat `qa_gate.py`. |
| **Fase 5** | Production API Endpoints & 50-State Diversity Seed | `/v1/editions/latest`, `/v1/editions/history`, `/v1/articles/{id}`, dan `/v1/explore/*` berjalan dengan integration test Postgres nyata + rate limiting. |
| **Fase 6** | Android ↔ Backend Integration & Room `MIGRATION_3_4` | Android mengambil edisi live dari FastAPI, cache penuh di Room secara offline-first, dead code Open-Meteo dihapus, dan label demonstrasi hanya muncul di mode fallback. |
| **Fase 7** | Personal Pillars (Buku, Grafik Dataset Publik, Analisis Kultural) & Video | Adapter Personal mengisi rubrik buku, grafik dataset terverifikasi (OWID/WB/IMF), dan video terkurasi tanpa pengulangan topik. |
| **Fase 8** | CI/CD, Production Hosting HTTPS, & Monitoring | GitHub Actions hijau untuk Android & Backend; stack produksi HTTPS aktif dengan backup Postgres dan log/alerting scheduler 8 jam. |
| **Fase 9–10** | Device Performance QA, Editorial Accuracy Audit, & Release Sign-off | 3 siklus edisi WIB teraudit 100% akurat; uji perangkat fisik lulus; Release AAB ditandatangani; verdict QA berubah dari `NO-GO` menjadi `GO`. |

---

## 4. Aturan Emas yang TIDAK BOLEH Dilanggar Developer Berikutnya

1. **Jangan Pernah Mengarang Fakta, Angka, atau URL**: Jika sumber API gagal atau `API_KEY` kosong, sistem harus gagal secara transparan atau menampilkan status kosong — **jangan pernah** mengisi data fiktif atau membuat grafik dari angka rekaan.
2. **Jangan Pernah Menghapus Riwayat Edisi**: Setiap edisi 8 jam adalah catatan sejarah permanen. Jangan menimpa baris tabel `editions` atau `articles` lama saat siklus baru berjalan.
3. **Jangan Pernah Mematikan `MIGRATION_X_Y` Room**: Setiap perubahan skema database Android wajib menambahkan `Migration` eksplisit dan mengekspor file JSON schema ke `app/schemas/`.
4. **Jangan Pernah Menaruh Rahasia di Android**: `CONGRESS_GOV_API_KEY`, `LLM_API_KEY`, dan kredensial DB hanya boleh ada di `backend/.env` / secret manager server.
5. **Jangan Pernah Commit File AI Studio atau Secret**: Pastikan `.aistudio/`, `public/assets/aistudio/`, `metadata.json`, `.env`, `backend/.env`, `backend/.venv/`, dan `*.keystore` selalu tetap ter-ignore di `.gitignore`.
6. **Pertahankan Identitas Produk**: Tetap **tanpa infinite scroll**, **tanpa fitur sosial**, **tanpa widget cuaca**, **tanpa tugas kuliah di Personal**, dan **tanpa filter kuartalan**.

---

## 5. Checklist Verifikasi Wajib Sebelum Pull Request / Release

Sebelum menggabungkan PR ke branch `main`, setiap developer wajib menjalankan dan memastikan seluruh cek berikut **HIJAU**:

- [ ] **Backend Tests**: `cd backend && .\.venv\Scripts\python.exe -m pytest -v` → 100% lulus.
- [ ] **Backend Migrations**: `alembic upgrade head --sql` & `alembic downgrade` → tidak ada error `KeyError`/sintaks, dan semua tabel ORM di `app/models.py` sinkron 1:1 dengan skrip migrasi.
- [ ] **Android Unit Tests & Build**: `testDebugUnitTest assembleDebug` → 100% lulus dengan 0 compiler warning.
- [ ] **Security Check**: `git diff` dan `git status` bersih dari API key, `.env`, `.venv`, keystore, dan artefak AI Studio.
- [ ] **Editorial Integrity Check**: Tidak ada placeholder developer (`lorem ipsum`, `example.com`, `pending integration`), semua artikel memiliki bukti epistemik dan bagian **"Baca versi lain"**.
