# 02 — Dokumentasi Detail Back-End (Python FastAPI · PostgreSQL 16 · Editorial Pipeline)

Dokumen ini menjelaskan arsitektur, skema basis data, seluruh modul kode di direktori `backend/`, mekanisme adaptasi sumber primer, gerbang kualitas editorial (*Hard-Fail QA Gate*), penjadwalan 8 jam WIB, keamanan, serta panduan eksekusi lokal dan Docker.

---

## 1. Peran & Tanggung Jawab Back-End

Back-end Raily bukan sekadar proxy RSS atau API CRUD biasa. Back-end bertugas sebagai **ruang redaksi otomatis** yang:
1. Mengumpulkan dokumen primer dari lembaga pemerintahan, parlemen, bank sentral, badan statistik, dan publikasi resmi internasional setiap **8 jam (`06:00`, `14:00`, `22:00 WIB`)**.
2. Menyimpan seluruh **jejak asal-usul sumber (*provenance*)** termasuk hash SHA-256 isi dokumen, tanggal publikasi asli vs tanggal pengambilan, dan kategori sumber.
3. Mendeteksi apakah sebuah peristiwa benar-benar mengalami **perubahan material** agar cerita yang tidak berubah tidak diterbitkan ulang.
4. Membungkus konten eksternal ke dalam pagar anti-*prompt-injection* sebelum disintesis oleh LLM ke dalam Bahasa Indonesia yang natural.
5. Menjalankan **Hard-Fail Editorial QA Gate** sebelum artikel boleh terbit ke aplikasi Android.
6. Menjaga seluruh kredensial rahasia (`CONGRESS_GOV_API_KEY`, `LLM_API_KEY`, `DATABASE_URL`) tetap di server — **tidak pernah** dikirim ke APK Android.

---

## 2. Peta Lengkap Struktur File Back-End (`backend/`)

```text
backend/
├── app/
│   ├── __init__.py
│   ├── config.py                    # Konfigurasi Pydantic Settings (.env) & parser siklus WIB
│   ├── database.py                  # Async SQLAlchemy engine (asyncpg) & AsyncSessionLocal
│   ├── models.py                    # 12 ORM model SQLAlchemy 2.0 (sinkron 1:1 dgn Alembic)
│   ├── schemas.py                   # Pydantic DTO (NormalizedDocument, DraftArticle, QAResult)
│   ├── main.py                      # Aplikasi FastAPI, Bearer Auth, endpoint /healthz & /v1/*
│   ├── scheduler.py                 # APScheduler AsyncIO (06:00, 14:00, 22:00 Asia/Jakarta)
│   ├── adapters/
│   │   ├── base.py                  # Kelas abstrak SourceAdapter (HTTPS-only, 2 MB cap, SHA-256)
│   │   ├── congress.py              # Adapter Congress.gov API v3 + klasifikasi enacted law
│   │   ├── federal_register.py      # Adapter Federal Register API v1 (EO, Proposed, Final Rule)
│   │   ├── us_states.py             # Peta 50 negara bagian AS (4 wilayah Sensus) + skor diversitas
│   │   ├── china_official.py        # Adapter publikasi resmi Tiongkok/PKT + pemisahan organ
│   │   └── indonesia_worldbank.py   # Adapter Indonesia Policy Wire + World Bank Open Data v2
│   └── editorial/
│       ├── qa_gate.py               # Hard-Fail QA Gate + SHA-256 material change fingerprinting
│       └── synthesizer.py           # Abstraksi LLMProvider + pagar anti prompt-injection
├── migrations/
│   ├── env.py                       # Runner migrasi async Alembic (ConfigParser % escaping)
│   └── versions/
│       └── 0001_initial_schema.py   # Migrasi awal 12 tabel PostgreSQL (+ downgrade bersih)
├── tests/
│   └── test_qa_and_adapters.py      # 10 pengujian Pytest (unit, ORM, API, security, auth)
├── alembic.ini                      # Konfigurasi Alembic & logging (qualname lengkap)
├── Dockerfile                       # Container produksi Python 3.12-slim non-root + HEALTHCHECK
├── docker-compose.yml               # Stack 3 layanan: postgres, api, scheduler
├── requirements.txt                 # Daftar paket Python + tzdata>=2024.2 (kompatibel Windows)
├── pyproject.toml                   # Konfigurasi pytest (pythonpath) & pyright
├── pyrightconfig.json               # Konfigurasi type checker IDE (.venv + extraPaths)
├── .env.example                     # Template environment variable (aman di-commit)
└── README.md                        # Quickstart singkat
```

---

## 3. Skema Basis Data PostgreSQL 16 (12 Tabel Provenance & Editorial)

Didefinisikan secara sinkron di `backend/app/models.py` (SQLAlchemy 2.0 `Mapped`) dan `backend/migrations/versions/0001_initial_schema.py` (Alembic):

```mermaid
erDiagram
    sources ||--o{ documents : "publishes"
    institutions ||--o{ institutions : "parent_of"
    editions ||--o{ articles : "contains"
    events ||--o{ articles : "tracks_evolution"
    us_states ||--o{ articles : "tagged_state"
    articles ||--o{ legislative_records : "has_bill_status"
    articles ||--o{ executive_actions : "has_exec_action"
    articles ||--o{ evidences : "supported_by"
    documents ||--o{ evidences : "grounds"
    articles ||--o{ citations : "baca_versi_lain"
    us_states ||--o{ state_coverage : "tracks_diversity"
    editions ||--o{ state_coverage : "in_edition"
    articles ||--o{ state_coverage : "covered_by"
```

| # | Nama Tabel | Fungsi Utama |
| :-: | :--- | :--- |
| 1 | `sources` | Registri sumber resmi/independen (kategori, kode negara, base URL, catatan reliabilitas). |
| 2 | `institutions` | Hirarki institusi resmi (`parent_id` rekursif) agar organ seperti *CCP Politburo* vs *State Council* atau *House Ways & Means* vs *Congress* tidak tertukar. |
| 3 | `documents` | Dokumen primer yang diunduh, lengkap dengan URL unik, `published_at`, `retrieved_at`, `content_hash_sha256` (indexed), dan `revision_number`. |
| 4 | `events` | Pelacak riwayat peristiwa lintas edisi dengan `status_fingerprint` untuk menekan duplikasi cerita yang tidak berubah. |
| 5 | `us_states` | Referensi 50 negara bagian AS beserta 4 wilayah Sensus (`NORTHEAST`, `MIDWEST`, `SOUTH`, `WEST`). |
| 6 | `editions` | Arsip edisi permanen (tanggal, siklus `06:00`/`14:00`/`22:00 WIB`, orientasi ID/EN, estimasi menit baca, jumlah peristiwa tak berubah yang disupresi). Tidak pernah menimpa edisi lama. |
| 7 | `articles` | Artikel orisinal bilingual (headline, subheadline, body Markdown ID/EN, *what to watch next*, `environment`, `cadence`, `qa_status`, `is_demonstration`, `us_state_code`). |
| 8 | `legislative_records` | Pelacakan status RUU Kongres AS (`bill_number`, `congress_session`, `chamber`, `committee`, `stage`, boolean `is_enacted_law`, ringkasan skor CBO). |
| 9 | `executive_actions` | Tindakan eksekutif Gedung Putih & agen federal (`action_type`, `agency`, `legal_authority`, nomor Federal Register, `implementation_status`, `court_challenge_status`). |
| 10 | `evidences` | Daftar bukti terstruktur per artikel dengan label `epistemic_class` (`VERIFIED_FACT`, `OFFICIAL_STATEMENT`, `STATISTICAL_DATA`, `ACADEMIC_FINDING`, `INTERPRETATION`, `DISPUTED`) tertaut ke `documents.id`. |
| 11 | `citations` | Tautan wajib **"Baca versi lain / Telusuri sumber asli"** beserta penjelasan perspektif masing-masing sumber dalam Bahasa Indonesia & Inggris. |
| 12 | `state_coverage` | Log historis cakupan negara bagian AS untuk memberi makan *Geographic Diversity Engine*. |

---

## 4. Penjelasan Detail Modul Inti Back-End

### A. Modular Source Adapters (`app/adapters/`)
Semua adapter mewarisi `SourceAdapter` (`base.py`) yang menegakkan:
- **HTTPS-Only**: Menolak URL `http://` dengan `ValueError`.
- **2 MB Response Safety Cap**: Mencegah konsumsi memori berlebih dari respons remote rusak.
- **SHA-256 Document Hashing (`sha256_text`)** & **ISO Datetime Safe Parser (`parse_iso_datetime`)**.

Daftar 5 adapter aktif + engine diversitas:
1. **`CongressGovAdapter` (`congress.py`)**:
   - Memanggil `https://api.congress.gov/v3/bill` jika `CONGRESS_GOV_API_KEY` diisi (jika kosong, mengembalikan `[]` secara transparan tanpa mengarang data).
   - Menentukan `is_enacted_law` secara ketat hanya jika aksi terbaru memuat penanda hukum resmi (`became public law`, `signed by president`, `public law no.`).
   - Membentuk URL resmi Congress.gov akurat menggunakan pemetaan slug (`HR` → `house-bill`, `S` → `senate-bill`, `HRES` → `house-resolution`, dst.) dan angka ordinal (`119th`, `121st`, `122nd`, `123rd`).
2. **`FederalRegisterAdapter` (`federal_register.py`)**:
   - Memanggil `https://www.federalregister.gov/api/v1/documents.json` (**tanpa API key**).
   - Membedakan status regulasi secara tegas: `EXECUTIVE_ORDER_OR_DIRECTIVE`, `PROPOSED_RULE_NOT_FINAL`, `FINAL_RULE`, dan `AGENCY_NOTICE`.
3. **`us_states.py` (Geographic Diversity Mechanism)**:
   - Memuat seluruh **50 negara bagian AS** di 4 wilayah Sensus.
   - Fungsi `rank_state_candidates_for_diversity()` menghitung skor komposit:
     - `60%` signifikansi publik (*public significance*) — **menolak keras** cerita sepele di bawah ambang `min_significance = 0.55`.
     - `25%` bonus keterwakilan negara bagian yang jarang diliput (`1 / (1 + recent_state_count)`).
     - `15%` bonus keterwakilan wilayah Sensus (`1 / (1 + 0.5 * recent_region_count)`).
4. **`ChinaOfficialAdapter` (`china_official.py`)**:
   - Mengambil publikasi domain resmi (`gov.cn`, `xinhuanet.com`, `news.cn`) via GDELT DOC 2.0.
   - Membedakan secara eksplisit antara **CCP Politburo Standing Committee**, **CCP Politburo**, **CCP Central Committee**, **NDRC**, **PBOC**, **NPC**, **State Council of the PRC**, **Ministry of Finance**, dan **NBS**.
   - Secara default selalu menandai `epistemic_default = EpistemicClass.OFFICIAL_STATEMENT` agar klaim resmi pemerintah/partai tidak dianggap fakta independen.
5. **`IndonesiaOfficialAdapter` & `WorldBankMacroAdapter` (`indonesia_worldbank.py`)**:
   - Memantau berita kebijakan Bahasa Indonesia (APBN, Bank Indonesia, DPR, Kemenkeu, BPS, inflasi) serta seri indikator resmi World Bank Open Data v2 (`FP.CPI.TOTL.ZG`, `NY.GDP.MKTP.KD.ZG`, `FI.RES.TOTL.CD`).

### B. Editorial Intelligence & Hard-Fail QA Gate (`app/editorial/`)
- **`qa_gate.py`**:
  - `compute_event_fingerprint()` & `should_republish_event()`: Membuat hash deterministik dari `(pillar, institution, institutional_status, sorted doc_hashes)`. Jika identik dengan edisi sebelumnya, peristiwa disupresi.
  - `run_editorial_qa_gate(article: DraftArticle) -> QAResult`: Artikel **dikarantina (gagal terbit)** jika melanggar salah satu aturan berikut:
    1. Judul terlalu pendek (`< 15` karakter) atau isi terlalu dangkal (`< 120` karakter).
    2. Mengandung teks placeholder developer (`pending integration`, `template ready`, `lorem ipsum`, `example.com`, `placeholder`).
    3. Tidak memiliki bukti terstruktur, atau seluruh bukti hanya berupa `INTERPRETATION` tanpa dasar fakta/data/dokumen resmi/akademik.
    4. **Pelanggaran status legislatif**: `claims_enacted_law == True` sementara data primer menunjukkan `verified_enacted_law == False`.
    5. Tidak memiliki tautan **"Baca versi lain"**, ada URL non-HTTPS, memakai domain palsu (`example.com` / `example.org`), atau penjelasan perspektif Bahasa Indonesia `< 10` karakter.
- **`synthesizer.py`**:
  - Abstraksi `LLMProvider` agar penyedia LLM (Gemini / Anthropic / OpenAI) terpisah dari logika editorial.
  - `build_prompt_injection_safe_context()`: Membungkus setiap dokumen web eksternal ke dalam tag `<UNTRUSTED_SOURCE_DOCUMENT ...>` dan men-escape kemunculan `</UNTRUSTED_SOURCE_DOCUMENT>` serta tanda kutip agar teks dari halaman web tidak dapat menyuntikkan instruksi baru ke LLM.
  - `UnconfiguredLLMProvider`: Mengembalikan `RuntimeError` secara eksplisit saat `LLM_API_KEY` belum dipasang (menolak mengarang artikel).

### C. API Endpoints (`app/main.py`) & Keamanan
- **Autentikasi**: Dependency `verify_client_token` memverifikasi header `Authorization: Bearer <RAILY_API_TOKEN>` menggunakan **`secrets.compare_digest`** (tahan *timing attack*) kapan pun `RAILY_API_TOKEN` disetel di `.env`.
- **Endpoint Saat Ini (Fase 3)**:
  - `GET /healthz` — Status layanan, waktu server `Asia/Jakarta` (`+07:00`), jadwal siklus 8 jam, dan status konfigurasi LLM.
  - `GET /v1/sources/registry` — Daftar seluruh adapter sumber resmi yang terdaftar.
  - `GET /v1/explore/us-states` — Indeks 50 negara bagian AS dikelompokkan dalam 4 wilayah Sensus.
- **Endpoint Target Fase 5–6 (Tanggung Jawab Developer Berikutnya)**:
  - `GET /v1/editions/latest` — Edisi aktif terbaru lengkap dengan artikel General & Personal, grafik, dan tautan sumber.
  - `GET /v1/editions/history` — Daftar riwayat edisi 8 jam.
  - `GET /v1/articles/{article_id}` — Detail artikel beserta bukti epistemik, status RUU/regulasi, dan `citations`.
  - `GET /v1/explore/institutions`, `GET /v1/explore/states/{code}` — Riset mendalam lintas edisi.

### D. Penjadwalan 8 Jam (`app/scheduler.py`)
- Menggunakan `AsyncIOScheduler` (APScheduler) dengan zona waktu **`ZoneInfo("Asia/Jakarta")`** (didukung `tzdata` di Windows maupun Linux).
- Jadwal default: **`06:00`, `14:00`, `22:00 WIB`** dengan `misfire_grace_time=600` (10 menit).
- Setiap adapter dijalankan dengan isolasi `try/except`: jika satu situs pemerintah down, adapter lain tetap berjalan dan tidak menggagalkan seluruh edisi.
- Penutupan proses bersih menggunakan `asyncio.Event()` + `scheduler.shutdown(wait=False)` dalam blok `finally`.

---

## 5. Cara Menjalankan & Menguji Back-End Secara Lokal

### Opsi A: Pengembangan Lokal (Windows PowerShell)
```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt

# 1. Jalankan seluruh unit & API test (10/10 tests)
.\.venv\Scripts\python.exe -m pytest -v

# 2. Verifikasi skrip migrasi SQL Alembic tanpa perlu Postgres aktif
.\.venv\Scripts\alembic.exe upgrade head --sql

# 3. Jalankan server FastAPI secara lokal (hot-reload)
.\.venv\Scripts\uvicorn.exe app.main:app --reload --port 8000
```

### Opsi B: Stack Produksi Lokal (Docker Compose)
```bash
cd backend
cp .env.example .env
# Isi POSTGRES_PASSWORD, RAILY_API_TOKEN, CONGRESS_GOV_API_KEY, dan LLM_API_KEY di .env
docker compose up --build -d
```
Container `api` otomatis menjalankan `alembic upgrade head` terlebih dahulu sebelum menyalakan Uvicorn (`--workers 2`), berjalan sebagai user non-root `raily`, dan dipantau oleh `HEALTHCHECK` ke `http://127.0.0.1:8000/healthz`.
