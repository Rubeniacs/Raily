# 05 — Laporan QA & Kesiapan Produksi (Fase 4 – Fase 10)

Dokumen ini merangkum hasil implementasi, pengujian otomatis, penilaian keamanan, performa, akurasi editorial, instruksi deployment, serta status kesiapan produksi akhir untuk **Raily** setelah menyelesaikan pengembangan **Fase 4 hingga Fase 10**.

---

## 1. Ringkasan Penyelesaian Fase 4 – Fase 10

| Fase | Lingkup Utama | Status Implementasi | Bukti Verifikasi |
| :--- | :--- | :--- | :--- |
| **Fase 4** | Persistensi DB (`sources` → `documents` → `events` → `editions` → `articles`), Pluggable LLM Synthesizer (`GeminiLLMProvider`, `OpenAICompatibleLLMProvider`, `DeterministicGroundedSynthesizer`), & Hard-Fail QA Gate Quarantine | **Selesai** | `test_full_persistence_dedup_quarantine_and_rest_api_endpoints` LULUS (`backend/tests/test_pipeline_and_api.py`). |
| **Fase 5** | Endpoint Produksi FastAPI (`/v1/editions/latest`, `/v1/editions/history`, `/v1/articles/{id}`, `/v1/explore/us-states/{code}`, `/v1/explore/institutions`, `/v1/admin/cycles/trigger`), Sliding-Window Rate Limiter (`HTTP 429`), & Seed 50 Negara Bagian AS (`0002_seed_50_us_states.py`) | **Selesai** | **12/12 Pytest LULUS** + `alembic upgrade head --sql` (`13 CREATE TABLE`, `50 INSERT INTO us_states`) & `downgrade` bersih. |
| **Fase 6** | Integrasi Android ↔ Backend (`RailyBackendClient.kt`, `BuildConfig.RAILY_BACKEND_BASE_URL`), Room v4 (`EditionHistoryEntity` + non-destructive `MIGRATION_3_4` + schema export `4.json`), & penghapusan sisa kode cuaca | **Selesai** | `parsesPersistedEditionFromRailyBackendClient` + `testDebugUnitTest assembleDebug` LULUS (**17/17 tests**, 0 warning). |
| **Fase 7** | Adapter Pilar **Personal** Open-Source (`TheConversationAdapter`, `WikimediaHistoryAdapter`, `OpenLibraryBooksAdapter`) + tampilan 100% berita open-source (tanpa media komersial & tanpa dummy fallback) | **Selesai** | Terdaftar di `/v1/sources/registry` (8 adapter) & `LiveEditorialFetcher.kt` Android. |
| **Fase 8** | CI/CD Full-Stack (`.github/workflows/ci-full.yml` + `.github/workflows/android-release.yml`), HTTPS Reverse Proxy (`backend/deploy/Caddyfile`), & script backup harian PostgreSQL (`backend/deploy/backup_postgres.sh`) | **Selesai** | Workflow GitHub Actions terpasang dengan pemeriksaan hygiene anti-secret & anti-`.aistudio/`. |
| **Fase 9–10** | QA Fungsional, Keamanan, Akurasi Editorial, & Penilaian Kesiapan Produksi | **Verifikasi Otomatis Selesai** *(Menunggu kredensial server & uji 2 HP fisik)* | Lihat Bagian 2–6 di bawah. |

---

## 2. Hasil Pengujian Otomatis

### A. Back-End (`backend/`)
- **`pytest -v`**: **12 / 12 PASSED** (`0 failures`, `0 errors`):
  - `test_full_persistence_dedup_quarantine_and_rest_api_endpoints`: Memverifikasi 3 siklus berturut-turut (`06:00`, `14:00`, `22:00 WIB`), penekanan 2 duplikat peristiwa tak berubah, karantina artikel hasil halusinasi LLM agar **tidak pernah** muncul di `/v1/editions/latest` maupun `/v1/articles/{id}`, dan keutuhan arsip `/v1/editions/history`.
  - `test_rate_limiter_enforces_429_when_exceeded`: Memverifikasi proteksi rate limit mengembalikan `HTTP 429`.
  - `test_fastapi_endpoints_and_bearer_auth`: Memverifikasi `/healthz` WIB (`+07:00`), Bearer auth `401`/`200`, 8 sumber adapter, dan 50 negara bagian AS.
  - `test_editorial_qa_gate_accepts_grounded_article_and_rejects_violations`, `test_prompt_injection_fence_escapes_closing_tags`, `test_sqlalchemy_models_match_all_12_migration_tables`, serta seluruh test adapter.
- **Migrasi Alembic (`0001_initial_schema` → `0002_seed_50_us_states`)**:
  - `alembic upgrade head --sql`: menghasilkan 13 `CREATE TABLE` (`alembic_version` + 12 tabel Raily) dan 50 `INSERT INTO us_states`.
  - `alembic downgrade 0002_seed_50_us_states:base --sql`: menghasilkan 12 `DROP TABLE` secara bersih.

### B. Front-End Android (`app/`)
- **`testDebugUnitTest assembleDebug`**: **17 / 17 PASSED** (`0 failures`, `0 errors`, `0 compiler warnings`):
  - Mencakup parser `RailyBackendClient` (`PERSISTED_EDITION` + `LegislativeTracker`), `LiveEditorialFetcher` (GDELT DOC 2.0, Global Voices CC-BY, The Conversation CC-BY-ND, Wikimedia CC-BY-SA, Congress.gov RSS), `ArticleReaderExtractor` (Readability4J + cache round-trip), `AlertEngine`, katalog, dan Robolectric test.
- **Database Schema Room v4**: `MIGRATION_2_3` + `MIGRATION_3_4` terpasang non-destruktif; schema JSON terekspor otomatis di `app/schemas/com.example.data.local.MeridianDatabase/`.

---

## 3. Penilaian Keamanan (*Security Assessment*)

| Kontrol Keamanan | Status | Implementasi |
| :--- | :--- | :--- |
| **Nol Kredensial Rahasia di APK** | **Lulus** | `LLM_API_KEY`, `CONGRESS_GOV_API_KEY`, & `DATABASE_URL` hanya ada di `backend/.env`. Default `RAILY_BACKEND_BASE_URL` & `RAILY_BACKEND_TOKEN` kosong di APK. |
| **HTTPS-Only Transport** | **Lulus** | `network_security_config.xml` (`cleartextTrafficPermitted="false"`), `AndroidManifest.xml` (`usesCleartextTraffic="false"`, `allowBackup="false"`), `ArticleReaderExtractor`, `LiveEditorialFetcher`, `RailyBackendClient`, & `SourceAdapter` semuanya menolak `http://`. |
| **Timing-Safe Auth & Rate Limit** | **Lulus** | `secrets.compare_digest` pada Bearer auth + `SlidingWindowRateLimiter` (`HTTP 429`) di seluruh endpoint `/v1/*`. |
| **Anti Prompt-Injection & Anti-OOM** | **Lulus** | XML fence `<UNTRUSTED_SOURCE_DOCUMENT>` dengan escaping tag penutup di `synthesizer.py`; batas payload `2 MB` di Android & Backend. |
| **Container & CI Hygiene** | **Lulus** | Dockerfile non-root (`USER raily`) + `HEALTHCHECK`; CI otomatis menolak `.aistudio/`, `.env`, `.venv`, dan `*.keystore`. |

---

## 4. Penilaian Akurasi Editorial (*Editorial Accuracy Assessment*)

- **Pemisahan Epistemik**: Setiap artikel wajib membawa `evidences` terklasifikasi (`VERIFIED_FACT`, `OFFICIAL_STATEMENT`, `STATISTICAL_DATA`, `ACADEMIC_FINDING`, `INTERPRETATION`, `DISPUTED`). Artikel yang hanya berisi opini/interpretasi ditolak oleh `run_editorial_qa_gate()`.
- **Integritas Status Legislatif Kongres AS**: `claims_enacted_law == True` saat `verified_enacted_law == False` memicu karantina keras (`QUARANTINED`).
- **Wajib "Baca Versi Lain"**: Artikel tanpa tautan HTTPS nyata, berdomain palsu (`example.com`/`example.org`), atau tanpa catatan perspektif Bahasa Indonesia dikarantina.
- **Anti-Duplikasi Siklus 8 Jam**: Fingerprint SHA-256 `(pillar, institution, status, doc_hashes)` mencegah cerita tak berubah terbit ulang sebagai berita baru.

---

## 5. Instruksi Deployment Produksi & Migrasi Database

### A. Menjalankan Stack Backend Produksi (Docker + Caddy HTTPS)
1. Di server Linux produksi (Ubuntu/Debian dengan Docker & Docker Compose v2):
   ```bash
   git clone https://github.com/Rubeniacs/Raily.git /opt/raily
   cd /opt/raily/backend
   cp .env.example .env
   ```
2. Isi variabel wajib di `backend/.env`:
   - `POSTGRES_PASSWORD` (kata sandi kuat)
   - `DATABASE_URL=postgresql+asyncpg://raily:<POSTGRES_PASSWORD>@postgres:5432/raily`
   - `RAILY_API_TOKEN` (token acak 32+ karakter)
   - `CONGRESS_GOV_API_KEY` (opsional; tanpa kunci tetap menggunakan umpan RSS resmi Congress.gov)
   - `LLM_PROVIDER=gemini` (atau `openai`), `LLM_MODEL=gemini-2.5-pro`, `LLM_API_KEY=<KUNCI_ANDA>`
3. Jalankan stack (Alembic otomatis menjalankan `0001_initial_schema` & `0002_seed_50_us_states`):
   ```bash
   docker compose up --build -d
   curl -fsS http://127.0.0.1:8000/healthz
   ```
4. Pasang Caddy reverse proxy memakai `backend/deploy/Caddyfile` untuk TLS otomatis HTTPS, dan jadwalkan backup harian via cron menggunakan `backend/deploy/backup_postgres.sh`.

### B. Membangun APK Android Terhubung ke Server Produksi
```bash
./gradlew assembleRelease \
  -PRAILY_BACKEND_BASE_URL="https://api.raily.yourdomain.com" \
  -PRAILY_BACKEND_TOKEN="<RAILY_API_TOKEN>"
```
*(Tanpa parameter tersebut, APK tetap berjalan penuh secara mandiri menggunakan 100% sumber open-source langsung!)*

---

## 6. Penilaian Akhir Kesiapan Produksi (*Honest Production-Readiness Verdict*)

- **Kesiapan Kode & Arsitektur (Fase 1–8)**: **SIAP DEPLOY STAGING / PRODUCTION-CANDIDATE** — seluruh kode backend, persistensi database 12 tabel, seed 50 negara bagian AS, QA Gate karantina, endpoint REST API, rate limiter, integrasi Android Room v4, UI broadsheet non-card, dan CI/CD GitHub Actions telah terimplementasi dan lulus **100% pengujian otomatis (29/29 total tests: 12 Backend + 17 Android)**.
- **Syarat Final Sebelum Rilis Publik Luas (*Manual Ops Sign-Off*)**:
  1. Memasang kredensial nyata (`LLM_API_KEY`, `POSTGRES_PASSWORD`, `RAILY_API_TOKEN`) pada host server HTTPS produksi dan mengonfirmasi 3 siklus `06:00 / 14:00 / 22:00 WIB` berturut-turut dengan audit editorial manusia.
  2. Menjalankan uji performa & UX manual pada 2 perangkat Android fisik (RAM 4 GB low-end & mid-range) serta penandatanganan *release keystore* sebelum unggah ke Google Play.
