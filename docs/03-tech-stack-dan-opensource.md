# 03 — Tech Stack, Library Open-Source, & Sumber Data Publik

Dokumen ini mencatat seluruh bahasa pemrograman, framework, library open-source, font tipografi, dan API data publik yang benar-benar terpasang dan digunakan dalam proyek **Raily**, beserta versi persis dan perannya.

---

## 1. Tech Stack Front-End (Android · `app/build.gradle.kts` & `gradle/libs.versions.toml`)

### A. Inti Platform & UI
| Teknologi / Library | Koordinat / Artefak | Versi | Lisensi | Fungsi di Raily |
| :--- | :--- | :--- | :--- | :--- |
| **Kotlin** | `org.jetbrains.kotlin.plugin.compose` | `2.4.21` | Apache-2.0 | Bahasa utama aplikasi Android |
| **Android Gradle Plugin (AGP)** | `com.android.application` | `9.1.1` | Apache-2.0 | Build system APK/AAB + R8 |
| **Jetpack Compose BOM** | `androidx.compose:compose-bom` | `2026.06.01` | Apache-2.0 | UI deklaratif Material 3 (`material3`, `ui`, `ui-graphics`, `material-icons-extended`) |
| **AndroidX Activity Compose** | `androidx.activity:activity-compose` | `1.10.1` | Apache-2.0 | Edge-to-edge & `BackHandler` |
| **AndroidX Lifecycle & ViewModel** | `androidx.lifecycle:lifecycle-*-compose` | `2.8.7` | Apache-2.0 | `MeridianViewModel`, `collectAsStateWithLifecycle()` |
| **Kotlinx Coroutines** | `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.2` | Apache-2.0 | Pemanggilan jaringan paralel & aliran `StateFlow` |

### B. Penyimpanan Lokal & Jaringan
| Teknologi / Library | Koordinat / Artefak | Versi | Lisensi | Fungsi di Raily |
| :--- | :--- | :--- | :--- | :--- |
| **Room Persistence Library** | `androidx.room:room-runtime`, `room-ktx`, `room-compiler` | `2.7.0` | Apache-2.0 | Database SQLite lokal versi 3 (6 tabel, migrasi eksplisit, offline-first cache) |
| **KSP (Kotlin Symbol Processing)** | `com.google.devtools.ksp` | `2.3.14` | Apache-2.0 | Code generation DAO & export schema Room JSON |
| **OkHttp** | `com.squareup.okhttp3:okhttp` | `4.10.0` | Apache-2.0 | Klien HTTP/HTTPS ringan untuk API terbuka & ekstraksi HTML |
| **Coil Compose** | `io.coil-kt:coil-compose` | `2.7.0` | Apache-2.0 | Pemanggilan & caching gambar editorial serta sampul buku Open Library |

### C. Library Open-Source Editorial Khusus (Keunggulan Produk)
| Proyek Open-Source | Repositori GitHub / Artefak | Versi | Lisensi | Peran di Raily |
| :--- | :--- | :--- | :--- | :--- |
| **Vico Charts (Compose M3)** | `patrykandpatrick/vico` (`com.patrykandpatrick.vico:compose-m3`) | `2.1.3` | Apache-2.0 | Grafik data jurnalisme native Compose (garis, kolom, sumbu terformat rapi di mobile) |
| **Readability4J** *(terinspirasi arsitektur ReadYou)* | `dankito/Readability4J` (`net.dankito.readability4j:readability4j`) | `1.0.8` | Apache-2.0 | Ekstraksi teks artikel bersih dari HTML web (membuang iklan/chrome, mirip Mozilla Readability) |
| **Multiplatform Markdown Renderer** | `mikepenz/multiplatform-markdown-renderer` (`com.mikepenz:multiplatform-markdown-renderer-m3`) | `0.35.0` | Apache-2.0 | Merender artikel panjang & hasil ekstraksi Readability4J ke tipografi Material 3 secara native |

### D. Pengujian Android
| Library | Versi | Fungsi |
| :--- | :--- | :--- |
| **JUnit 4** (`junit:junit`) | `4.13.2` | Unit testing katalog, parser, dan `AlertEngine` |
| **Robolectric** (`org.robolectric:robolectric`) | `4.16.1` | Menjalankan test komponen Android langsung di JVM tanpa emulator |
| **Kotlinx Coroutines Test** | `1.10.2` | Pengujian kode suspend & Flow |
| **Compose UI Test JUnit4** & **Espresso** | BOM / `3.7.0` | Pengujian interaksi UI |

### E. Tipografi Broadsheet (`app/src/main/res/font/`)
| Font | Lisensi | Penggunaan |
| :--- | :--- | :--- |
| **Newsreader** (`newsreader.ttf`) | SIL OFL 1.1 | Headline utama, judul artikel, dan masthead bergaya koran |
| **Public Sans** (`public_sans.ttf`) | SIL OFL 1.1 | Teks isi artikel panjang agar ringan dibaca 20–30 menit |
| **Barlow Condensed** (`barlow_condensed.ttf`) | SIL OFL 1.1 | Label rubrik, kategori institusi, dan angka sorotan |
| **IBM Plex Mono** (`ibm_plex_mono.ttf`) | SIL OFL 1.1 | Angka tabular (`tnum`), kode dokumen, waktu WIB, dan sumber |

---

## 2. Tech Stack Back-End (Python · `backend/requirements.txt` & `backend/Dockerfile`)

| Teknologi / Library | Batasan Versi | Lisensi | Peran di Raily |
| :--- | :--- | :--- | :--- |
| **Python** | `3.12` (Docker) / `>=3.11` (tested 3.14) | PSF | Bahasa utama layanan riset, pipeline AI, & REST API |
| **FastAPI** | `>=0.115.0,<1.0.0` | MIT | Web framework REST API async + dokumentasi OpenAPI otomatis |
| **Uvicorn (`[standard]`)** | `>=0.32.0,<1.0.0` | BSD-3-Clause | ASGI server produksi (`uvloop`/`httptools`/`websockets`) |
| **Pydantic v2** | `>=2.9.0,<3.0.0` | MIT | Validasi skema ketat (`NormalizedDocument`, `DraftArticle`, `QAResult`) |
| **Pydantic Settings** | `>=2.6.0,<3.0.0` | MIT | Manajemen environment variable `.env` yang tervalidasi |
| **PostgreSQL** | `16-alpine` (Docker) | PostgreSQL | Basis data relasional utama untuk 12 tabel provenance & edisi |
| **SQLAlchemy 2.0 (`[asyncio]`)** | `>=2.0.36,<3.0.0` | MIT | ORM async modern dengan `Mapped[...]` type-safe |
| **asyncpg** | `>=0.30.0,<1.0.0` | Apache-2.0 | Driver PostgreSQL async berkinerja tinggi |
| **Alembic** | `>=1.14.0,<2.0.0` | MIT | Manajemen migrasi skema basis data terversi |
| **HTTPX** | `>=0.28.0,<1.0.0` | BSD-3-Clause | Klien HTTP async untuk seluruh Source Adapters (HTTPS-only) |
| **APScheduler** | `>=3.10.4,<4.0.0` | MIT | Penjadwalan otomatis siklus `06:00 / 14:00 / 22:00 WIB` |
| **tzdata** | `>=2024.2` | Apache-2.0 | Basis data zona waktu IANA agar `ZoneInfo("Asia/Jakarta")` jalan di Windows & container minimal |
| **Pytest & pytest-asyncio** | `>=8.3.0`, `>=0.24.0` | MIT / Apache-2.0 | Pengujian otomatis QA Gate, adapter, ORM, dan endpoint FastAPI |
| **Docker & Docker Compose** | Compose v2 | Apache-2.0 | Kontainerisasi stack 3 layanan (`postgres`, `api`, `scheduler`) |

---

## 3. Sumber Data Publik & Institusional yang Digunakan

### A. Sumber Terbuka Tanpa API Key (Aktif)
| Sumber | Endpoint | Cakupan di Raily | Lisensi / Sifat |
| :--- | :--- | :--- | :--- |
| **GDELT Project DOC 2.0** | `https://api.gdeltproject.org/api/v2/doc/doc` | Live wire berita ID & EN, filter domain resmi Tiongkok (`gov.cn`, `xinhuanet.com`, `news.cn`), dan kebijakan Indonesia | Open Data |
| **Federal Register API v1 (NARA)** | `https://www.federalregister.gov/api/v1/documents.json` | Executive Orders, Proposed Rules, Final Rules, dan pemberitahuan lembaga federal AS | US Public Domain |
| **World Bank Open Data API v2** | `https://api.worldbank.org/v2/country/...` | Inflasi CPI, PDB riil, cadangan devisa, utang pemerintah/PDB, transaksi berjalan, pengangguran, rasio Gini | CC-BY 4.0 |
| **Frankfurter (ECB FX)** | `https://api.frankfurter.app/` | Kurs referensi harian ECB (USD/IDR & mata uang peer) | Open-Source / ECB |
| **Open Library Search API** | `https://openlibrary.org/search.json` | Eksplorasi & pencarian buku intelektual beserta sampul | Open Data (Internet Archive) |
| **Wikimedia On This Day** | `https://api.wikimedia.org/feed/v1/wikipedia/en/onthisday/` | Arsip peristiwa sejarah harian | CC-BY-SA 4.0 |
| **USGS Earthquakes GeoJSON** | `https://earthquake.usgs.gov/fdsnws/event/1/query` | Data gempa bumi signifikan Indonesia & global | US Public Domain |

### B. Sumber Resmi Memerlukan API Key Server-Side (`backend/.env`)
| Sumber | Environment Variable | Kegunaan |
| :--- | :--- | :--- |
| **Congress.gov API v3** | `CONGRESS_GOV_API_KEY` | Pelacakan RUU DPR/Senat AS, komite, aksi terbaru, dan status `Public Law` |
| **Pluggable LLM Provider** | `LLM_PROVIDER`, `LLM_MODEL`, `LLM_API_KEY` | Sintesis artikel orisinal Bahasa Indonesia yang grounded ke dokumen primer |

---

## 4. Komponen yang Sengaja Dihapus atau Dilarang

Developer berikutnya **tidak boleh** memasukkan kembali item berikut tanpa keputusan arsitektur eksplisit:
1. **Seluruh UI Cuaca (*Weather Widgets*)**: Dihapus secara permanen sesuai arahan pemilik produk (Raily bukan aplikasi prakiraan cuaca).
2. **Filter Waktu *Quarterly* (Kuartalan)**: Filter edisi dikunci pada **Harian (`DAILY`)** dan **Bulanan (`MONTHLY`)** (plus opsi arsip tahunan/historis di Pustaka bila dikembangkan kemudian).
3. **Firebase (`firebase-auth`, `firebase-firestore`, `firebase-ai`, `firebase-appcheck-debug`), Retrofit, & Moshi**: Sudah dihapus dari `app/build.gradle.kts` karena tidak dipakai dan memperbesar ukuran APK/permukaan serangan.
4. **Artefak AI Studio (`.aistudio/`, `public/assets/aistudio/`, `metadata.json`)**: Di-gitignore dan **dilarang keras** di-commit atau di-push ke GitHub.
5. **Fitur Media Sosial / Infinite Scroll / Notifikasi Agresif**: Bertentangan langsung dengan filosofi *finite intellectual reading* Raily.
