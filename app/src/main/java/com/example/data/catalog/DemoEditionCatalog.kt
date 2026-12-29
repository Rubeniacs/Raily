package com.example.data.catalog

import com.example.data.remote.OpenSourceBundle
import com.example.domain.AlternativeSourceLink
import com.example.domain.BriefingEnvironment
import com.example.domain.CadenceFilter
import com.example.domain.EditionCycle
import com.example.domain.EditorialArticle
import com.example.domain.EditorialVideoBriefing
import com.example.domain.EditorialVisualization
import com.example.domain.EpistemicClass
import com.example.domain.EvidencePoint
import com.example.domain.ExecutiveActionTracker
import com.example.domain.HistoricalEditionRecord
import com.example.domain.LegislativeTracker
import com.example.domain.SourceCategory
import com.example.domain.UsCensusRegion
import com.example.domain.UsStateCoverageRecord

/**
 * Phase 2 Complete Editorial Demonstration Edition.
 * All demonstration articles are explicitly labeled `isDemonstration = true` so sample editorial
 * architecture is never misrepresented as breaking real-time news.
 * Quantitative charts strictly reuse verified BPS / MoF / ICE / live World Bank & ECB datasets.
 */
object DemoEditionCatalog {

    fun buildArticles(openSource: OpenSourceBundle): List<EditorialArticle> {
        val liveFxSeries = openSource.fx?.let { fx ->
            if (fx.idr30DayPoints.size >= 2) {
                com.example.domain.ObservationSeries(
                    title = "USD / IDR Exchange Rate (ECB Reference)",
                    unit = "IDR",
                    referencePeriod = "${fx.idr30DayPoints.first().label} – ${fx.idr30DayPoints.last().label}",
                    publicationDate = "ECB ${fx.date}",
                    source = "Frankfurter API (European Central Bank)",
                    status = com.example.domain.ObservationStatus.OFFICIAL,
                    currentValueDisplay = String.format(java.util.Locale.US, "%,.0f", fx.usdToIdr),
                    previousValueDisplay = String.format(java.util.Locale.US, "%,.0f", fx.idr30DayPoints[fx.idr30DayPoints.lastIndex - 1].value),
                    baselineLabel = "14-session ECB daily reference rate",
                    interpretation = "Angka lebih tinggi berarti rupiah melemah terhadap dolar AS.",
                    methodology = "Kurs referensi harian resmi Bank Sentral Eropa melalui Frankfurter API.",
                    points = fx.idr30DayPoints
                )
            } else null
        }

        val liveCpiSeries = openSource.worldBankSeries[27]

        return listOf(
            // =========================================================================
            // GENERAL (6 COMPLETE REPRESENTATIVE ARTICLES)
            // =========================================================================

            // 1. US CONGRESS
            EditorialArticle(
                id = "demo_gen_congress",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "KONGRES AS · LEGISLASI",
                pillarEn = "US CONGRESS · LEGISLATION",
                institutionBadge = "US Congress · House Ways & Means / Senate Finance",
                accentKey = "navy",
                headlineId = "Cara Membaca Proses Legislasi Kongres AS: Mengapa RUU di Komite Belum Berarti Hukum",
                headlineEn = "Inside the US Congressional Process: Why Committee Markup Does Not Mean Enacted Law",
                subheadlineId = "Melacak perjalanan RUU anggaran dan infrastruktur dari meja komite, skor fiskal Congressional Budget Office, hingga batas suara di Senat.",
                subheadlineEn = "Tracking appropriations and infrastructure bills from committee referral and Congressional Budget Office scoring to Senate floor thresholds.",
                leadSummaryId = "Banyak tajuk media memperlakukan pengajuan RUU di Washington seolah kebijakan sudah berlaku. Padahal, secara konstitusional, sebuah RUU harus melewati rujukan komite, hearing, markup, pemungutan suara dua kamar, rekonsiliasi, hingga tanda tangan Presiden.",
                leadSummaryEn = "Headlines routinely treat bill introductions in Washington as enacted policy. Constitutionally, legislation must clear committee jurisdiction, markup, both chambers, conference/reconciliation, and presidential signature.",
                bodyMarkdownId = """
## Mengapa Tahapan Institusional Ini Penting

Di dalam sistem legislatif Amerika Serikat, **House of Representatives** dan **Senate** memiliki kewenangan setara untuk mengubah teks undang-undang. Mayoritas RUU yang diajukan setiap sesi Kongres tidak pernah melewati tahap **Committee Referral**—bukan karena tidak populer di media, melainkan karena pimpinan komite tidak menjadwalkan *markup*.

## Mekanisme Komite, Amandemen, dan Skor CBO

Sebelum sebuah rancangan anggaran atau perpajakan naik ke sidang paripurna (*floor consideration*), komite yurisdiksi seperti **House Ways and Means Committee** atau **Senate Appropriations Committee** mengadakan dengar pendapat (*hearing*) dengan saksi ahli, lalu memasuki sesi *markup* untuk memungut suara atas amandemen pasal demi pasal.

Pada tahap ini, **Congressional Budget Office (CBO)** menerbitkan estimasi biaya non-partisan (*cost estimate*) selama 10 tahun. Skor CBO menentukan apakah RUU memenuhi aturan *budget reconciliation* di Senat (yang memungkinkan pengesahan dengan mayoritas sederhana 51 suara, menghindari ambang *filibuster* 60 suara).

> **Prinsip Pembacaan Raily:** Selama RUU belum disahkan dengan teks identik oleh House dan Senate serta ditandatangani Presiden (atau lolos *veto override* dua pertiga suara), statusnya adalah **bukan hukum yang berlaku**.

## Relevansi bagi Indonesia

Keputusan komite perdagangan dan anggaran Kongres AS secara langsung menentukan perpanjangan fasilitas tarif, subsidi industri domestik AS, serta kebutuhan pembiayaan defisit federal yang memengaruhi imbal hasil US Treasury 10 tahun—jangkar utama biaya utang negara berkembang termasuk Indonesia.
                """.trimIndent(),
                bodyMarkdownEn = """
## Why Institutional Stages Matter

Inside the US legislature, the **House of Representatives** and **Senate** hold co-equal power to amend statutory text. Most introduced bills never clear **Committee Referral** because committee chairs decline to schedule a *markup*.

## Committees, Amendments, and CBO Scoring

Before a fiscal or trade bill reaches floor consideration, committees of jurisdiction such as **House Ways and Means** or **Senate Appropriations** hold oversight hearings and amend text line by line in markup. The non-partisan **Congressional Budget Office (CBO)** then publishes a 10-year fiscal score, which governs whether Senate *budget reconciliation* rules apply (51-vote threshold rather than the 60-vote cloture bar).

> **Raily Editorial Standard:** Until identical text passes both chambers and receives Presidential signature (or a two-thirds veto override), a bill is **not enacted law**.

## Relevance to Indonesia

Congressional appropriations, tariff authorities, and federal borrowing limits directly influence 10-year US Treasury yields—the primary global benchmark shaping emerging-market bond spreads and rupiah capital flows.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Pasal I Ayat 7 Konstitusi AS mensyaratkan teks identik disetujui House dan Senate sebelum diserahkan kepada Presiden (Enrollment).",
                        "Article I, Section 7 of the US Constitution requires identical text passed by both chambers before enrollment to the President.",
                        "Congress.gov · Legislative Process"
                    ),
                    EvidencePoint(
                        EpistemicClass.OFFICIAL_STATEMENT,
                        "Congressional Budget Office (CBO) menyediakan proyeksi dampak anggaran 10 tahun secara non-partisan bagi komite Kongres.",
                        "The Congressional Budget Office provides non-partisan 10-year budget impact estimates for congressional committees.",
                        "CBO.gov · Statutory Mandate"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Perubahan keseimbangan kursi di House dan Senate pasca-pemilu mempersempit ruang kompromi lintas partai pada RUU belanja non-darurat.",
                        "Narrow majorities in the House and Senate constrain bipartisan bargaining room on discretionary spending bills.",
                        "Analisis Redaksi Raily (Edisi Demonstrasi)"
                    )
                ),
                whatToWatchNextId = "Pantau jadwal markup komite Appropriations dan publikasi skor fiskal CBO terbaru sebelum tenggat pendanaan federal.",
                whatToWatchNextEn = "Watch upcoming Appropriations committee markup calendars and new CBO cost estimates ahead of federal funding deadlines.",
                readMinutes = 4,
                isDemonstration = true,
                legislativeTracker = LegislativeTracker(
                    billNumber = "DEMO · H.R. Appropriations & Trade Framework",
                    congressSession = "119th / 120th Congress (Demonstrasi)",
                    chamber = "House & Senate",
                    committee = "House Ways & Means / Appropriations",
                    sponsor = "Bipartisan Committee Leadership (Ilustrasi Tahap)",
                    stagesId = listOf("Pengajuan", "Komite", "Hearing & Markup", "Paripurna", "Dua Kamar", "Presiden", "UU Berlaku"),
                    stagesEn = listOf("Introduced", "Committee", "Hearing/Markup", "Floor Vote", "Both Chambers", "President", "Public Law"),
                    currentStageIndex = 2,
                    isEnactedLaw = false,
                    cboSummaryId = "Evaluasi skor fiskal 10 tahun oleh Congressional Budget Office menentukan kelayakan prosedur rekonsiliasi anggaran.",
                    cboSummaryEn = "10-year Congressional Budget Office fiscal scoring governs budget reconciliation eligibility.",
                    nextStepId = "Pemungutan suara persetujuan komite (Committee Report) sebelum masuk agenda sidang paripurna.",
                    nextStepEn = "Committee approval vote and formal Committee Report prior to floor scheduling."
                ),
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "The Legislative Process — Official Guide",
                        publisher = "Congress.gov (Library of Congress)",
                        url = "https://www.congress.gov/legislative-process",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Dokumen primer resmi yang merinci seluruh 16 tahapan legislasi dari pengajuan hingga pengesahan hukum.",
                        perspectiveEn = "Official primary reference detailing every legislative stage from introduction to public law."
                    ),
                    AlternativeSourceLink(
                        title = "Cost Estimates & Budget Outlook",
                        publisher = "Congressional Budget Office (CBO)",
                        url = "https://www.cbo.gov/cost-estimates",
                        category = SourceCategory.OFFICIAL_INSTITUTION,
                        perspectiveId = "Menyajikan analisis konsekuensi fiskal dan utang non-partisan, berbeda dari pembingkaian politik partisan.",
                        perspectiveEn = "Provides non-partisan fiscal and debt impact analysis distinct from partisan political framing."
                    ),
                    AlternativeSourceLink(
                        title = "Oversight Reports & Accountability",
                        publisher = "U.S. Government Accountability Office (GAO)",
                        url = "https://www.gao.gov/reports-testimonies",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Audit independen implementasi program pemerintah dan efektivitas belanja lembaga federal.",
                        perspectiveEn = "Independent audit of federal program execution and agency spending effectiveness."
                    )
                )
            ),

            // 2. WHITE HOUSE & EXECUTIVE BRANCH
            EditorialArticle(
                id = "demo_gen_whitehouse",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "GEDUNG PUTIH · EKSEKUTIF",
                pillarEn = "WHITE HOUSE · EXECUTIVE",
                institutionBadge = "White House · Federal Register · Dept. of Commerce",
                accentKey = "red",
                headlineId = "Membedakan Pidato Presiden, Executive Order, dan Regulasi Final di Federal Register",
                headlineEn = "Separating Presidential Rhetoric, Executive Orders, and Binding Federal Register Rules",
                subheadlineId = "Mengapa perintah eksekutif di Gedung Putih sering memerlukan berbulan-bulan proses rulemaking lembaga federal dan rentan diuji di pengadilan.",
                subheadlineEn = "Why White House executive orders frequently require months of agency rulemaking and face federal court review before taking effect.",
                leadSummaryId = "Pengumuman kebijakan perdagangan, tarif, atau deregulasi oleh Gedung Putih tidak otomatis mengubah aturan di lapangan pada hari yang sama. Raily melacak dasar hukum undang-undang, lembaga pelaksana, tahap Federal Register, serta status gugatan pengadilan.",
                leadSummaryEn = "White House announcements on tariffs, trade, or deregulation rarely change legal obligations overnight. Raily tracks statutory authority, implementing agencies, Federal Register stages, and court injunctions.",
                bodyMarkdownId = """
## Batas Kewenangan Eksekutif

Seorang Presiden AS dapat menerbitkan **Executive Order**, **Presidential Memorandum**, atau **Proclamation**. Namun, kekuasaan itu harus bertumpu pada kewenangan yang didelegasikan oleh Konstitusi atau undang-undang Kongres—misalnya *Section 232* atau *Section 301* untuk kebijakan tarif, atau *Administrative Procedure Act (APA)* untuk regulasi lembaga independen.

## Dari Pengumuman Menuju Aturan Mengikat

Lembaga seperti **Department of the Treasury**, **Department of Commerce**, **Environmental Protection Agency (EPA)**, dan **Federal Trade Commission (FTC)** umumnya wajib menerbitkan *Notice of Proposed Rulemaking (NPRM)* di **Federal Register**, membuka masa komentar publik melalui **Regulations.gov**, lalu meninjau dampak ekonomi di **Office of Information and Regulatory Affairs (OIRA)** sebelum aturan menjadi *Final Rule*.

## Uji Yudisial

Setelah aturan final terbit, pihak terdampak dapat menggugat ke pengadilan federal. Pengadilan dapat menerbitkan *preliminary injunction* yang menangguhkan berlakunya kebijakan sampai ada putusan berkekuatan hukum tetap.
                """.trimIndent(),
                bodyMarkdownEn = """
## Boundaries of Executive Authority

A US President may issue **Executive Orders**, **Presidential Memoranda**, or **Proclamations**, yet binding domestic effects must rest on constitutional or statutory delegation—such as Trade Expansion Act Section 232 or Administrative Procedure Act (APA) procedures.

## From Announcement to Effective Rule

Departments and agencies (**Treasury**, **Commerce**, **EPA**, **FTC**) generally publish a *Notice of Proposed Rulemaking* in the **Federal Register**, gather public comments via **Regulations.gov**, and clear economic review at **OIRA** before issuing an enforceable *Final Rule*.

## Judicial Review

Affected states, firms, or civil groups frequently challenge final rules in federal court, where preliminary injunctions can pause implementation pending appellate review.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Setiap regulasi federal yang mengikat publik wajib dipublikasikan secara resmi melalui Federal Register sesuai Administrative Procedure Act.",
                        "Binding federal agency regulations must be formally published in the Federal Register under the Administrative Procedure Act.",
                        "FederalRegister.gov · Primary Legal Record"
                    ),
                    EvidencePoint(
                        EpistemicClass.OFFICIAL_STATEMENT,
                        "Executive Order mengarahkan lembaga eksekutif federal, tetapi tidak dapat secara sepihak mencabut undang-undang yang disahkan Kongres.",
                        "Executive orders direct federal agencies but cannot unilaterally repeal statutes enacted by Congress.",
                        "WhiteHouse.gov / Congressional Research Service"
                    ),
                    EvidencePoint(
                        EpistemicClass.DISPUTED,
                        "Batas kewenangan presiden dalam menetapkan tarif luas atau kebijakan darurat sering menjadi sengketa hukum aktif di pengadilan federal.",
                        "The scope of presidential authority over broad tariffs and emergency declarations frequently faces active federal court challenges.",
                        "Analisis Hukum Administrasi AS (Demonstrasi)"
                    )
                ),
                whatToWatchNextId = "Cek publikasi Notice of Proposed Rulemaking di Federal Register dan putusan sela pengadilan distrik terkait kewenangan lembaga.",
                whatToWatchNextEn = "Monitor Federal Register Notices of Proposed Rulemaking and federal district court injunction rulings.",
                readMinutes = 4,
                isDemonstration = true,
                executiveTracker = ExecutiveActionTracker(
                    actionTypeId = "Executive Order → Rulemaking Lembaga (Demonstrasi)",
                    actionTypeEn = "Executive Order → Agency Rulemaking (Demo)",
                    agency = "Dept. of Commerce / USTR / OIRA",
                    legalAuthority = "Administrative Procedure Act & Trade Statutes",
                    stagesId = listOf("Pengumuman", "Usulan Aturan", "Komentar Publik", "Aturan Final", "Efektif / Pengadilan"),
                    stagesEn = listOf("Announcement", "Proposed Rule", "Public Comment", "Final Rule", "Effective / Court"),
                    currentStageIndex = 1,
                    courtChallengeId = "Tahap usulan aturan belum memiliki kekuatan hukum final dan masih terbuka untuk komentar publik serta uji yudisial.",
                    courtChallengeEn = "Proposed rules are not yet legally binding and remain open to public comment and judicial review."
                ),
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Daily Journal of the United States Government",
                        publisher = "Federal Register (NARA)",
                        url = "https://www.federalregister.gov/",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Sumber primer harian seluruh Executive Orders, proposed rules, dan final rules pemerintah federal AS.",
                        perspectiveEn = "Official daily primary record of all US Executive Orders, proposed rules, and final rules."
                    ),
                    AlternativeSourceLink(
                        title = "Public Regulatory Dockets & Comments",
                        publisher = "Regulations.gov",
                        url = "https://www.regulations.gov/",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Memungkinkan pembaca memeriksa langsung masukan industri, akademisi, dan masyarakat atas rancangan regulasi.",
                        perspectiveEn = "Allows direct inspection of industry, academic, and civic comments on pending federal rules."
                    )
                )
            ),

            // 3. UNDERREPRESENTED US STATE (MAINE — NORTHEAST)
            EditorialArticle(
                id = "demo_gen_us_state_maine",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "NEGARA BAGIAN AS · MAINE",
                pillarEn = "US STATES · MAINE",
                institutionBadge = "State of Maine · Legislature & Municipalities",
                accentKey = "emerald",
                headlineId = "Di Luar Washington: Bagaimana Negara Bagian Maine Mengatur Pajak Properti dan Pembiayaan Sekolah Lokal",
                headlineEn = "Beyond Washington: How Maine Balances Municipal Property Taxes and Local School Funding",
                subheadlineId = "Mengapa ketegangan fiskal di negara bagian berpenduduk kecil seperti Maine menjelaskan cara kerja nyata federalisme Amerika.",
                subheadlineEn = "Why fiscal debates in less-covered states like Maine illuminate how American federalism actually governs schools, towns, and local budgets.",
                leadSummaryId = "Media internasional hampir selalu menyoroti California, New York, Texas, dan Florida. Padahal, dinamika ekonomi politik sehari-hari warga AS justru berlangsung di tingkat negara bagian dan kota kecil—seperti pembagian beban anggaran sekolah antara pemerintah negara bagian Maine dan pemerintah kota (municipalities).",
                leadSummaryEn = "International coverage overwhelmingly clusters on California, New York, Texas, and Florida. Yet everyday American governance happens inside statehouses, towns, and school districts—exemplified by Maine's property-tax and school-finance architecture.",
                bodyMarkdownId = """
## Siapa Berwenang atas Apa di Tingkat Lokal?

Berbeda dari struktur pemerintahan yang lebih tersentralisasi, otoritas publik di Amerika Serikat terbagi tegas antara **Pemerintah Negara Bagian (State Government)**, **County**, **Municipality (Kota/Town)**, dan **School District (Distrik Sekolah)**.

Di **Maine** (wilayah *Northeast* dengan tradisi rapat kota langsung atau *New England Town Meeting*), sekolah negeri dibiayai bersama melalui kombinasi **transfer anggaran negara bagian** (yang berasal dari pajak penghasilan dan pajak penjualan negara bagian) serta **pajak properti lokal** yang dipungut di tingkat kota.

## Tekanan Demografi dan Kenaikan Nilai Properti

Ketika harga rumah di wilayah pesisir dan pedesaan Maine naik akibat migrasi penduduk kerja jarak jauh dan populasi yang menua, basis pajak properti ikut bergeser. Warga berpenghasilan tetap di kota-kota kecil menghadapi kenaikan tagihan pajak properti, memicu perdebatan rutin di **Maine State Legislature** mengenai formula bantuan pendidikan (*Essential Programs and Services*) dan keringanan pajak properti bagi lansia.

## Pelajaran Institusional

Kasus Maine memperlihatkan bagaimana **federalisme fiskal** memberi otonomi lokal yang tinggi dalam menentukan belanja pendidikan, namun sekaligus menciptakan ketimpangan kapasitas fiskal antar kota kaya dan kota pedesaan jika tidak diimbangi transfer negara bagian.
                """.trimIndent(),
                bodyMarkdownEn = """
## Institutional Division of Authority

Public governance in the United States divides legal authority across **State Governments**, **Counties**, **Municipalities**, and **School Districts**.

In **Maine** (a Northeast state anchored by New England town-meeting governance), public K–12 education is jointly financed through **state budget transfers** (drawn from state income and sales taxes) and **local municipal property taxes**.

## Demographic Shifts and Municipal Finance

As coastal and rural Maine home valuations climbed alongside an aging resident base, fixed-income households faced steeper municipal property tax bills—driving recurring debates inside the **Maine State Legislature** over the state's *Essential Programs and Services* school funding share and property-tax relief credits.

## Institutional Takeaway

Maine illustrates the core trade-off of **fiscal federalism**: high local autonomy over schools and town services paired with fiscal disparity between property-rich coastal towns and rural inland communities.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Di Maine, pembiayaan sekolah negeri dibagi antara alokasi negara bagian dan pungutan pajak properti tingkat municipality/school unit.",
                        "In Maine, public school funding is split between state appropriations and municipal/school-unit property tax assessments.",
                        "Maine Legislature · Office of Fiscal & Program Review"
                    ),
                    EvidencePoint(
                        EpistemicClass.STATISTICAL_DATA,
                        "Maine tercatat sebagai salah satu negara bagian dengan usia median penduduk tertinggi di Amerika Serikat menurut U.S. Census Bureau.",
                        "Maine consistently ranks among the highest median-age states in the United States according to the U.S. Census Bureau.",
                        "U.S. Census Bureau · Demographic Data"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Mengamati negara bagian seperti Maine membantu memahami tekanan fiskal lokal AS yang tak terlihat dari berita nasional Washington.",
                        "Examining states like Maine reveals local fiscal pressures largely invisible in national Washington coverage.",
                        "Catatan Diversitas Geografis Raily (Demonstrasi)"
                    )
                ),
                whatToWatchNextId = "Pantau rancangan APBD negara bagian (Biennial State Budget) Maine serta porsi subsidi pendidikan lokal pada sesi legislatif berikutnya.",
                whatToWatchNextEn = "Watch Maine's biennial state budget allocations and local property-tax relief bills in the next legislative session.",
                readMinutes = 4,
                isDemonstration = true,
                usStateCode = "ME",
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Maine State Legislature — Fiscal & Legislative Records",
                        publisher = "Maine Legislature",
                        url = "https://legislature.maine.gov/",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Dokumen primer legislatif, sidang komite, dan laporan anggaran negara bagian Maine.",
                        perspectiveEn = "Primary legislative records, committee hearings, and fiscal reports for the State of Maine."
                    ),
                    AlternativeSourceLink(
                        title = "Maine Public — Regional Statehouse Reporting",
                        publisher = "Maine Public Broadcasting",
                        url = "https://www.mainepublic.org/",
                        category = SourceCategory.JOURNALISM,
                        perspectiveId = "Liputan jurnalisme publik lokal yang menyoroti dampak langsung kebijakan negara bagian terhadap warga kota kecil.",
                        perspectiveEn = "Local public-broadcasting reporting examining direct impacts on small towns and school districts."
                    )
                )
            ),

            // 4. CHINA & CHINESE COMMUNIST PARTY (CCP)
            EditorialArticle(
                id = "demo_gen_china_ccp",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "TIONGKOK · PKT & STATE COUNCIL",
                pillarEn = "CHINA · CCP & STATE COUNCIL",
                institutionBadge = "Politburo · State Council · NDRC · PBOC",
                accentKey = "ochre",
                headlineId = "Membaca Dokumen Resmi Tiongkok: Membedakan Arahan Politburo, State Council, dan Eksekusi NDRC",
                headlineEn = "Reading Official Chinese Policy: Distinguishing Politburo Signals, State Council Directives, and NDRC Execution",
                subheadlineId = "Cara memisahkan pernyataan resmi lembaga Partai Komunis Tiongkok dan pemerintah pusat dari evaluasi ekonomi independen.",
                subheadlineEn = "How to separate official Chinese Communist Party and central government announcements from independent economic assessment.",
                leadSummaryId = "Memahami arah ekonomi dan kebijakan industri Tiongkok menuntut ketelitian membedakan lembaga penerbitnya. Komunike Politburo menetapkan prioritas politik strategis, State Council menerjemahkannya ke kebijakan administratif, sementara NDRC dan People's Bank of China mengeksekusi instrumen sektoral dan moneter.",
                leadSummaryEn = "Understanding China's industrial and macro direction requires distinguishing publishing institutions: the Politburo sets strategic direction, the State Council issues administrative directives, and the NDRC and PBOC execute sectoral and monetary tools.",
                bodyMarkdownId = """
## Arsitektur Institusi yang Tidak Boleh Dicampuradukkan

Dalam pemberitaan singkat, seluruh keputusan Beijing sering diringkas sebagai "pemerintah Tiongkok". Secara institusional, dokumen resmi memiliki bobot dan fungsi yang berbeda:

- **Politburo & Politburo Standing Committee (PKT):** Menetapkan kerangka prioritas politik-ekonomi tingkat tertinggi melalui komunike rapat berkala dan artikel ideologis-kebijakan di *Qiushi* serta *People's Daily*.
- **State Council (Dewan Negara):** Cabang administratif tertinggi yang menerbitkan dokumen kerja, rencana aksi, dan instruksi kepada kementerian serta pemerintah provinsi.
- **National Development and Reform Commission (NDRC) & MIIT:** Merancang alokasi investasi strategis, target manufaktur teknologi tinggi, dan transisi energi.
- **People's Bank of China (PBOC) & Ministry of Finance:** Mengelola likuiditas perbankan, suku bunga acuan (*LPR*), serta penerbitan obligasi khusus pemerintah daerah.
- **National People's Congress (NPC):** Mengesahkan undang-undang dan target resmi anggaran tahunan pada sidang *Two Sessions* setiap Maret.

## Membandingkan Klaim Resmi dengan Data Independen

Dokumen resmi Tiongkok secara akurat menunjukkan **apa yang diprioritaskan dan diumumkan secara publik oleh kepemimpinan Partai dan Negara**. Namun, Raily tidak memperlakukan target kebijakan resmi sebagai hasil yang otomatis tercapai di lapangan.

Keseimbangan antara stimulus produksi manufaktur (yang mendorong ekspor kendaraan listrik, baterai, dan panel surya) dengan lemahnya konsumsi rumah tangga dan tekanan sektor properti daerah tetap menjadi perdebatan sentral di kalangan ekonom internasional maupun lembaga riset independen.

## Dampak Langsung bagi Indonesia

Kebijakan industri **NDRC** dan likuiditas **PBOC** secara langsung memengaruhi permintaan Tiongkok atas nikel, batu bara, dan CPO Indonesia—sekaligus menentukan intensitas persaingan produk manufaktur impor di pasar domestik ASEAN.
                """.trimIndent(),
                bodyMarkdownEn = """
## Distinct Institutional Roles

Brief headlines often flatten Beijing into a single actor. Institutionally, document provenance matters:

- **Politburo & Politburo Standing Committee (CCP):** Set strategic political-economic priorities via meeting communiqués and doctrinal essays in *Qiushi* and *People's Daily*.
- **State Council:** China's top executive body translating party priorities into administrative plans and ministerial instructions.
- **National Development and Reform Commission (NDRC) & MIIT:** Direct strategic industrial policy, energy transition, and manufacturing investment.
- **People's Bank of China (PBOC) & Ministry of Finance:** Manage liquidity, loan prime rates, and special local-government bond quotas.
- **National People's Congress (NPC):** Enacts formal statutes and ratifies annual fiscal targets each March.

## Separating Official Announcements from Independent Verification

Official Chinese documents reliably establish **what the party-state has publicly decided to prioritize**, without automatically verifying economic outcomes on the ground. External economists continue comparing official industrial targets against household consumption trends, local fiscal debt, and deflationary pressures.

## Relevance to Indonesia

NDRC industrial priorities and PBOC liquidity cycles directly drive Chinese demand for Indonesian nickel, coal, and palm oil while shaping manufacturing competition across ASEAN.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.OFFICIAL_STATEMENT,
                        "State Council dan NDRC menerbitkan dokumen kebijakan administratif publik yang mengarahkan kementerian dan pemerintah provinsi di Tiongkok.",
                        "The State Council and NDRC publish formal administrative policy documents guiding ministries and provincial governments.",
                        "State Council (english.www.gov.cn) · Official Portal"
                    ),
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Politburo adalah organ pimpinan Partai Komunis Tiongkok, berbeda secara struktural dari State Council (eksekutif negara) dan National People's Congress (legislatif).",
                        "The Politburo is a CCP leadership body structurally distinct from the State Council (executive) and National People's Congress (legislature).",
                        "Struktur Konstitusional & Partai RRT"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Ekonom independen menilai ketergantungan pada ekspor manufaktur untuk mengimbangi lemahnya sektor properti berisiko memicu gesekan dagang global.",
                        "Independent economists note that relying on manufacturing exports to offset property-sector drag increases global trade friction.",
                        "Analisis Perbandingan Eksternal (Demonstrasi)"
                    )
                ),
                whatToWatchNextId = "Pantau komunike rapat ekonomi berkala Politburo, kuota obligasi khusus pemerintah daerah dari Ministry of Finance, dan rilis data NBS.",
                whatToWatchNextEn = "Watch regular Politburo economic readouts, Ministry of Finance special bond quotas, and National Bureau of Statistics releases.",
                readMinutes = 5,
                isDemonstration = true,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "State Council of the People's Republic of China — Official Policies",
                        publisher = "State Council (gov.cn)",
                        url = "https://english.www.gov.cn/policies/",
                        category = SourceCategory.OFFICIAL_INSTITUTION,
                        perspectiveId = "Publikasi langsung arahan administratif dan kebijakan resmi pemerintah pusat RRT.",
                        perspectiveEn = "Direct official publication of central government administrative directives and policy notices."
                    ),
                    AlternativeSourceLink(
                        title = "National Bureau of Statistics of China — Statistical Releases",
                        publisher = "NBS China",
                        url = "https://www.stats.gov.cn/english/",
                        category = SourceCategory.STATISTICAL_DB,
                        perspectiveId = "Data statistik resmi output industri, CPI, dan PDB sebagai pembanding terhadap komunike kebijakan.",
                        perspectiveEn = "Official statistical series on industrial output, CPI, and GDP to cross-check policy communiqués."
                    ),
                    AlternativeSourceLink(
                        title = "World Bank China Economic Updates",
                        publisher = "World Bank",
                        url = "https://www.worldbank.org/en/country/china",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Evaluasi eksternal mengenai risiko struktural properti, konsumsi domestik, dan fiskal daerah.",
                        perspectiveEn = "Independent external assessment of property-sector adjustment, domestic demand, and local fiscal debt."
                    )
                )
            ),

            // 5. INDONESIA (WITH VERIFIED VICO VISUALIZATION #1)
            EditorialArticle(
                id = "demo_gen_indonesia_apbn",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.MONTHLY,
                pillarId = "INDONESIA · FISKAL & PDB",
                pillarEn = "INDONESIA · FISCAL & GDP",
                institutionBadge = "BPS · Kementerian Keuangan RI · Bank Indonesia",
                accentKey = "red",
                headlineId = "Pertumbuhan PDB 5,47% dan Utang 40,30% PDB: Membaca Ruang Fiskal APBN di Balik Angka Utama",
                headlineEn = "5.47% Real GDP Growth & 40.30% Debt-to-GDP: Reading Indonesia's Fiscal Room Beneath the Headlines",
                subheadlineId = "Mengapa disiplin batas utang hukum 60% dan rasio pajak menjadi penentu utama kapasitas belanja pemerintah dan stabilitas rupiah.",
                subheadlineEn = "Why Indonesia's 60% statutory debt cap and tax-to-GDP base determine public spending capacity and rupiah stability.",
                leadSummaryId = "Data rilis BPS menunjukkan pertumbuhan ekonomi riil Indonesia berada di 5,47% (YoY) pada Q3 2026, naik +0,18 poin persentase dari Q2 (5,29%), sementara rasio utang pemerintah pusat turun ke 40,30% PDB. Memahami mekanisme di balik kedua angka ini krusial untuk menilai ketahanan APBN.",
                leadSummaryEn = "Official BPS releases place Indonesia's Q3 2026 real GDP growth at 5.47% YoY (+0.18 pp from Q2's 5.29%), while central government debt eased to 40.30% of GDP. Understanding the fiscal mechanism behind both numbers reveals APBN resilience.",
                bodyMarkdownId = """
## Mekanisme Anggaran: Bukan Sekadar Persentase Utang

Indonesia memiliki jangkar hukum fiskal yang ketat melalui **UU Keuangan Negara**: defisit APBN dibatasi maksimal **3% PDB** dan total utang pemerintah dibatasi maksimal **60% PDB**. Dengan posisi utang **40,30% PDB** (turun 0,96 poin dari 41,26% pada Juni 2026), secara rasio Indonesia masih memiliki ruang hampir 20 poin persentase di bawah batas hukum.

Namun, ekonom keuangan publik menekankan satu indikator pendamping yang lebih sensitif: **rasio pembayaran bunga utang terhadap penerimaan negara**. Karena rasio pajak (*tax ratio*) Indonesia masih relatif rendah dibandingkan rata-rata OECD maupun negara pembanding ASEAN, kenaikan imbal hasil SBN langsung menyedot ruang belanja produktif seperti infrastruktur, pendidikan, dan kesehatan.

## Menguji Kualitas Pertumbuhan 5,47%

Konsumsi rumah tangga menyumbang lebih dari separuh struktur PDB Indonesia. Akselerasi dari 5,29% (Q2) ke 5,47% (Q3) menunjukkan daya tahan permintaan domestik, tetapi perlu dibaca berdampingan dengan komposisi ekspor neto, investasi manufaktur (*PMTB*), serta penciptaan lapangan kerja sektor formal.
                """.trimIndent(),
                bodyMarkdownEn = """
## The Fiscal Mechanism Beyond Headline Debt

Indonesia's **State Finance Law** enforces strict statutory anchors: an annual APBN deficit ceiling of **3% of GDP** and a public debt ceiling of **60% of GDP**. At **40.30% of GDP** (down 0.96 pp from 41.26% in June 2026), Indonesia retains nearly 20 percentage points of legal headroom.

Yet public-finance analysts watch a tighter constraint: **interest payments as a share of state revenue**. Because Indonesia's tax-to-GDP ratio remains modest relative to peer economies, higher sovereign bond yields rapidly crowd out discretionary spending on infrastructure, health, and education.

## Reading the 5.47% Growth Number

Household consumption accounts for over half of Indonesia's GDP. While Q3's acceleration to 5.47% underscores domestic resilience, durable growth requires cross-checking fixed capital formation, manufacturing value-add, and formal-sector job creation.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.STATISTICAL_DATA,
                        "Pertumbuhan PDB riil Indonesia tercatat 5,47% YoY pada Q3 2026 (naik dari 5,29% pada Q2 2026; rentang 5 kuartal: 5,04%–5,61%).",
                        "Indonesia real GDP grew 5.47% YoY in Q3 2026 (up from 5.29% in Q2 2026; 5-quarter range: 5.04%–5.61%).",
                        "BPS · Snapshot Terverifikasi 28 Des 2026"
                    ),
                    EvidencePoint(
                        EpistemicClass.STATISTICAL_DATA,
                        "Rasio utang pemerintah pusat terhadap PDB tercatat 40,30% pada September 2026 (turun dari 41,26% pada Juni 2026), di bawah batas UU 60%.",
                        "Central government debt-to-GDP stood at 40.30% in September 2026 (down from 41.26% in June 2026), below the 60% statutory ceiling.",
                        "Kementerian Keuangan RI (Snapshot Terverifikasi)"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Perluasan basis pajak dan efisiensi subsidi energi tetap lebih menentukan bagi keberlanjutan APBN jangka panjang dibandingkan sekadar menjaga rasio utang di bawah 60%.",
                        "Broadening the tax base and targeting energy subsidies matter more for long-run fiscal space than debt-to-GDP alone.",
                        "Analisis Ekonomi Publik Raily"
                    )
                ),
                whatToWatchNextId = "Pantau realisasi penerimaan pajak bulanan dalam laporan APBN KiTa Kemenkeu dan rilis komponen pengeluaran PDB berikutnya dari BPS.",
                whatToWatchNextEn = "Watch monthly tax collection updates in the Ministry of Finance's APBN KiTa report and next BPS GDP expenditure breakdowns.",
                readMinutes = 5,
                isDemonstration = true,
                linkedQuestionId = 39,
                visualization = EditorialVisualization(
                    titleId = "Pertumbuhan PDB Riil Indonesia (YoY)",
                    titleEn = "Indonesia Real GDP Growth (YoY)",
                    unit = "% YoY",
                    timePeriod = "Q3 2025 – Q3 2026",
                    sourceName = "BPS (Badan Pusat Statistik)",
                    dataDate = "Diperiksa 28 Des 2026",
                    measuresId = "Mengukur laju pertumbuhan tahunan output ekonomi riil atas dasar harga konstan.",
                    measuresEn = "Measures constant-price year-on-year real economic output growth.",
                    captionId = "Pertumbuhan menguat +0,18 poin dari Q2 2026 ke 5,47%, meski sedikit di bawah puncak Q1 2026 (5,61%).",
                    captionEn = "Growth firmed +0.18 pp from Q2 2026 to 5.47%, slightly moderating from the Q1 2026 peak (5.61%).",
                    limitationsId = "Angka PDB agregat tidak otomatis mencerminkan pemerataan pendapatan antar provinsi maupun porsi pekerja formal vs informal.",
                    limitationsEn = "Aggregate GDP growth does not capture inter-provincial distribution or formal vs informal employment quality.",
                    isBarChart = true,
                    isDemonstration = false,
                    series = IndicatorCatalog.indonesiaGdpSeries
                ),
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Badan Pusat Statistik (BPS) — Ekonomi & PDB",
                        publisher = "BPS RI",
                        url = "https://www.bps.go.id/",
                        category = SourceCategory.STATISTICAL_DB,
                        perspectiveId = "Sumber data statistik primer nasional untuk PDB menurut lapangan usaha dan pengeluaran.",
                        perspectiveEn = "Primary national statistical source for GDP by sector and expenditure."
                    ),
                    AlternativeSourceLink(
                        title = "APBN KiTa — Kinerja dan Fakta Anggaran",
                        publisher = "Kementerian Keuangan RI",
                        url = "https://www.kemenkeu.go.id/",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Laporan bulanan resmi realisasi penerimaan pajak, belanja subsidi, dan pembiayaan utang pemerintah.",
                        perspectiveEn = "Official monthly accounting of tax revenue, subsidy expenditure, and sovereign debt financing."
                    ),
                    AlternativeSourceLink(
                        title = "Bank Indonesia — Kebijakan Moneter & BI Rate",
                        publisher = "Bank Indonesia",
                        url = "https://www.bi.go.id/",
                        category = SourceCategory.OFFICIAL_INSTITUTION,
                        perspectiveId = "Perspektif bank sentral terhadap stabilitas inflasi, likuiditas perbankan, dan nilai tukar rupiah.",
                        perspectiveEn = "Central bank perspective on inflation stability, banking liquidity, and rupiah exchange-rate policy."
                    )
                )
            ),

            // 6. INTERNATIONAL ECONOMICS (WITH VERIFIED VICO VISUALIZATION #2)
            EditorialArticle(
                id = "demo_gen_intl_macro",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.MONTHLY,
                pillarId = "EKONOMI INTERNASIONAL",
                pillarEn = "INTERNATIONAL ECONOMICS",
                institutionBadge = "IMF · World Bank · ECB · ICE Energy",
                accentKey = "teal",
                headlineId = "Energi di Atas \$90, Suku Bunga Global, dan Tekanan Neraca Negara Berkembang",
                headlineEn = "Energy Above \$90, Global Rate Divergence, and Balance-of-Payments Pressure on Emerging Markets",
                subheadlineId = "Bagaimana interaksi harga minyak Brent, arah suku bunga Federal Reserve, dan nilai tukar memengaruhi biaya hidup dan subsidi publik.",
                subheadlineEn = "How Brent crude prices, Federal Reserve policy rates, and exchange rates transmit into household costs and sovereign budgets.",
                leadSummaryId = "Ekonomi internasional tidak dapat direduksi menjadi naik-turun indeks saham harian. Yang mengubah ekonomi riil adalah kombinasi biaya energi (Brent \$90,80/barel), arah kebijakan bank sentral utama (Federal Reserve & ECB), serta ketahanan neraca eksternal negara pengimpor energi.",
                leadSummaryEn = "Global economics cannot be reduced to daily equity ticks. What reshapes real economies is the interaction of energy costs (Brent at \$90.80/bbl), major central-bank stances (Federal Reserve & ECB), and external balances of energy-importing nations.",
                bodyMarkdownId = """
## Transmisi Harga Energi ke Ekonomi Riil

Ketika minyak mentah **Brent** bertahan di atas **\$90 per barel** (tercatat \$90,80 pada 24 Desember 2026, naik +0,87% dari \$90,02), dampaknya menjalar melalui tiga saluran:

1. **Ongkos Logistik & Pangan:** Kenaikan bahan bakar kapal dan angkutan darat langsung mengangkat biaya distribusi pangan global.
2. **Anggaran Subsidi Negara:** Negara yang menyubsidi harga BBM ritel—termasuk Indonesia melalui asumsi **ICP (Indonesian Crude Price)**—menghadapi pelebaran belanja subsidi bila harga minyak bertahan tinggi.
3. **Ekspektasi Inflasi & Suku Bunga:** Harga energi yang tinggi memperlambat penurunan inflasi di AS dan Eropa, sehingga **Federal Reserve** dan **ECB** cenderung menahan suku bunga riil lebih lama.

## Dampak Nilai Tukar dan Arus Modal

Ketika suku bunga negara maju bertahan tinggi, modal jangka pendek cenderung mengarah ke aset berdenominasi dolar AS. Akibatnya, bank sentral negara berkembang menghadapi dilema klasik: menaikkan suku bunga untuk menjaga mata uang atau menahannya demi menjaga pertumbuhan kredit domestik.
                """.trimIndent(),
                bodyMarkdownEn = """
## How Energy Prices Transmit Into Real Activity

When **Brent crude** holds above **\$90/bbl** (\$90.80 on 24 December 2026, up +0.87% from \$90.02), effects travel through three channels:

1. **Freight & Food Costs:** Higher maritime and trucking fuel costs lift global food distribution prices.
2. **Sovereign Subsidy Budgets:** Countries cushioning retail fuel—including Indonesia via its **ICP** budget benchmark—face wider fiscal outlays when crude remains elevated.
3. **Central-Bank Patience:** Sticky energy inflation slows disinflation in the US and Europe, keeping **Federal Reserve** and **ECB** real rates higher for longer.

## Currency & Capital-Flow Trade-Offs

Higher developed-market yields draw capital toward USD assets, forcing emerging-market central banks to balance currency defense against domestic credit growth.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.STATISTICAL_DATA,
                        "Kontrak minyak mentah ICE Brent tercatat di \$90,80/barel (24 Des 2026), naik +\$0,78 (+0,87%) dari \$90,02 (18 Des 2026).",
                        "ICE Brent crude settled at \$90.80/bbl (24 Dec 2026), rising +\$0.78 (+0.87%) from \$90.02 (18 Dec 2026).",
                        "ICE Settlement · Verified Snapshot"
                    ),
                    EvidencePoint(
                        EpistemicClass.STATISTICAL_DATA,
                        if (liveFxSeries != null) "Kurs referensi harian resmi ECB menempatkan 1 USD di Rp ${liveFxSeries.currentValueDisplay} (${liveFxSeries.publicationDate})."
                        else "Seri inflasi dan nilai tukar tersinkronisasi langsung dari World Bank v2 dan Frankfurter ECB saat koneksi aktif.",
                        if (liveFxSeries != null) "Official ECB daily reference rate places 1 USD at Rp ${liveFxSeries.currentValueDisplay} (${liveFxSeries.publicationDate})."
                        else "Inflation and FX series sync directly from World Bank v2 and Frankfurter ECB when online.",
                        "ECB Frankfurter / World Bank v2"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Tekanan harga energi dan suku bunga global secara bersamaan menjadi ujian paling berat bagi negara berkembang pengimpor minyak neto.",
                        "Simultaneous energy price pressure and elevated global interest rates represent the sharpest stress test for net oil-importing emerging economies.",
                        "Sintesis Makroekonomi Raily"
                    )
                ),
                whatToWatchNextId = "Pantau rilis World Economic Outlook IMF, keputusan FOMC Federal Reserve, serta pergerakan kurs referensi ECB USD/IDR.",
                whatToWatchNextEn = "Watch IMF World Economic Outlook updates, Federal Reserve FOMC rulings, and daily ECB USD/IDR movements.",
                readMinutes = 4,
                isDemonstration = true,
                linkedQuestionId = 2,
                visualization = EditorialVisualization(
                    titleId = if (liveFxSeries != null) "Kurs Referensi Harian USD / IDR (ECB)"
                    else if (liveCpiSeries != null) "Inflasi Tahunan Indonesia (World Bank CPI)"
                    else "Pergerakan Minyak Mentah Brent (ICE)",
                    titleEn = if (liveFxSeries != null) "Daily USD / IDR Reference Rate (ECB)"
                    else if (liveCpiSeries != null) "Indonesia Annual Inflation (World Bank CPI)"
                    else "Brent Crude Oil Settlement (ICE)",
                    unit = liveFxSeries?.unit ?: liveCpiSeries?.unit ?: "USD / bbl",
                    timePeriod = liveFxSeries?.referencePeriod ?: liveCpiSeries?.referencePeriod ?: "18 Des – 24 Des 2026",
                    sourceName = liveFxSeries?.source ?: liveCpiSeries?.source ?: "ICE Settlement",
                    dataDate = liveFxSeries?.publicationDate ?: liveCpiSeries?.publicationDate ?: "28 Des 2026",
                    measuresId = if (liveFxSeries != null) "Nilai tukar 1 dolar AS dalam rupiah berdasarkan kurs referensi harian Bank Sentral Eropa."
                    else "Perbandingan tingkat harga patokan makroekonomi dari sumber data publik resmi.",
                    measuresEn = if (liveFxSeries != null) "Indonesian rupiah per 1 US dollar from official European Central Bank daily reference rates."
                    else "Benchmark macroeconomic price series from official public datasets.",
                    captionId = liveFxSeries?.interpretation ?: liveCpiSeries?.interpretation ?: IndicatorCatalog.brentOilSeries.interpretation,
                    captionEn = liveFxSeries?.interpretation ?: liveCpiSeries?.interpretation ?: IndicatorCatalog.brentOilSeries.interpretation,
                    limitationsId = "Kurs referensi ECB ditetapkan sekali per hari kerja Eropa dan dapat berbeda tipis dari kurs spot JISDOR Bank Indonesia.",
                    limitationsEn = "ECB reference rates publish once per European business day and may differ marginally from Bank Indonesia's JISDOR spot close.",
                    isBarChart = false,
                    isDemonstration = false,
                    series = liveFxSeries ?: liveCpiSeries ?: IndicatorCatalog.brentOilSeries
                ),
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "World Economic Outlook & Global Data",
                        publisher = "International Monetary Fund (IMF)",
                        url = "https://www.imf.org/en/Publications/WEO",
                        category = SourceCategory.OFFICIAL_INSTITUTION,
                        perspectiveId = "Proyeksi pertumbuhan, inflasi, dan risiko utang global antar kawasan.",
                        perspectiveEn = "Cross-regional forecasts for global growth, inflation, and sovereign debt risks."
                    ),
                    AlternativeSourceLink(
                        title = "World Bank Open Data — Indonesia Indicators",
                        publisher = "World Bank",
                        url = "https://data.worldbank.org/country/indonesia",
                        category = SourceCategory.STATISTICAL_DB,
                        perspectiveId = "Akses langsung ke dataset mentah makroekonomi jangka panjang yang digunakan grafik Raily.",
                        perspectiveEn = "Direct access to long-run macroeconomic datasets underlying Raily's visualizations."
                    )
                )
            ),

            // =========================================================================
            // PERSONAL (6 COMPLETE INTELLECTUAL ARTICLES — EXCLUDING STUDENT COURSEWORK)
            // =========================================================================

            // 7. BOOK DISCOVERY
            EditorialArticle(
                id = "demo_per_book_scott",
                environment = BriefingEnvironment.PERSONAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "BUKU & PENERBITAN INTELEKTUAL",
                pillarEn = "BOOKS & INTELLECTUAL PUBLISHING",
                institutionBadge = "James C. Scott · Yale University Press (1998)",
                accentKey = "ochre",
                headlineId = "Seeing Like a State: Mengapa Proyek Negara yang Terlalu Rapi Sering Gagal di Lapangan",
                headlineEn = "Seeing Like a State: Why Ambitious Top-Down State Schemes Frequently Fail in Practice",
                subheadlineId = "Membedah konsep 'legibility' versus pengetahuan praktis lokal (mētis) karya ilmuwan politik James C. Scott.",
                subheadlineEn = "Examining political scientist James C. Scott's landmark contrast between administrative legibility and local practical knowledge (mētis).",
                leadSummaryId = "Buku ini tidak dipilih karena daftar terlaris, melainkan karena argumennya mengubah cara kita melihat pajak, tata kota, kehutanan modern, hingga metrik algoritma masa kini. Scott menyelidiki pertanyaan sentral: mengapa skema perbaikan sosial berskala besar yang dirancang dengan niat baik dan ilmu modern sering berakhir gagal?",
                leadSummaryEn = "Selected for intellectual durability rather than bestseller rank, James C. Scott's inquiry investigates a timeless question: why do well-intentioned, scientifically engineered state projects so frequently fail?",
                bodyMarkdownId = """
## Pertanyaan Sentral & Argumen Utama

James C. Scott berargumen bahwa negara modern membutuhkan **legibility** (*keterbacaan*): dunia yang kompleks—hutan beragam spesies, nama keluarga lokal, sistem tanah adat, dan tata kota organik—harus disederhanakan menjadi peta standar, kotak administratif, dan angka statistik agar bisa dipajaki dan dikelola dari pusat.

Masalah muncul ketika penyederhanaan itu berpadu dengan **ideologi high-modernism** (keyakinan mutlak pada rekayasa teknokratis), **negara otoriter**, dan **masyarakat sipil yang tak mampu menolak**. Dalam kondisi itu, perencanaan pusat memusnahkan **mētis**—pengetahuan praktis lokal yang hanya lahir dari pengalaman langsung menghadapi lingkungan setempat.

## Bukti Historis yang Digunakan

Scott menyusun studi kasus lintas abad: monokultur kehutanan Prusia abad ke-18 yang awalnya menaikkan hasil kayu lalu menghancurkan ekosistem tanah pada generasi kedua; perencanaan kota Brasilia yang serba geometris namun mematikan kehidupan jalanan organik; serta kolektivisasi pertanian Soviet dan desa terencana di Tanzania.

## Kritik Penting & Interpretasi Tandingan

Para pengkritik—termasuk sejarawan ekonomi dan pakar kesehatan publik—menekankan bahwa tidak semua proyek *legibility* negara gagal. Sistem vaksinasi nasional, standar sanitasi kota, pendaftaran hak tanah yang adil, serta jaring pengaman sosial justru mustahil berjalan tanpa kapasitas administratif negara yang rapi. Kontribusi terbesar Scott bukan menolak negara, melainkan menunjukkan batas kesombongan teknokratis ketika mengabaikan umpan balik lokal.
                """.trimIndent(),
                bodyMarkdownEn = """
## Central Question & Core Argument

James C. Scott argues that modern states depend on **legibility**: simplifying complex local realities—diverse forests, vernacular land tenure, organic cities—into standardized grids so central bureaus can tax, conscript, and plan.

Failure strikes when administrative simplification merges with **high-modernist ideology**, **authoritarian state power**, and a **prostrate civil society**—erasing **mētis** (situated practical knowledge born of local adaptation).

## Empirical & Historical Evidence

Scott traces 18th-century Prussian scientific forestry (where single-species timber grids boosted initial yields before causing ecological collapse), high-modernist urban planning in Brasília, Soviet collectivization, and Tanzanian villagization.

## Major Criticisms & Counter-Interpretations

Economic historians and public-health scholars counter that state legibility also enabled mass vaccination, municipal sanitation, reliable property registries, and modern welfare systems. Scott's enduring lesson is not anti-state dogma, but epistemic humility toward local feedback.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Seeing Like a State ditulis oleh James C. Scott (Yale University) dan diterbitkan oleh Yale University Press pada 1998.",
                        "Seeing Like a State was authored by James C. Scott and published by Yale University Press in 1998.",
                        "Yale University Press · Katalog Resmi"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Kritikus menilai buku ini terlalu menekankan kegagalan perencanaan pusat dan kurang memberi porsi pada keberhasilan kapasitas negara modern di bidang kesehatan dan infrastruktur.",
                        "Critics note the book emphasizes top-down planning failures while under-weighting successful state-led public health and infrastructure projects.",
                        "Diskursus Akademis Ilmu Politik & Sejarah Ekonomi"
                    )
                ),
                whatToWatchNextId = "Bandingkan konsep legibility Scott dengan perdebatan tata kelola data digital, perpajakan modern, dan reformasi agraria di Asia Tenggara.",
                whatToWatchNextEn = "Compare Scott's legibility lens with modern debates on digital public infrastructure, tax administration, and Southeast Asian land reform.",
                readMinutes = 5,
                isDemonstration = true,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Seeing Like a State — Official Publisher Page",
                        publisher = "Yale University Press",
                        url = "https://yalebooks.yale.edu/book/9780300078152/seeing-like-a-state/",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Informasi bibliografi resmi, daftar isi, dan ulasan penerbit akademik asli.",
                        perspectiveEn = "Official bibliographic metadata, table of contents, and academic publisher reviews."
                    ),
                    AlternativeSourceLink(
                        title = "Open Library Bibliographic Record",
                        publisher = "Internet Archive Open Library",
                        url = "https://openlibrary.org/search?q=Seeing+Like+a+State+James+C+Scott",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Edisi, tahun cetak, dan katalog perpustakaan terbuka lintas negara.",
                        perspectiveEn = "Open bibliographic catalog covering editions, translations, and library holdings."
                    )
                )
            ),

            // 8. CHARTS & DATA JOURNALISM
            EditorialArticle(
                id = "demo_per_chart_owid",
                environment = BriefingEnvironment.PERSONAL,
                cadence = CadenceFilter.MONTHLY,
                pillarId = "GRAFIK & JURNALISME DATA",
                pillarEn = "CHARTS & DATA JOURNALISM",
                institutionBadge = "Visualisasi Data Raily · Kementerian Keuangan & World Bank",
                accentKey = "teal",
                headlineId = "Apa yang Sebenarnya Diukur Rasio Utang terhadap PDB—dan Apa yang Disembunyikannya?",
                headlineEn = "What Debt-to-GDP Actually Measures—and What the Headline Ratio Conceals",
                subheadlineId = "Membedah anatomi indikator fiskal paling sering dikutip di media menggunakan data utang pemerintah Indonesia dan perbandingan definisi internasional.",
                subheadlineEn = "Dissecting the most frequently cited fiscal ratio using verified Indonesian central-government debt data and international accounting scope differences.",
                leadSummaryId = "Grafik ekonomi yang baik tidak berhenti pada garis yang naik atau turun. Memahami rasio utang terhadap PDB menuntut kita memeriksa pembilang (utang pemerintah pusat vs pemerintah umum termasuk BUMN/daerah), penyebut (PDB nominal), serta mata uang penerbitannya.",
                leadSummaryEn = "Serious data journalism explains what a chart actually measures. Reading debt-to-GDP requires checking numerator scope (central vs general government), denominator (nominal GDP), and currency denomination.",
                bodyMarkdownId = """
## Anatomi Variabel yang Diukur

Rasio **Utang terhadap PDB** membandingkan *stok* kewajiban utang pemerintah pada satu titik tanggal tertentu dengan *aliran* nilai tambah ekonomi selama satu tahun penuh (PDB nominal).

Dua jebakan perbandingan lintas negara yang paling sering terjadi di media:

- **Cakupan Pemerintahan:** Angka 40,30% Indonesia merujuk pada *central government debt* (utang pemerintah pusat), sedangkan data IMF/OECD untuk banyak negara Eropa atau Jepang memakai *general government gross debt* (mencakup utang daerah dan dana jaminan sosial).
- **Utang Kontinjensi BUMN:** Penjaminan pemerintah atas utang BUMN infrastruktur tidak selalu masuk ke angka utang langsung, meski tetap merupakan risiko fiskal.

## Cara Membaca Grafik di Bawah

Grafik Raily di bawah menampilkan perbandingan dua titik terverifikasi utang pemerintah pusat Indonesia (Juni vs September 2026) relatif terhadap batas hukum 60% PDB, lengkap dengan keterbatasan cakupan datanya.
                """.trimIndent(),
                bodyMarkdownEn = """
## Anatomy of the Metric

**Debt-to-GDP** divides a *stock* (outstanding public debt on a specific date) by a *flow* (annual nominal GDP).

Two cross-country pitfalls recur in mainstream charts:

- **Institutional Scope:** Indonesia's 40.30% figure covers *central government debt*, whereas IMF/OECD tables for Europe or Japan report *general government gross debt* including subnational and social-security funds.
- **Contingent SOE Liabilities:** Sovereign guarantees on state-owned enterprise debt carry fiscal risk even when excluded from headline central-government stock.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.STATISTICAL_DATA,
                        "Utang pemerintah pusat Indonesia tercatat 41,26% PDB (Juni 2026) dan 40,30% PDB (September 2026).",
                        "Indonesian central government debt stood at 41.26% of GDP (June 2026) and 40.30% of GDP (September 2026).",
                        "Kementerian Keuangan RI · Snapshot Terverifikasi"
                    ),
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Perbandingan langsung rasio utang antar negara bisa menyesatkan bila tidak menyamakan definisi central government vs general government.",
                        "Direct cross-country debt comparisons mislead unless central-government vs general-government scope is aligned.",
                        "IMF Government Finance Statistics Manual"
                    )
                ),
                whatToWatchNextId = "Selalu cek catatan kaki cakupan (central vs general government) dan porsi utang berdenominasi valuta asing sebelum membandingkan grafik utang antar negara.",
                whatToWatchNextEn = "Always inspect footnotes on scope (central vs general government) and FX-denominated share before comparing international debt charts.",
                readMinutes = 4,
                isDemonstration = true,
                linkedQuestionId = 41,
                visualization = EditorialVisualization(
                    titleId = "Rasio Utang Pemerintah Pusat terhadap PDB Indonesia",
                    titleEn = "Indonesia Central Government Debt-to-GDP Ratio",
                    unit = "% of GDP",
                    timePeriod = "Jun 2026 – Sep 2026",
                    sourceName = "Kementerian Keuangan RI (Terverifikasi)",
                    dataDate = "Diperiksa 28 Des 2026",
                    measuresId = "Stok utang pemerintah pusat dibagi PDB nominal tahunan (batas hukum UU Keuangan Negara: 60%).",
                    measuresEn = "Central government debt stock divided by trailing annual nominal GDP (statutory cap: 60%).",
                    captionId = "Rasio turun 0,96 poin persentase dari 41,26% menjadi 40,30%, masih hampir 20 poin di bawah batas hukum 60%.",
                    captionEn = "Ratio eased 0.96 percentage points from 41.26% to 40.30%, nearly 20 pp below the 60% statutory ceiling.",
                    limitationsId = "Hanya mencakup utang pemerintah pusat; tidak memasukkan kewajiban non-dijamin BUMN maupun pemda.",
                    limitationsEn = "Covers central government only; excludes non-guaranteed SOE and subnational obligations.",
                    isBarChart = true,
                    isDemonstration = false,
                    series = IndicatorCatalog.debtToGdpSeries
                ),
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Our World in Data — Government Spending & Public Debt",
                        publisher = "Our World in Data (Oxford)",
                        url = "https://ourworldindata.org/government-spending",
                        category = SourceCategory.STATISTICAL_DB,
                        perspectiveId = "Visualisasi data publik historis jangka panjang dengan dokumentasi metodologi dan sumber terbuka.",
                        perspectiveEn = "Long-run public historical data visualizations with open methodological documentation."
                    ),
                    AlternativeSourceLink(
                        title = "IMF Global Debt Database",
                        publisher = "International Monetary Fund",
                        url = "https://www.imf.org/external/datamapper/datasets/GDD",
                        category = SourceCategory.STATISTICAL_DB,
                        perspectiveId = "Memisahkan utang publik, rumah tangga, dan korporasi non-keuangan secara terstandar lintas negara.",
                        perspectiveEn = "Separates public, household, and non-financial corporate debt on a harmonized cross-country basis."
                    )
                )
            ),

            // 9. POLITICAL ECONOMY & INSTITUTIONAL HISTORY (VOC & CORPORATE EVOLUTION)
            EditorialArticle(
                id = "demo_per_history_voc",
                environment = BriefingEnvironment.PERSONAL,
                cadence = CadenceFilter.MONTHLY,
                pillarId = "SEJARAH & EKONOMI POLITIK",
                pillarEn = "HISTORY & POLITICAL ECONOMY",
                institutionBadge = "Sejarah Institusi · Korporasi & Kolonialisme",
                accentKey = "navy",
                headlineId = "VOC (1602) dan Lahirnya Modal Permanen: Bagaimana Perusahaan Dagang Menciptakan Korporasi Modern sekaligus Mesin Kolonial",
                headlineEn = "The Dutch East India Company (1602): How Permanent Joint-Stock Capital Forged Both Modern Corporations and Colonial Rule",
                subheadlineId = "Menelusuri inovasi kelembagaan di balik piagam Vereenigde Oostindische Compagnie—dan paradoks antara pasar modal terbuka dengan monopoli bersenjata.",
                subheadlineEn = "Tracing the institutional innovations behind the VOC charter—and the paradox uniting liquid share markets with armed sovereign monopoly.",
                leadSummaryId = "Sebelum 1602, ekspedisi dagang Eropa dibiayai per pelayaran lalu dibubarkan setelah kapal pulang. Vereenigde Oostindische Compagnie (VOC) mengubah sejarah keuangan dengan mengunci modal secara permanen, memicu lahirnya bursa saham sekunder pertama di Amsterdam, sekaligus memegang hak negara seperti mencetak uang dan menyatakan perang di Nusantara.",
                leadSummaryEn = "Before 1602, European trading ventures liquidated capital after each voyage. The VOC revolutionized finance by locking in permanent capital—birthing Amsterdam's secondary stock market—while wielding sovereign powers to mint coin and wage war across the Indonesian archipelago.",
                bodyMarkdownId = """
## Inovasi Institusional: Modal Terkunci dan Pasar Sekunder

Ketika **States-General** Republik Belanda menyatukan perusahaan-perusahaan dagang pesaing ke dalam **VOC** pada 1602, piagamnya memuat terobosan krusial: pemegang saham tidak bisa menarik kembali modalnya dari kas perusahaan, melainkan harus menjual sahamnya kepada investor lain.

Keputusan administratif itu melahirkan **Bursa Efek Amsterdam**—pasar sekunder likuid yang memungkinkan proyek padat modal berjangka panjang (kapal, benteng, dan jaringan dagang Asia) dibiayai secara berkelanjutan tanpa takut penarikan dana mendadak (*capital lock-in*).

## Sisi Gelap Piagam Kedaulatan

Di saat yang sama, VOC bukan perusahaan pasar bebas. Piagamnya memberi hak monopoli perdagangan rempah di timur Tanjung Harapan, wewenang menandatangani perjanjian diplomatik, membangun benteng, dan menggunakan kekuatan militer—yang berujung pada monopoli paksa di Maluku dan penaklukan teritorial di Jawa.

## Mengapa VOC Akhirnya Bangkrut (1799)?

Sejarawan ekonomi menyoroti tiga masalah tata kelola klasik yang tetap relevan bagi korporasi dan BUMN modern: **biaya agensi** (pejabat lapangan berdagang untuk keuntungan pribadi), **pembagian dividen melebihi laba riil** yang dibiayai utang jangka pendek, serta beban biaya militer kolonial yang melampaui margin dagang. Ketika VOC dibubarkan pada 1799, seluruh aset dan utangnya diambil alih negara Belanda—mengubah kolonialisme korporasi menjadi negara kolonial langsung.
                """.trimIndent(),
                bodyMarkdownEn = """
## Permanent Capital and the Birth of Secondary Markets

When the Dutch **States-General** chartered the **VOC** in 1602, investors were prohibited from withdrawing their capital directly from the firm; liquidity had to come from selling shares to third parties—creating the **Amsterdam Stock Exchange**. That *capital lock-in* enabled multi-decade maritime and fortress investments impossible under single-voyage partnerships.

## Sovereign Charter Power

Yet the VOC was no free-market actor. Its charter granted monopoly spice rights, treaty-making authority, coinage, and military force—transforming a financial innovation into an instrument of coercion across Maluku and Java.

## Governance Failure and Bankruptcy (1799)

Economic historians trace the VOC's collapse to enduring governance pathologies: severe principal-agent corruption among overseas officials, debt-financed dividends exceeding real earnings, and ballooning military overhead. Upon dissolution in 1799, the Dutch state absorbed its debts and territories directly.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "VOC didirikan melalui piagam States-General Belanda pada 20 Maret 1602 dan secara resmi dibubarkan pada 31 Desember 1799.",
                        "The VOC was chartered by the Dutch States-General on 20 March 1602 and formally dissolved on 31 December 1799.",
                        "Nationaal Archief Belanda / Sejarah Ekonomi"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Sejarawan ekonomi memperdebatkan seberapa besar inovasi pasar saham VOC dibandingkan praktik perdagangan sebelumnya di Italia Utara, namun sepakat soal pentingnya 'capital lock-in'.",
                        "Economic historians debate how much VOC equity innovations built on earlier Italian practices, while agreeing on the transformative impact of capital lock-in.",
                        "Gelderblom, de Jong & Jonker (Journal of Economic History)"
                    )
                ),
                whatToWatchNextId = "Bandingkan masalah biaya agensi VOC dengan perdebatan tata kelola BUMN modern, holding investasi negara, dan regulasi korporasi multinasional.",
                whatToWatchNextEn = "Compare VOC principal-agent problems with modern governance debates around state-owned enterprises and sovereign wealth holdings.",
                readMinutes = 5,
                isDemonstration = true,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "VOC Archives — Memory of the World Register",
                        publisher = "UNESCO / Nationaal Archief",
                        url = "https://www.nationaalarchief.nl/en",
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Arsip primer korespondensi, pembukuan, dan catatan administrasi VOC abad ke-17 hingga ke-18.",
                        perspectiveEn = "Primary archival holdings of 17th–18th century VOC correspondence, ledgers, and administrative records."
                    ),
                    AlternativeSourceLink(
                        title = "A History of Modern Indonesia since c.1200",
                        publisher = "M.C. Ricklefs (Referensi Sejarah Nusantara)",
                        url = "https://openlibrary.org/search?q=A+History+of+Modern+Indonesia+Ricklefs",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Perspektif sejarah Nusantara mengenai dampak sosial-politik intervensi VOC terhadap kerajaan lokal.",
                        perspectiveEn = "Archipelago-centered historical perspective on how VOC intervention reshaped Javanese and Maluku polities."
                    )
                )
            ),

            // 10. TECHNOLOGY, AI & INDUSTRIAL TRANSFORMATION
            EditorialArticle(
                id = "demo_per_tech_semis",
                environment = BriefingEnvironment.PERSONAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "TEKNOLOGI, AI & INDUSTRI",
                pillarEn = "TECH, AI & INDUSTRIAL POLICY",
                institutionBadge = "Ekonomi Politik Semikonduktor & Infrastruktur AI",
                accentKey = "plum",
                headlineId = "Di Balik Hype AI: Siapa yang Sebenarnya Menguasai Hambatan Kritis Semikonduktor dan Pusat Data?",
                headlineEn = "Beyond AI Product Hype: Who Actually Controls Semiconductor Bottlenecks and Data-Center Economics?",
                subheadlineId = "Memetakan rantai nilai dari mesin litografi EUV, foundry fabrikasi, hingga pasokan listrik jaringan untuk pusat data skala raksasa.",
                subheadlineEn = "Mapping value capture across EUV lithography, leading-edge foundries, cloud hyperscalers, and electrical grid constraints.",
                leadSummaryId = "Berita teknologi kerap terjebak pada peluncuran fitur chatbot mingguan. Secara ekonomi industri, kekuatan jangka panjang kecerdasan buatan justru terkonsentrasi pada sedikit simpul infrastruktur fisik yang sangat mahal, lambat ditiru, dan sarat geopolitik.",
                leadSummaryEn = "Tech coverage obsesses over weekly chatbot demos. Industrially, durable AI leverage concentrates in a handful of capital-intensive physical bottlenecks that are slow to replicate and deeply geopolitical.",
                bodyMarkdownId = """
## Mengapa Struktur Industri Lebih Penting daripada Demo Produk

Model AI generatif mudah disalin atau didekati performanya dalam hitungan bulan. Sebaliknya, lapisan fisik di bawahnya memiliki **hambatan masuk (barriers to entry)** yang ekstrem:

1. **Litografi Optik (EUV):** Pembuatan chip tercanggih bergantung pada mesin *Extreme Ultraviolet (EUV)* yang dipasok secara tunggal oleh ekosistem presisi Eropa (ASML beserta pemasok lensa dan lasernya).
2. **Foundry Fabrikasi Terdepan:** Kapasitas pencetakan chip AI kelas atas sangat terkonsentrasi di sedikit fasilitas *foundry* (terutama TSMC di Taiwan), dengan kebutuhan belanja modal puluhan miliar dolar per pabrik.
3. **Listrik & Pendinginan Pusat Data:** Di banyak wilayah AS dan Asia, hambatan ekspansi pusat data AI kini bukan lagi sekadar pasokan GPU, melainkan izin sambungan gardu listrik, turbin gas/energi bersih, serta ketersediaan air pendingin.

## Ekonomi Insentif dan Kebijakan Industri

Besarnya belanja modal (*CapEx*) membuat penyedia *cloud hyperscaler* memiliki insentif kuat untuk mengunci pelanggan melalui ekosistem perangkat lunak sekaligus mendesain chip internal (*custom ASIC*). Sementara itu, pemerintah AS, Uni Eropa, Jepang, dan Tiongkok berlomba menyubsidi pabrik domestik—mengubah industri semikonduktor dari efisiensi pasar global menjadi instrumen keamanan nasional.
                """.trimIndent(),
                bodyMarkdownEn = """
## Industrial Structure Over Weekly Demos

Model weights commoditize rapidly. By contrast, physical AI infrastructure exhibits extreme **barriers to entry**:

1. **EUV Lithography:** Cutting-edge logic manufacturing relies on *Extreme Ultraviolet* machines anchored in a specialized European optical-engineering monopoly.
2. **Leading-Edge Foundries:** Advanced fabrication remains heavily concentrated in a few multi-billion-dollar fabs, primarily led by TSMC.
3. **Power & Grid Interconnects:** Across US and Asian data-center hubs, electrical grid queues and baseload power increasingly bind expansion tighter than silicon supply itself.

## Incentives & Industrial Policy

Massive capital expenditure pushes cloud hyperscalers toward vertical integration (custom ASIC silicon + software lock-in), while sovereign subsidies in the US, EU, Japan, and China reshape global semiconductor trade around national security.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Pabrik fabrikasi semikonduktor mutakhir membutuhkan belanja modal puluhan miliar dolar dan bergantung pada rantai pasok lintas negara (AS, Belanda, Jepang, Taiwan, Korea Selatan).",
                        "Leading-edge semiconductor fabs require tens of billions in capital expenditure and rely on a tightly interdependent cross-border supply chain.",
                        "OECD / Semiconductor Industry Analysis"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Pengembalian investasi infrastruktur AI bergantung pada apakah adopsi korporasi mampu menghasilkan kenaikan produktivitas riil di luar sektor teknologi.",
                        "Returns on hyperscale AI infrastructure ultimately hinge on whether non-tech enterprises achieve measurable productivity gains.",
                        "Analisis Ekonomi Industri Raily (Demonstrasi)"
                    )
                ),
                whatToWatchNextId = "Pantau belanja modal (CapEx) pusat data kuartalan perusahaan cloud, regulasi kontrol ekspor chip, serta investasi kapasitas listrik data center di ASEAN termasuk Batam & Johor.",
                whatToWatchNextEn = "Watch cloud hyperscaler CapEx trends, export-control rules, and regional data-center power buildouts across ASEAN (Batam & Johor).",
                readMinutes = 4,
                isDemonstration = true,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "OECD — Semiconductor Value Chains & Industrial Policy",
                        publisher = "OECD",
                        url = "https://www.oecd.org/en/topics/semiconductors.html",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Riset ekonomi mengenai konsentrasi rantai nilai semikonduktor dan efektivitas subsidi industri.",
                        perspectiveEn = "Economic research on semiconductor value-chain concentration and industrial subsidy trade-offs."
                    ),
                    AlternativeSourceLink(
                        title = "IEA — Electricity & Data Centres Analysis",
                        publisher = "International Energy Agency (IEA)",
                        url = "https://www.iea.org/energy-system/buildings/data-centres-and-data-transmission-networks",
                        category = SourceCategory.STATISTICAL_DB,
                        perspectiveId = "Data terukur proyeksi konsumsi listrik pusat data AI terhadap jaringan energi global.",
                        perspectiveEn = "Empirical projections of AI data-center electricity demand on national power grids."
                    )
                )
            ),

            // 11. FILM, GAMES, COMICS & CULTURAL ANALYSIS (DOCTOR DOOM)
            EditorialArticle(
                id = "demo_per_culture_doom",
                environment = BriefingEnvironment.PERSONAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "BUDAYA, KOMIK & FILSAFAT POLITIK",
                pillarEn = "CULTURE, COMICS & POLITICAL PHILOSOPHY",
                institutionBadge = "Analisis Budaya · Kedaulatan & Fiksi",
                accentKey = "red",
                headlineId = "Doctor Doom dan Paradoks Legitimasi Otoritarianisme: Membedah Negara Fiktif Latveria",
                headlineEn = "Doctor Doom and the Paradox of Authoritarian Legitimacy: Dissecting the Fictional State of Latveria",
                subheadlineId = "Mengapa figur antagonis komik klasik ciptaan Stan Lee dan Jack Kirby (1962) terus menjadi cermin perdebatan klasik antara ketertiban teknokratis dan kebebasan politik.",
                subheadlineEn = "Why Stan Lee and Jack Kirby's 1962 creation remains a revealing cultural mirror for classical debates between technocratic order and political liberty.",
                leadSummaryId = "Berbeda dari penjahat fiksi biasa yang sekadar mengejar kekacauan, Victor von Doom adalah kepala negara berdaulat. Selama lebih dari enam dekade sejarah komik, penulis berulang kali menggunakan Latveria untuk menguji argumen filosofis Hobbesian: apakah keamanan dan kemakmuran materi cukup untuk membenarkan kekuasaan absolut?",
                leadSummaryEn = "Unlike conventional villains pursuing chaos, Victor von Doom governs a sovereign nation. Across six decades of comics history, writers have used Latveria to probe a classic Hobbesian tension: do material security and order justify absolute rule?",
                bodyMarkdownId = """
## Kedaulatan Fiktif dan Tradisi Filsafat Politik

Sejak debutnya di *Fantastic Four #5* (1962), **Doctor Doom** berdiri di persimpangan unik: seorang ilmuwan sekaligus penguasa monarki absolut negara Eropa Timur fiktif, **Latveria**. Dalam tradisi filsafat politik Barat, sosok Doom mencerminkan perpaduan ekstrem antara *Leviathan* Thomas Hobbes (penguasa tunggal yang menjamin keamanan dari kekacauan) dan figur *philosopher-king* Plato yang tergelincir menjadi kesombongan mutlak (*hubris*).

## Evolusi Interpretasi Lintas Era Sejarah

Cara penulis komik menggambarkan Latveria selalu merefleksikan kecemasan politik zamannya:

- **Era Perang Dingin (1960-an–1970-an):** Latveria digambarkan menyerupai negara blok Timur yang tertutup, dengan keamanan dijaga robot (*Doombots*) dan kontrol informasi total.
- **Era Pasca-Perang Dingin & Modern (1990-an–2000-an):** Penulis mulai menyajikan kontras yang lebih rumit—menunjukkan warga Latveria yang memiliki kesehatan gratis, bebas kemiskinan ekstrem, dan aman dari konflik etnis, namun membayar harga mahal berupa hilangnya hak oposisi, kebebasan pers, dan supremasi hukum di luar kehendak sang penguasa.

## Ekonomi Media di Balik Karakter Ikonik

Di luar filsafat politik, umur panjang karakter seperti Doom juga menunjukkan ekonomi kepemilikan hak kekayaan intelektual (*IP franchise*). Perusahaan media modern bergantung pada arsip karakter lintas dekade karena biaya membangun mitologi baru dari nol jauh lebih tinggi—sementara karakter yang sarat konflik ideologis lebih lentur diadaptasi ke berbagai medium dari komik hingga film layar lebar.
                """.trimIndent(),
                bodyMarkdownEn = """
## Fictional Sovereignty and Political Philosophy

Since debuting in *Fantastic Four #5* (1962), **Doctor Doom** has occupied an unusual space: scientist-monarch of the fictional Eastern European state of **Latveria**. Politically, Doom embodies a radical fusion of Thomas Hobbes's *Leviathan* and Plato's philosopher-king corrupted by absolute hubris.

## Shifting Interpretations Across Eras

How writers depict Latveria mirrors contemporary political anxieties—from Cold War surveillance states in the 1960s to modern depictions highlighting the uncomfortable trade-off between welfare/order and the total absence of constitutional restraint or political opposition.

## Media Economics Behind Enduring Mythologies

Beyond political theory, Doom's longevity illustrates modern franchise IP economics: vertically integrated entertainment studios lean heavily on ideologically rich legacy characters capable of sustaining decades of cross-medium reinterpretation.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Karakter Doctor Doom diciptakan oleh Stan Lee dan Jack Kirby dan pertama kali muncul dalam Fantastic Four #5 terbitan Juli 1962.",
                        "Doctor Doom was created by Stan Lee and Jack Kirby, debuting in Fantastic Four #5 (July 1962).",
                        "Sejarah Penerbitan Komik AS (1962)"
                    ),
                    EvidencePoint(
                        EpistemicClass.INTERPRETATION,
                        "Pembacaan Latveria sebagai eksperimen pemikiran Hobbesian merupakan analisis kultural-filosofis atas evolusi naratif karakter lintas era.",
                        "Reading Latveria as a Hobbesian thought experiment is a cultural-philosophical interpretation of multi-era narrative evolution.",
                        "Esai Analisis Budaya Raily (Demonstrasi)"
                    )
                ),
                whatToWatchNextId = "Perhatikan bagaimana narasi legitimasi negara, hukum internasional, dan kekuasaan korporasi direpresentasikan dalam adaptasi film dan game modern.",
                whatToWatchNextEn = "Observe how state legitimacy, international law, and corporate power are framed across modern film and video-game adaptations.",
                readMinutes = 4,
                isDemonstration = true,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Stanford Encyclopedia of Philosophy — Hobbes's Moral and Political Philosophy",
                        publisher = "Stanford University",
                        url = "https://plato.stanford.edu/entries/hobbes-moral/",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Rujukan filsafat primer tentang argumen kedaulatan absolut dan kontrak sosial yang menjadi latar esai ini.",
                        perspectiveEn = "Primary philosophical reference on absolute sovereignty and social-contract theory underlying this essay."
                    ),
                    AlternativeSourceLink(
                        title = "Grand Comics Database — Fantastic Four #5 (1962)",
                        publisher = "Grand Comics Database",
                        url = "https://www.comics.org/",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Basis data arsip bibliografi sejarah penerbitan komik non-profit.",
                        perspectiveEn = "Non-profit bibliographic archive documenting historical comic-book publishing credits and dates."
                    )
                )
            ),

            // 12. UNEXPECTED INTELLECTUAL DISCOVERY (SERENDIPITY — SUBAK BALI)
            EditorialArticle(
                id = "demo_per_serendipity_subak",
                environment = BriefingEnvironment.PERSONAL,
                cadence = CadenceFilter.MONTHLY,
                pillarId = "TEMUAN TAK TERDUGA · SERENDIPITY",
                pillarEn = "UNEXPECTED DISCOVERY · SERENDIPITY",
                institutionBadge = "Antropologi Sistem · Bali & Princeton UP",
                accentKey = "emerald",
                headlineId = "Pura Air Subak Bali: Bagaimana Jaringan Petani Tanpa Otoritas Pusat Mengungguli Komputer Revolusi Hijau",
                headlineEn = "Bali's Subak Water Temples: How a 9th-Century Decentralized Farmer Network Outperformed Top-Down Green Revolution Schedules",
                subheadlineId = "Temuan lintas disiplin antropologi dan simulasi komputasi tentang tata kelola sumber daya bersama (commons governance) tanpa birokrasi pusat.",
                subheadlineEn = "A cross-disciplinary finding combining anthropology and systems modeling on self-organizing commons governance without a central planner.",
                leadSummaryId = "Sejak abad ke-9, petani padi di Bali mengelola kelangkaan air sekaligus mengendalikan hama wereng melalui jaringan pura air (Subak). Ketika program modernisasi pertanian 1970-an menggantinya dengan jadwal tanam serentak terpusat, panen justru anjlok akibat ledakan hama—membuktikan keunggulan matematis koordinasi terdesentralisasi.",
                leadSummaryEn = "Since the 9th century, Balinese rice farmers balanced water scarcity and pest suppression through temple-linked irrigation cooperatives (Subak). When 1970s modernization imposed top-down continuous planting, pest outbreaks devastated harvests—revealing the mathematical sophistication of decentralized coordination.",
                bodyMarkdownId = """
## Dilema Klasik: Air vs Hama

Setiap petani sawah berteras menghadapi dua risiko yang saling bertolak belakang:
- Jika semua petani di hulu dan hilir menanam pada waktu berbeda agar pasokan air cukup, **hama wereng dan tikus** tidak pernah mati karena selalu bisa berpindah ke petak sawah sebelahnya.
- Jika semua petani menanam serentak untuk memutus siklus hidup hama (*synchronized fallow*), **kekurangan air** mengancam petak di bagian hilir.

## Solusi Koperasi Pura Air

Melalui pertemuan berkala di jaringan pura air (**Subak**), kelompok petani bernegosiasi menyelaraskan jadwal buka-tutup pintu air dalam klaster-klaster sub-DAS. Antropolog **J. Stephen Lansing** bersama ilmuwan sistem kompleks **James Kremer** memodelkan seluruh daerah aliran sungai Bali secara matematis—dan menemukan bahwa jadwal tradisional Subak mendekati **titik optimal Pareto** antara pasokan air dan pengendalian hama alami.

## Pelajaran Lintas Disiplin

Temuan Subak menjadi salah satu bukti empiris paling kuat bagi teori **Elinor Ostrom** (Peraih Nobel Ekonomi 2009): sumber daya bersama (*common-pool resources*) tidak selalu harus diswastakan atau dikendalikan birokrasi pusat untuk mencegah *tragedy of the commons*—komunitas lokal mampu menciptakan institusi adaptif yang luar biasa tangguh.
                """.trimIndent(),
                bodyMarkdownEn = """
## The Dual Optimization Problem

Terraced rice farmers face opposing constraints: staggered planting conserves upstream-to-downstream water but lets pests migrate endlessly across neighboring fields; fully synchronized planting starves pests during fallow periods but strains peak irrigation supply.

## Mathematical Elegance of Subak Coordination

Anthropologist **J. Stephen Lansing** and systems ecologist **James Kremer** built ecological simulations of Balinese watersheds, demonstrating that bottom-up water-temple scheduling naturally converged near a **Pareto-optimal equilibrium** balancing water sharing and natural pest control—outperforming 1970s top-down schedules.

## Cross-Disciplinary Significance

Subak stands as landmark empirical support for **Elinor Ostrom's** Nobel-winning work on *common-pool resource governance*, showing that durable polycentric institutions can outperform rigid centralized planning.
                """.trimIndent(),
                evidencePoints = listOf(
                    EvidencePoint(
                        EpistemicClass.ACADEMIC_FINDING,
                        "Pemodelan ekologis J. Stephen Lansing (Priests and Programmers, Princeton University Press, 1991) menunjukkan jadwal jaringan Subak mengungguli penanaman serentak terpusat Revolusi Hijau dalam menekan hama sekaligus menjaga kecukupan air.",
                        "Ecological modeling by J. Stephen Lansing (Priests and Programmers, Princeton UP, 1991) showed Subak schedules outperformed top-down Green Revolution planting on joint water-and-pest efficiency.",
                        "Princeton University Press / Lansing & Kremer"
                    ),
                    EvidencePoint(
                        EpistemicClass.VERIFIED_FACT,
                        "Lanskap Budaya Provinsi Bali: Sistem Subak diakui sebagai Situs Warisan Dunia UNESCO pada tahun 2012.",
                        "The Cultural Landscape of Bali Province: the Subak System was inscribed as a UNESCO World Heritage Site in 2012.",
                        "UNESCO World Heritage Centre"
                    )
                ),
                whatToWatchNextId = "Lihat keterkaitan langsung antara kasus Subak Bali dengan konsep mētis James C. Scott pada artikel buku di edisi Personal ini.",
                whatToWatchNextEn = "Notice how Bali's Subak directly echoes James C. Scott's concept of mētis featured in this Personal edition's book essay.",
                readMinutes = 4,
                isDemonstration = true,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = "Cultural Landscape of Bali Province: the Subak System",
                        publisher = "UNESCO World Heritage Centre",
                        url = "https://whc.unesco.org/en/list/1194/",
                        category = SourceCategory.OFFICIAL_INSTITUTION,
                        perspectiveId = "Dokumentasi resmi sejarah, tata ruang, dan status pelestarian Subak Bali.",
                        perspectiveEn = "Official documentation of the historical architecture, watershed design, and preservation of Subak."
                    ),
                    AlternativeSourceLink(
                        title = "Priests and Programmers — J. Stephen Lansing",
                        publisher = "Princeton University Press",
                        url = "https://press.princeton.edu/",
                        category = SourceCategory.ACADEMIC,
                        perspectiveId = "Riset antropologi dan pemodelan sistem asli yang mendokumentasikan matematika irigasi Subak.",
                        perspectiveEn = "Foundational anthropology and systems-modeling research documenting Subak irrigation math."
                    )
                )
            )
        )
    }

    val curatedVideos: List<EditorialVideoBriefing> = listOf(
        EditorialVideoBriefing(
            id = "vid_fed_fomc",
            titleId = "Konferensi Pers Kebijakan Moneter Federal Reserve & Dampaknya bagi Suku Bunga Global",
            titleEn = "Federal Reserve Monetary Policy Press Briefing & Global Interest-Rate Signals",
            publisher = "Board of Governors of the Federal Reserve System",
            publishedDate = "Arsip Resmi Berkala · Edisi Demonstrasi",
            durationLabel = "Tautan Resmi · ~35 mnt",
            url = "https://www.federalreserve.gov/videos.htm",
            relevanceId = "Keputusan suku bunga dan kalimat Ketua The Fed dalam sesi tanya jawab sering menggerakkan imbal hasil obligasi global dan nilai tukar rupiah lebih kuat daripada siaran pers tertulisnya.",
            relevanceEn = "The Federal Reserve Chair's press Q&A routinely moves global bond yields and emerging-market currencies more sharply than the written statement alone.",
            explanationId = "Saat menonton konferensi pers FOMC, perhatikan tiga hal: (1) apakah inflasi jasa masih dianggap persisten, (2) penilaian atas pasar tenaga kerja AS, dan (3) perubahan proyeksi dot-plot suku bunga jangka menengah. Raily tidak menyematkan ulang secara ilegal; ketuk untuk menonton langsung di portal resmi Federal Reserve.",
            explanationEn = "When watching an FOMC briefing, listen for three institutional signals: (1) persistence of services inflation, (2) labor-market cooling assessment, and (3) shifts in the median dot-plot rate path. Opens directly on the official Federal Reserve portal.",
            transcriptNoteId = "Transkrip resmi PDF & teks pernyataan FOMC tersedia langsung di federalreserve.gov setelah konferensi pers.",
            transcriptNoteEn = "Official PDF transcripts and FOMC policy statements publish directly on federalreserve.gov.",
            isDemonstration = true
        ),
        EditorialVideoBriefing(
            id = "vid_cspan_congress",
            titleId = "Arsip Dengar Pendapat Komite Kongres AS (House & Senate Hearings)",
            titleEn = "US Congressional Committee Hearings Archive (House & Senate Oversight)",
            publisher = "C-SPAN · Public Affairs Archive",
            publishedDate = "Arsip Publik · Edisi Demonstrasi",
            durationLabel = "Tautan Resmi · Bervariasi",
            url = "https://www.c-span.org/congress/",
            relevanceId = "Menonton langsung kesaksian menteri, gubernur bank sentral, dan pimpinan industri di depan komite Kongres memberi konteks mendalam yang hilang dalam potongan klip media sosial.",
            relevanceEn = "Watching unedited testimony from cabinet officials, regulators, and economists before Congressional committees provides institutional context lost in social-media clips.",
            explanationId = "Gunakan arsip C-SPAN untuk memeriksa kesaksian penuh dan pertanyaan anggota komite Appropriations, Finance, dan Banking. Setiap video publik C-SPAN dilengkapi teks pencarian (*closed-caption transcript*) yang dapat diaudit.",
            explanationEn = "Use C-SPAN's public archive to inspect unedited hearings across Appropriations, Finance, and Banking committees, complete with searchable closed-caption transcripts.",
            transcriptNoteId = "Teks transkrip pencarian (closed-caption) tersedia langsung pada halaman pemutar C-SPAN.",
            transcriptNoteEn = "Searchable closed-caption transcripts are available directly on C-SPAN's player page.",
            isDemonstration = true
        )
    )

    /**
     * Geographic Diversity Tracker across all 4 US Census regions (Section 6).
     * Explicitly surfaces underrepresented states alongside high-coverage metros.
     */
    val usStatesCoverage: List<UsStateCoverageRecord> = listOf(
        // Northeast
        UsStateCoverageRecord("ME", "Maine", UsCensusRegion.NORTHEAST, 1, "Pajak properti lokal & pembiayaan sekolah", "Local property taxes & school funding", isUnderrepresented = true),
        UsStateCoverageRecord("VT", "Vermont", UsCensusRegion.NORTHEAST, 0, "Perumahan pedesaan & tata kelola kota kecil", "Rural housing & town-meeting budgets", isUnderrepresented = true),
        UsStateCoverageRecord("PA", "Pennsylvania", UsCensusRegion.NORTHEAST, 2, "Energi gas alam & manufaktur regional", "Natural gas energy & regional manufacturing", isUnderrepresented = false),
        UsStateCoverageRecord("NY", "New York", UsCensusRegion.NORTHEAST, 7, "Keuangan kota & otoritas transportasi MTA", "Municipal finance & transit authority", isUnderrepresented = false),
        // Midwest
        UsStateCoverageRecord("ND", "North Dakota", UsCensusRegion.MIDWEST, 0, "Dana abadi energi negara bagian & pertanian", "State sovereign energy fund & agriculture", isUnderrepresented = true),
        UsStateCoverageRecord("SD", "South Dakota", UsCensusRegion.MIDWEST, 0, "Regulasi perbankan trust & infrastruktur desa", "Trust banking statutes & rural infrastructure", isUnderrepresented = true),
        UsStateCoverageRecord("WI", "Wisconsin", UsCensusRegion.MIDWEST, 1, "Pembagian pajak negara bagian–kabupaten", "State-county shared revenue & manufacturing", isUnderrepresented = true),
        UsStateCoverageRecord("MI", "Michigan", UsCensusRegion.MIDWEST, 2, "Transisi industri otomotif & tenaga kerja", "Automotive industrial transition & labor", isUnderrepresented = false),
        // South
        UsStateCoverageRecord("LA", "Louisiana", UsCensusRegion.SOUTH, 0, "Infrastruktur pesisir, pelabuhan & fiskal energi", "Coastal infrastructure, ports & energy taxes", isUnderrepresented = true),
        UsStateCoverageRecord("MS", "Mississippi", UsCensusRegion.SOUTH, 0, "Reformasi literasi pendidikan & layanan kesehatan", "Education literacy reforms & rural healthcare", isUnderrepresented = true),
        UsStateCoverageRecord("WV", "West Virginia", UsCensusRegion.SOUTH, 0, "Transisi ekonomi pasca-batu bara & pensiun publik", "Post-coal transition & public pensions", isUnderrepresented = true),
        UsStateCoverageRecord("TX", "Texas", UsCensusRegion.SOUTH, 6, "Jaringan listrik ERCOT & pertumbuhan populasi", "ERCOT power grid & municipal growth", isUnderrepresented = false),
        // West
        UsStateCoverageRecord("MT", "Montana", UsCensusRegion.WEST, 0, "Tata kelola lahan publik & kenaikan pajak properti", "Public lands & property-tax pressures", isUnderrepresented = true),
        UsStateCoverageRecord("WY", "Wyoming", UsCensusRegion.WEST, 0, "Pendapatan mineral negara bagian & demografi", "Mineral severance revenues & demographics", isUnderrepresented = true),
        UsStateCoverageRecord("NM", "New Mexico", UsCensusRegion.WEST, 1, "Dana abadi pendidikan dari royalti migas", "Early-childhood endowment from oil royalties", isUnderrepresented = true),
        UsStateCoverageRecord("CA", "California", UsCensusRegion.WEST, 8, "Volatilitas pajak modal & regulasi teknologi", "Capital-gains budget volatility & tech rules", isUnderrepresented = false)
    )

    /**
     * Historical 8-Hour Edition Archive (Section 29–31) demonstrating material-change tracking & duplicate suppression.
     */
    val historicalEditions: List<HistoricalEditionRecord> = listOf(
        HistoricalEditionRecord(
            id = "ed_demo_06",
            dateLabel = "29 Des 2026",
            cycle = EditionCycle.MORNING_06,
            articleCount = 12,
            changeSummaryId = "Edisi Pagi aktif: 6 laporan General (Kongres AS, Gedung Putih, Maine, Tiongkok/PKT, Indonesia APBN, Makro Global) + 6 esai Personal.",
            changeSummaryEn = "Active Morning Edition: 6 General briefings (US Congress, White House, Maine, China/CCP, Indonesia APBN, Global Macro) + 6 Personal essays.",
            unchangedSuppressedCount = 0,
            isDemonstration = true
        ),
        HistoricalEditionRecord(
            id = "ed_demo_22_prev",
            dateLabel = "28 Des 2026",
            cycle = EditionCycle.EVENING_22,
            articleCount = 4,
            changeSummaryId = "Pembaruan material: rilis kurs ECB USD/IDR, data seismik USGS, dan pembaruan status komite legislasi. 8 topik lain ditahan karena belum ada perubahan material.",
            changeSummaryEn = "Material updates: ECB USD/IDR close, USGS seismic check, and legislative committee calendar. 8 unchanged stories suppressed.",
            unchangedSuppressedCount = 8,
            isDemonstration = true
        ),
        HistoricalEditionRecord(
            id = "ed_demo_14_prev",
            dateLabel = "28 Des 2026",
            cycle = EditionCycle.AFTERNOON_14,
            articleCount = 5,
            changeSummaryId = "Pembaruan siang: rilis data BPS/Kemenkeu terverifikasi, dokumen kebijakan industri State Council, dan penemuan buku James C. Scott.",
            changeSummaryEn = "Afternoon cycle: verified BPS/MoF fiscal snapshot, State Council industrial policy note, and James C. Scott book essay.",
            unchangedSuppressedCount = 6,
            isDemonstration = true
        )
    )
}
