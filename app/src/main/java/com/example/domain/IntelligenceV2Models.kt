package com.example.domain

enum class BriefingSection(
    val letter: String,
    val labelId: String,
    val labelEn: String,
    val subtitleId: String,
    val subtitleEn: String
) {
    WORLD_TODAY(
        "A",
        "DUNIA HARI INI",
        "THE WORLD TODAY",
        "Perkembangan paling material lintas pemerintahan, ekonomi, sains, dan teknologi",
        "The most consequential developments across governments, economics, science, and technology"
    ),
    LEGISLATIVE_WATCH(
        "B",
        "PANTAUAN LEGISLASI & INSTITUSI",
        "LEGISLATIVE & INSTITUTIONAL WATCH",
        "Kongres AS, Federal Register, legislasi Indonesia, dan keputusan pemerintah Tiongkok",
        "US Congress, Federal Register, Indonesian legislation, and key Chinese government decisions"
    ),
    SCIENCE_TODAY(
        "C",
        "SAINS HARI INI",
        "SCIENCE TODAY",
        "Penemuan ilmiah terverifikasi dan publikasi riset terbaru (peer-reviewed vs preprint)",
        "Verified scientific discoveries and newly published research (peer-reviewed vs preprint)"
    ),
    TECH_BUILDING(
        "D",
        "PROYEK PERUSAHAAN TEKNOLOGI",
        "WHAT TECHNOLOGY COMPANIES ARE BUILDING",
        "Proyek, demonstrasi teknis, laboratorium riset, dan investasi infrastruktur teknologi",
        "Company projects, technical demonstrations, research programs, and infrastructure capex"
    ),
    ECONOMY_CAPITAL(
        "E",
        "EKONOMI & MODAL",
        "ECONOMY & CAPITAL",
        "Kebijakan moneter, pasar keuangan, APBN/APBD, utang publik, dan investasi industri",
        "Monetary policy, financial markets, public finance, sovereign debt, and industrial capex"
    ),
    GLOBAL_DEV(
        "F",
        "PERKEMBANGAN GLOBAL",
        "GLOBAL DEVELOPMENTS",
        "ASEAN, India, Jepang, Korea Selatan, Taiwan, lembaga multilateral, dan rantai pasok",
        "ASEAN, India, Japan, South Korea, Taiwan, multilateral institutions, and supply chains"
    ),
    RESEARCH_DESK(
        "G",
        "MEJA RISET",
        "RESEARCH DESK",
        "Makalah akademik, laporan lembaga, dan dokumen primer untuk pendalaman lanjutan",
        "Academic papers, institutional reports, and primary documents preserved for deeper study"
    ),
    STILL_DEVELOPING(
        "H",
        "MASIH BERKEMBANG",
        "STILL DEVELOPING",
        "Peristiwa multi-hari yang hasilnya belum final dan terus dipantau lintas edisi",
        "Unresolved multi-day developments actively tracked across editions"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ID) labelId else labelEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.ID) subtitleId else subtitleEn
}

enum class EditorialTier(val labelId: String, val labelEn: String) {
    MUST_KNOW("WAJIB TAHU", "MUST KNOW"),
    WORTH_UNDERSTANDING("PERLU DIPAHAMI", "WORTH UNDERSTANDING"),
    RESEARCH_LATER("RISET LANJUTAN", "RESEARCH LATER");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ID) labelId else labelEn
}

enum class VerificationStatus(val labelId: String, val labelEn: String) {
    CONFIRMED("TERKONFIRMASI", "CONFIRMED"),
    PROPOSED("DIUSULKAN", "PROPOSED"),
    EXPERIMENTAL("EKSPERIMENTAL", "EXPERIMENTAL"),
    SPECULATIVE("SPEKULATIF", "SPECULATIVE");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ID) labelId else labelEn
}

enum class TechProjectStage(val labelId: String, val labelEn: String) {
    ANNOUNCED("DIUMUMKAN", "ANNOUNCED"),
    IN_DEVELOPMENT("DALAM PENGEMBANGAN", "IN DEVELOPMENT"),
    PROTOTYPE("PROTOTIPE", "PROTOTYPE"),
    TESTING("PENGUJIAN", "TESTING"),
    PILOT("UJI COBA PILOT", "PILOT"),
    COMMERCIAL_RELEASE("RILIS KOMERSIAL", "COMMERCIAL RELEASE"),
    SPECULATIVE("SPEKULATIF", "SPECULATIVE");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ID) labelId else labelEn
}

data class ScientificDossier(
    val authors: String,
    val institutionLab: String,
    val publishedDate: String,
    val methodologyId: String,
    val methodologyEn: String,
    val evidenceId: String,
    val evidenceEn: String,
    val isPeerReviewed: Boolean,
    val isReplicated: Boolean,
    val verificationTier: String,
    val limitationsId: String,
    val limitationsEn: String,
    val implicationsId: String,
    val implicationsEn: String,
    val paperUrl: String
) {
    fun methodology(lang: AppLanguage): String = if (lang == AppLanguage.ID) methodologyId else methodologyEn
    fun evidence(lang: AppLanguage): String = if (lang == AppLanguage.ID) evidenceId else evidenceEn
    fun limitations(lang: AppLanguage): String = if (lang == AppLanguage.ID) limitationsId else limitationsEn
    fun implications(lang: AppLanguage): String = if (lang == AppLanguage.ID) implicationsId else implicationsEn
}

data class CompanyProjectDossier(
    val companyName: String,
    val projectName: String,
    val intendedPurposeId: String,
    val intendedPurposeEn: String,
    val stage: TechProjectStage,
    val previousStage: TechProjectStage? = null,
    val technicalNoveltyId: String,
    val technicalNoveltyEn: String,
    val infrastructureOrCapex: String,
    val commercialApplicationId: String,
    val commercialApplicationEn: String,
    val competitiveImplicationsId: String,
    val competitiveImplicationsEn: String,
    val claimVsEvidenceId: String,
    val claimVsEvidenceEn: String,
    val evidenceUrl: String
) {
    fun intendedPurpose(lang: AppLanguage): String = if (lang == AppLanguage.ID) intendedPurposeId else intendedPurposeEn
    fun technicalNovelty(lang: AppLanguage): String = if (lang == AppLanguage.ID) technicalNoveltyId else technicalNoveltyEn
    fun commercialApplication(lang: AppLanguage): String = if (lang == AppLanguage.ID) commercialApplicationId else commercialApplicationEn
    fun competitiveImplications(lang: AppLanguage): String = if (lang == AppLanguage.ID) competitiveImplicationsId else competitiveImplicationsEn
    fun claimVsEvidence(lang: AppLanguage): String = if (lang == AppLanguage.ID) claimVsEvidenceId else claimVsEvidenceEn
}

data class V2BriefingItem(
    val id: String,
    val questionCode: String,
    val categoryCode: String,
    val categoryId: String,
    val categoryEn: String,
    val questionId: String,
    val questionEn: String,
    val section: BriefingSection,
    val tier: EditorialTier,
    val verificationStatus: VerificationStatus,
    val changeType: String,
    val headlineId: String,
    val headlineEn: String,
    val whatHappenedId: String,
    val whatHappenedEn: String,
    val whatChangedId: String,
    val whatChangedEn: String,
    val whyItMattersId: String,
    val whyItMattersEn: String,
    val mechanismId: String,
    val mechanismEn: String,
    val actors: List<String>,
    val sourceName: String,
    val sourceUrl: String,
    val eventDate: String,
    val publishedDate: String,
    val statusLabelId: String,
    val statusLabelEn: String,
    val relevanceScore: Int,
    val cadence: CadenceFilter = CadenceFilter.DAILY,
    val contentLang: String = "en",
    val imageUrl: String? = null,
    val scientificDossier: ScientificDossier? = null,
    val companyProjectDossier: CompanyProjectDossier? = null
) {
    fun category(lang: AppLanguage): String = if (lang == AppLanguage.ID) categoryId else categoryEn
    fun question(lang: AppLanguage): String = if (lang == AppLanguage.ID) questionId else questionEn
    fun headline(lang: AppLanguage): String = if (lang == AppLanguage.ID) headlineId else headlineEn
    fun whatHappened(lang: AppLanguage): String = if (lang == AppLanguage.ID) whatHappenedId else whatHappenedEn
    fun whatChanged(lang: AppLanguage): String = if (lang == AppLanguage.ID) whatChangedId else whatChangedEn
    fun whyItMatters(lang: AppLanguage): String = if (lang == AppLanguage.ID) whyItMattersId else whyItMattersEn
    fun mechanism(lang: AppLanguage): String = if (lang == AppLanguage.ID) mechanismId else mechanismEn
    fun statusLabel(lang: AppLanguage): String = if (lang == AppLanguage.ID) statusLabelId else statusLabelEn
}

data class V2DailyEdition(
    val editionId: String = "",
    val editionDateLabel: String = "",
    val cycleLabel: String = "06:00 WIB",
    val monitoredQuestions: Int = 150,
    val suppressedDuplicates: Int = 0,
    val fetchedAtMillis: Long = 0L,
    val items: List<V2BriefingItem> = emptyList()
) {
    val selectedCount: Int get() = items.size
    val mustKnowCount: Int get() = items.count { it.tier == EditorialTier.MUST_KNOW }
    val quietQuestionsCount: Int get() = (monitoredQuestions - items.map { it.questionCode }.distinct().size).coerceAtLeast(0)
    val isQuietDay: Boolean get() = items.isEmpty()

    fun itemsInSection(section: BriefingSection): List<V2BriefingItem> =
        items.filter { it.section == section }
}

data class PermanentQuestionCategory(
    val code: String,
    val labelId: String,
    val labelEn: String,
    val defaultSection: BriefingSection
)

data class PermanentQuestionItem(
    val code: String,
    val number: Int,
    val categoryCode: String,
    val questionId: String,
    val questionEn: String,
    val defaultSection: BriefingSection,
    val keywords: List<String>
) {
    fun text(lang: AppLanguage): String = if (lang == AppLanguage.ID) questionId else questionEn
}

object PermanentQuestions150Catalog {

    val monitoredTechCompanies: List<String> = listOf(
        "OpenAI", "Google", "Alphabet", "DeepMind", "Microsoft", "Anthropic",
        "Meta", "Amazon", "AWS", "Apple", "NVIDIA", "AMD", "Intel",
        "TSMC", "Samsung", "Huawei", "Alibaba", "Tencent", "ByteDance", "Tesla", "xAI"
    )

    val categories: List<PermanentQuestionCategory> = listOf(
        PermanentQuestionCategory("A", "AS — Kongres & Legislasi", "US — Congress & Legislation", BriefingSection.LEGISLATIVE_WATCH),
        PermanentQuestionCategory("B", "AS — Eksekutif, Regulasi & Keuangan", "US — Executive, Regulation & Finance", BriefingSection.ECONOMY_CAPITAL),
        PermanentQuestionCategory("C", "Indonesia — Legislasi & Pemerintahan", "Indonesia — Legislation & Government", BriefingSection.LEGISLATIVE_WATCH),
        PermanentQuestionCategory("D", "Indonesia — Keuangan Publik & Daerah", "Indonesia — Public Finance & Regional", BriefingSection.ECONOMY_CAPITAL),
        PermanentQuestionCategory("E", "Tiongkok — PKT & Ekonomi Politik", "China — CCP & Political Economy", BriefingSection.LEGISLATIVE_WATCH),
        PermanentQuestionCategory("F", "Ekonomi Politik Global & Lembaga", "Global Political Economy & Institutions", BriefingSection.GLOBAL_DEV),
        PermanentQuestionCategory("G", "Perusahaan Teknologi & Proyek", "Tech Companies & What They Build", BriefingSection.TECH_BUILDING),
        PermanentQuestionCategory("H", "Penemuan Ilmiah & Terobosan Riset", "Scientific Discoveries & Breakthroughs", BriefingSection.SCIENCE_TODAY),
        PermanentQuestionCategory("I", "Industri, Energi & Infrastruktur", "Industry, Energy & Infrastructure", BriefingSection.ECONOMY_CAPITAL),
        PermanentQuestionCategory("J", "Riset Akademik & Institusi Ekonomi", "Academic Research & Economic Institutions", BriefingSection.RESEARCH_DESK)
    )

    private val categoryMap: Map<String, PermanentQuestionCategory> = categories.associateBy { it.code }

    fun categoryByCode(code: String): PermanentQuestionCategory =
        categoryMap[code] ?: categories.first()

    private fun q(
        num: Int,
        cat: String,
        en: String,
        id: String,
        vararg kw: String
    ): PermanentQuestionItem {
        val catMeta = categoryByCode(cat)
        return PermanentQuestionItem(
            code = "Q${num.toString().padStart(3, '0')}",
            number = num,
            categoryCode = cat,
            questionId = id,
            questionEn = en,
            defaultSection = catMeta.defaultSection,
            keywords = kw.toList()
        )
    }

    /**
     * All 150 Permanent Research Questions across 10 categories (A–J × 15).
     * Cleanly scrubbed of VOC/cultural topics per user directive.
     */
    val all150: List<PermanentQuestionItem> = listOf(
        // A. US Congress & Legislation (1-15)
        q(1, "A", "What new bills were introduced in the US House of Representatives and Senate?", "RUU baru apa yang diperkenalkan di DPR (House) dan Senat Amerika Serikat?", "bill", "introduced", "house", "senate", "congress", "h.r.", "s."),
        q(2, "A", "Which bills entered committee review, hearings, markups, or amendment procedures?", "RUU mana yang masuk peninjauan komite, dengar pendapat, markup, atau amendemen?", "committee", "hearing", "markup", "amendment", "subcommittee"),
        q(3, "A", "Which bills passed the House or Senate?", "RUU mana yang disetujui oleh House of Representatives atau Senat AS?", "passed house", "passed senate", "vote", "roll call", "passage"),
        q(4, "A", "Which bills were enacted, vetoed, withdrawn, or stalled?", "RUU mana yang disahkan menjadi undang-undang, diveto, ditarik, atau mandek?", "enacted", "public law", "signed into law", "veto", "stalled"),
        q(5, "A", "What substantive amendments changed pending legislation?", "Amendemen substantif apa yang mengubah isi rancangan undang-undang yang sedang dibahas?", "amendment", "substitute", "legislation"),
        q(6, "A", "What new proposals concern federal taxation, government spending, and appropriations?", "Usulan baru apa yang menyangkut perpajakan federal, belanja pemerintah, dan appropriations?", "appropriations", "tax", "spending", "ways and means", "fiscal"),
        q(7, "A", "What is happening with federal budget negotiations, continuing resolutions, and government shutdown risks?", "Bagaimana perkembangan negosiasi anggaran federal, continuing resolution, dan risiko shutdown?", "budget", "continuing resolution", "shutdown", "reconciliation"),
        q(8, "A", "What new congressional investigations and oversight hearings are taking place?", "Investigasi dan dengar pendapat pengawasan baru apa yang dijalankan Kongres AS?", "oversight", "investigation", "subpoena", "testimony"),
        q(9, "A", "What new CRS, CBO, and GAO reports reveal about federal policies?", "Apa temuan laporan terbaru CRS, CBO, dan GAO mengenai kebijakan federal AS?", "cbo", "gao", "crs", "congressional budget office"),
        q(10, "A", "What new proposals concern federalism and the distribution of federal and state authority?", "Usulan baru apa yang memengaruhi federalisme dan pembagian kewenangan federal-negara bagian?", "federalism", "state authority", "preemption", "governor"),
        q(11, "A", "What federal projects are being funded through congressional appropriations and district-directed spending?", "Proyek federal apa yang dibiayai melalui appropriations Kongres dan belanja distrik?", "earmark", "district", "appropriations", "grant"),
        q(12, "A", "What changes are being proposed to federal procurement and contracting?", "Perubahan apa yang diusulkan terhadap sistem pengadaan dan kontrak pemerintah federal?", "procurement", "contracting", "acquisition", "contractor"),
        q(13, "A", "What new legislation concerns competition, monopolies, and corporate regulation?", "Legislasi baru apa yang mengatur persaingan usaha, monopoli, dan regulasi korporasi?", "antitrust", "monopoly", "competition", "merger"),
        q(14, "A", "What significant changes concern immigration, labor, and social protection legislation?", "Perubahan signifikan apa yang terjadi pada legislasi imigrasi, ketenagakerjaan, dan perlindungan sosial?", "immigration", "labor", "medicare", "medicaid", "workforce"),
        q(15, "A", "What new legislation affects technology, AI, semiconductors, and scientific research?", "Legislasi baru apa yang berdampak pada teknologi, AI, semikonduktor, dan riset ilmiah?", "ai bill", "chips", "semiconductor", "science funding", "nsf"),
        // B. US Executive, Regulation & Finance (16-30)
        q(16, "B", "What new presidential executive orders or memoranda were issued?", "Executive order atau memorandum presiden baru apa yang diterbitkan Gedung Putih?", "executive order", "memorandum", "proclamation", "white house"),
        q(17, "B", "What proposed and final rules appeared in the Federal Register?", "Rancangan regulasi (proposed rule) dan regulasi final apa yang terbit di Federal Register?", "federal register", "proposed rule", "final rule", "rulemaking"),
        q(18, "B", "Which existing federal regulations were amended, repealed, or made effective?", "Regulasi federal mana yang diubah, dicabut, atau mulai berlaku efektif?", "effective date", "repeal", "amended rule", "oira"),
        q(19, "B", "What significant actions were taken by the SEC, FTC, FCC, FDIC, OCC, EPA, and other federal agencies?", "Tindakan penting apa yang diambil SEC, FTC, FCC, FDIC, OCC, EPA, dan lembaga federal lainnya?", "sec", "ftc", "fcc", "fdic", "occ", "epa", "enforcement"),
        q(20, "B", "What is changing in administrative law and the authority of federal agencies?", "Apa yang berubah dalam hukum administrasi negara dan kewenangan lembaga federal AS?", "administrative law", "agency authority", "rulemaking authority"),
        q(21, "B", "What did the Federal Reserve announce or implement?", "Apa yang diumumkan atau diterapkan oleh Federal Reserve?", "federal reserve", "fomc", "monetary policy", "interest rate"),
        q(22, "B", "What changed in the Federal Reserve balance sheet, reserves, repo markets, and liquidity operations?", "Apa yang berubah pada neraca Federal Reserve, cadangan bank, pasar repo, dan likuiditas?", "balance sheet", "repo", "reverse repo", "bank reserves", "liquidity"),
        q(23, "B", "What is happening with US Treasury debt issuance, auctions, and yields?", "Bagaimana perkembangan penerbitan utang US Treasury, lelang obligasi, dan imbal hasilnya?", "treasury", "auction", "yield", "t-bill", "bond"),
        q(24, "B", "What is happening with federal debt, deficits, and interest expenditure?", "Bagaimana perkembangan utang federal, defisit fiskal, dan beban bunga utang AS?", "federal deficit", "national debt", "interest expense"),
        q(25, "B", "What new developments affect commercial banks, regional banks, and credit allocation?", "Perkembangan baru apa yang memengaruhi bank komersial, bank regional, dan alokasi kredit?", "commercial bank", "regional bank", "credit", "basel"),
        q(26, "B", "What is happening in municipal bonds and local-government financing?", "Bagaimana perkembangan obligasi daerah (municipal bonds) dan pembiayaan pemerintah lokal AS?", "municipal bond", "local government", "city finance"),
        q(27, "B", "What new financial regulations affect banking, capital markets, and financial technology?", "Regulasi keuangan baru apa yang memengaruhi perbankan, pasar modal, dan teknologi finansial?", "financial regulation", "capital markets", "fintech", "clearing"),
        q(28, "B", "What significant developments affect the dollar and international financial liquidity?", "Perkembangan signifikan apa yang memengaruhi dolar AS dan likuiditas keuangan internasional?", "dollar", "fx swap", "international liquidity"),
        q(29, "B", "What new federal programs support infrastructure, small businesses, and local economic development?", "Program federal baru apa yang mendukung infrastruktur, usaha kecil, dan pembangunan lokal?", "infrastructure grant", "sba", "economic development", "dot", "doe"),
        q(30, "B", "What important judicial decisions change the interpretation or implementation of federal policies?", "Putusan pengadilan penting apa yang mengubah penafsiran atau pelaksanaan kebijakan federal?", "supreme court", "federal court", "injunction", "ruling"),
        // C. Indonesia — Legislation & Government (31-45)
        q(31, "C", "What new bills entered the DPR and Prolegnas?", "RUU baru apa yang masuk ke DPR RI dan Prolegnas?", "dpr", "prolegnas", "ruu", "legislasi"),
        q(32, "C", "Which bills are undergoing committee discussions, hearings, and amendments?", "RUU mana yang sedang dibahas di komisi/Baleg DPR, RDPU, atau tahap perubahan?", "baleg", "komisi dpr", "rdpu", "pembahasan ruu"),
        q(33, "C", "Which bills passed DPR or completed the legislative process?", "RUU mana yang disahkan dalam paripurna DPR atau menyelesaikan proses legislasi?", "paripurna", "disahkan dpr", "undang-undang"),
        q(34, "C", "What new Undang-Undang, Perppu, Peraturan Pemerintah, and Peraturan Presiden were issued?", "Undang-Undang, Perppu, PP, dan Perpres baru apa yang diterbitkan?", "perppu", "peraturan pemerintah", "perpres", "jdih", "setneg"),
        q(35, "C", "What new ministerial regulations were issued?", "Peraturan Menteri (Permen/PMK) baru apa yang diterbitkan kementerian terkait?", "permen", "pmk", "peraturan menteri", "kementerian"),
        q(36, "C", "Which existing laws and regulations were amended, revoked, or replaced?", "Undang-undang atau regulasi lama mana yang diubah, dicabut, atau digantikan?", "dicabut", "revisi uu", "amendemen", "regulasi"),
        q(37, "C", "What significant Constitutional Court and Supreme Court decisions affect public policy?", "Putusan penting Mahkamah Konstitusi (MK) dan Mahkamah Agung (MA) apa yang memengaruhi kebijakan publik?", "mahkamah konstitusi", "putusan mk", "mahkamah agung", "uji materi"),
        q(38, "C", "What new government policies affect investment and business licensing?", "Kebijakan pemerintah baru apa yang memengaruhi investasi dan perizinan berusaha di Indonesia?", "investasi", "oss", "bkpm", "perizinan", "indonesia"),
        q(39, "C", "What changes affect customs, imports, exports, and international trade?", "Perubahan apa yang terjadi pada kepabeanan, impor, ekspor, dan perdagangan internasional Indonesia?", "bea cukai", "ekspor", "impor", "kemendag", "perdagangan"),
        q(40, "C", "What is changing in BUMN governance and Danantara?", "Apa yang berubah dalam tata kelola BUMN dan operasional Danantara?", "bumn", "danantara", "holding bumn", "dividen negara"),
        q(41, "C", "What new government procurement and public contracting policies were introduced?", "Kebijakan pengadaan barang/jasa pemerintah dan kontrak publik baru apa yang diterapkan?", "lkpp", "e-katalog", "pengadaan pemerintah", "kpbu"),
        q(42, "C", "What new government policies affect land ownership, property rights, and land administration?", "Kebijakan pemerintah baru apa yang memengaruhi kepemilikan tanah, hak properti, dan pertanahan?", "atr/bpn", "sertifikat tanah", "agraria", "pertanahan"),
        q(43, "C", "What is happening with KPK, BPK, BPKP, and public-sector accountability?", "Bagaimana perkembangan di KPK, BPK, BPKP, dan akuntabilitas sektor publik Indonesia?", "kpk", "bpk", "bpkp", "audit negara", "korupsi"),
        q(44, "C", "What changes affect ministries, state institutions, and the distribution of administrative authority?", "Perubahan apa yang memengaruhi kementerian, lembaga negara, dan pembagian kewenangan administratif?", "kementerian", "kelembagaan", "birokrasi"),
        q(45, "C", "What new government policies affect education, universities, and public services?", "Kebijakan pemerintah baru apa yang memengaruhi pendidikan, perguruan tinggi negeri, dan layanan publik?", "pendidikan", "ptn", "layanan publik", "kesehatan", "bpjs"),
        // D. Indonesia — Public Finance & Regional Development (46-60)
        q(46, "D", "What changed in APBN revenue, expenditure, deficits, and financing?", "Apa yang berubah pada penerimaan, belanja, defisit, dan pembiayaan APBN?", "apbn", "kemenkeu", "defisit fiskal", "belanja negara"),
        q(47, "D", "What new tax policies affect central and regional government revenue?", "Kebijakan pajak baru apa yang memengaruhi penerimaan pemerintah pusat dan daerah?", "pajak", "djp", "ppn", "pph", "coretax"),
        q(48, "D", "What is happening with DAU, DAK, and DBH allocations?", "Bagaimana perkembangan alokasi DAU, DAK, dan Dana Bagi Hasil (DBH)?", "dau", "dak", "dbh", "transfer ke daerah"),
        q(49, "D", "What changes affect fiscal decentralization and regional autonomy?", "Perubahan apa yang memengaruhi desentralisasi fiskal dan otonomi daerah di Indonesia?", "hkpd", "desentralisasi fiskal", "otonomi daerah", "pemda"),
        q(50, "D", "What new Perda and regional fiscal policies are being introduced?", "Peraturan Daerah (Perda) dan kebijakan fiskal daerah baru apa yang diperkenalkan?", "perda", "retribusi daerah", "pajak daerah"),
        q(51, "D", "Which regional governments are experiencing significant changes in PAD?", "Pemerintah daerah mana yang mengalami perubahan signifikan pada Pendapatan Asli Daerah (PAD)?", "pad", "pendapatan asli daerah"),
        q(52, "D", "What is happening with APBD allocations and regional expenditure priorities?", "Bagaimana perkembangan alokasi APBD dan prioritas belanja pemerintah daerah?", "apbd", "belanja modal daerah", "silpa"),
        q(53, "D", "What new developments concern regional development banks, including Bank Sumsel Babel?", "Perkembangan baru apa yang menyangkut Bank Pembangunan Daerah (BPD), termasuk Bank Sumsel Babel?", "bank sumsel babel", "bpd", "bank daerah", "ojk"),
        q(54, "D", "What new municipal and provincial infrastructure projects are being financed?", "Proyek infrastruktur kota dan provinsi baru apa yang sedang dibiayai di Indonesia?", "infrastruktur daerah", "jalan tol", "pelabuhan"),
        q(55, "D", "What is happening with public transportation investment and service delivery?", "Bagaimana perkembangan investasi dan penyelenggaraan transportasi publik di Indonesia?", "transportasi publik", "lrt", "mrt", "kereta"),
        q(56, "D", "What changes affect Indonesian energy, electricity, and natural-resource policy?", "Perubahan apa yang memengaruhi kebijakan energi, kelistrikan, dan sumber daya alam Indonesia?", "pln", "esdm", "listrik", "nikel", "royalti"),
        q(57, "D", "What new waste-management and water-infrastructure initiatives are emerging?", "Inisiatif baru apa yang muncul dalam pengelolaan sampah dan infrastruktur air bersih?", "pengelolaan sampah", "pltsa", "air bersih", "pdam"),
        q(58, "D", "What is happening with Indonesian public debt and government bond markets?", "Bagaimana perkembangan utang publik Indonesia dan pasar Surat Berharga Negara (SBN)?", "sbn", "sun", "sukuk", "utang negara", "bank indonesia"),
        q(59, "D", "What new developments affect UMKM financing and cooperatives?", "Perkembangan baru apa yang memengaruhi pembiayaan UMKM dan koperasi di Indonesia?", "umkm", "kur", "koperasi"),
        q(60, "D", "What important developments affect Palembang, South Sumatra, and other regional economies?", "Perkembangan struktural penting apa yang memengaruhi ekonomi Palembang, Sumatra Selatan, dan daerah lainnya?", "palembang", "sumatra selatan", "sumsel", "bps"),
        // E. China — CCP, Government & Political Economy (61-75)
        q(61, "E", "What significant decisions or directives emerged from the CCP and Politburo?", "Keputusan atau arahan penting apa yang keluar dari PKT dan Politburo?", "politburo", "ccp", "xi jinping", "china"),
        q(62, "E", "What new Central Committee policies were announced?", "Kebijakan baru apa yang diumumkan oleh Komite Sentral PKT?", "central committee", "plenum", "five-year plan", "china"),
        q(63, "E", "What new State Council decisions and administrative regulations were issued?", "Keputusan dan peraturan administratif baru apa yang diterbitkan State Council Tiongkok?", "state council", "beijing", "li qiang", "china"),
        q(64, "E", "What new laws and amendments are being considered by the National People's Congress?", "Undang-undang dan amendemen baru apa yang dibahas oleh National People's Congress (NPC)?", "national people's congress", "npc", "china law"),
        q(65, "E", "What is happening with China's industrial policy and manufacturing strategy?", "Bagaimana perkembangan kebijakan industri dan strategi manufaktur Tiongkok?", "ndrc", "miit", "industrial policy", "china manufacturing"),
        q(66, "E", "What sectors are receiving significant state investment and policy support?", "Sektor mana yang menerima investasi negara dan dukungan kebijakan besar di Tiongkok?", "state investment", "subsidy", "china ev"),
        q(67, "E", "What is happening with Chinese SOEs and state-owned enterprise restructuring?", "Bagaimana perkembangan BUMN Tiongkok (SOE) dan restrukturisasi perusahaan milik negara?", "sasac", "chinese soe", "state-owned enterprise"),
        q(68, "E", "What is the PBOC doing with interest rates, liquidity, and monetary policy?", "Apa langkah People's Bank of China (PBOC) terkait suku bunga, likuiditas, dan kebijakan moneter?", "pboc", "lpr", "rrr", "yuan", "renminbi"),
        q(69, "E", "What is happening with local-government debt and local-government financing vehicles?", "Bagaimana perkembangan utang pemerintah daerah Tiongkok dan LGFV?", "lgfv", "local government debt", "provincial debt"),
        q(70, "E", "What is happening with China's property market and financial institutions?", "Bagaimana perkembangan sektor properti dan lembaga keuangan Tiongkok?", "china property", "real estate", "mortgage"),
        q(71, "E", "What new developments affect Chinese semiconductor and AI capabilities?", "Perkembangan baru apa yang memengaruhi kapabilitas semikonduktor dan AI Tiongkok?", "smic", "huawei", "china semiconductor", "china ai"),
        q(72, "E", "What is changing in China's trade, export controls, and foreign investment regulations?", "Apa yang berubah pada kebijakan perdagangan, kontrol ekspor, dan regulasi investasi asing Tiongkok?", "mofcom", "export control", "china trade"),
        q(73, "E", "What new developments concern provincial governments and regional development?", "Perkembangan baru apa yang menyangkut pemerintah provinsi dan pembangunan regional Tiongkok?", "guangdong", "shanghai", "provincial government"),
        q(74, "E", "What is happening with China's infrastructure, energy, and electricity markets?", "Bagaimana perkembangan infrastruktur, energi, dan pasar ketenagalistrikan Tiongkok?", "state grid", "china energy", "solar"),
        q(75, "E", "What new developments affect China's economic relationships with Indonesia, ASEAN, and the rest of the world?", "Perkembangan baru apa yang memengaruhi hubungan ekonomi Tiongkok dengan Indonesia, ASEAN, dan dunia?", "china asean", "china indonesia", "belt and road"),
        // F. International Political Economy & Global Institutions (76-90)
        q(76, "F", "What significant decisions were made by ASEAN?", "Keputusan penting apa yang dihasilkan oleh ASEAN?", "asean", "southeast asia", "rcep"),
        q(77, "F", "What new developments affect international trade agreements and WTO rules?", "Perkembangan baru apa yang memengaruhi perjanjian dagang internasional dan aturan WTO?", "wto", "trade agreement", "tariff", "trade policy"),
        q(78, "F", "What is happening with IMF, World Bank, and BIS policies?", "Bagaimana perkembangan kebijakan IMF, World Bank, dan BIS?", "imf", "world bank", "bis", "global economy"),
        q(79, "F", "What significant changes affect international development financing?", "Perubahan signifikan apa yang terjadi pada pembiayaan pembangunan internasional?", "adb", "aiib", "development finance", "multilateral"),
        q(80, "F", "What is happening with India's economic reforms and RBI monetary policy?", "Bagaimana perkembangan reformasi ekonomi India dan kebijakan moneter RBI?", "india", "rbi", "reserve bank of india"),
        q(81, "F", "What significant developments affect Japan, South Korea, and Taiwan?", "Perkembangan signifikan apa yang memengaruhi Jepang, Korea Selatan, dan Taiwan?", "boj", "japan", "south korea", "taiwan", "yen"),
        q(82, "F", "What new developments affect international investment and FDI flows?", "Perkembangan baru apa yang memengaruhi arus investasi internasional dan FDI?", "fdi", "foreign direct investment", "capital flow", "oecd"),
        q(83, "F", "What is happening with global energy, oil, and natural-gas markets?", "Bagaimana perkembangan pasar energi global, minyak bumi, dan gas alam?", "opec", "crude oil", "lng", "iea"),
        q(84, "F", "What is changing in critical-mineral supply chains?", "Apa yang berubah pada rantai pasok mineral kritis global?", "critical minerals", "lithium", "rare earth", "copper"),
        q(85, "F", "What new developments affect international shipping and logistics?", "Perkembangan baru apa yang memengaruhi pelayaran internasional dan logistik global?", "shipping", "container", "freight", "port", "logistics"),
        q(86, "F", "What is happening with international sanctions and financial restrictions?", "Bagaimana perkembangan sanksi internasional dan pembatasan sistem keuangan global?", "sanctions", "ofac", "swift", "export restriction"),
        q(87, "F", "What significant developments affect oil-dependent economies and resource-rich states?", "Perkembangan signifikan apa yang memengaruhi negara pengekspor minyak dan negara kaya sumber daya alam?", "saudi", "uae", "sovereign wealth fund"),
        q(88, "F", "What is happening with global sovereign debt and fiscal sustainability?", "Bagaimana perkembangan utang negara global dan keberlanjutan fiskal lintas negara?", "sovereign debt", "debt restructuring", "fiscal sustainability"),
        q(89, "F", "What new international policies affect taxation and cross-border capital?", "Kebijakan internasional baru apa yang memengaruhi perpajakan global dan arus modal lintas batas?", "oecd pillar two", "global minimum tax", "cross-border tax"),
        q(90, "F", "What important institutional or economic changes are occurring outside the major global powers?", "Perubahan institusional atau ekonomi penting apa yang berlangsung di luar kekuatan utama global?", "latin america", "africa", "european union", "ecb", "emerging market"),
        // G. Technology Companies & What They Are Building (91-105)
        q(91, "G", "What new products, technologies, or major projects are these companies developing?", "Produk, teknologi, atau proyek besar baru apa yang sedang dikembangkan perusahaan teknologi utama?", "openai", "google", "microsoft", "anthropic", "meta", "amazon", "apple", "nvidia", "tesla", "xai"),
        q(92, "G", "What are their latest AI model and AI agent developments?", "Apa perkembangan terbaru model AI dan sistem agen AI dari perusahaan-perusahaan tersebut?", "llm", "ai model", "agent", "reasoning", "multimodal", "deepmind", "openai", "anthropic"),
        q(93, "G", "What new hardware, processors, chips, and semiconductor architectures are they building?", "Perangkat keras, prosesor, cip, dan arsitektur semikonduktor baru apa yang sedang mereka bangun?", "gpu", "tpu", "chip", "processor", "nvidia", "amd", "intel", "tsmc", "samsung"),
        q(94, "G", "What new data centers, cloud infrastructure, and computing facilities are being constructed?", "Pusat data, infrastruktur cloud, dan fasilitas komputasi baru apa yang sedang dibangun?", "data center", "cloud", "aws", "azure", "supercomputer", "compute"),
        q(95, "G", "What are they developing in robotics, autonomous systems, and industrial automation?", "Apa yang mereka kembangkan di bidang robotika, sistem otonom, dan otomasi industri?", "robotics", "humanoid", "autonomous", "waymo", "automation"),
        q(96, "G", "What new operating systems, software platforms, and developer tools are under development?", "Sistem operasi, platform perangkat lunak, dan alat pengembang baru apa yang sedang dikembangkan?", "operating system", "sdk", "compiler", "open weights", "framework"),
        q(97, "G", "What are they building in consumer electronics and next-generation computing devices?", "Apa yang sedang dibangun pada elektronik konsumen dan perangkat komputasi generasi berikutnya?", "apple", "wearable", "spatial computing", "silicon", "device"),
        q(98, "G", "What new research projects concern quantum computing?", "Proyek riset baru apa yang berfokus pada komputasi kuantum?", "quantum", "qubit", "error correction"),
        q(99, "G", "What new technologies are being developed for energy efficiency and computing infrastructure?", "Teknologi baru apa yang dikembangkan untuk efisiensi energi dan pendinginan infrastruktur komputasi?", "liquid cooling", "photonics", "interconnect", "power efficiency"),
        q(100, "G", "What major research laboratories and internal R&D programs are expanding?", "Laboratorium riset besar dan program R&D internal mana yang sedang diperluas?", "research lab", "r&d", "deepmind", "microsoft research", "apple ml"),
        q(101, "G", "What new acquisitions, strategic investments, partnerships, and joint ventures are taking place?", "Akuisisi, investasi strategis, kemitraan, dan usaha patungan baru apa yang berlangsung?", "acquisition", "partnership", "joint venture", "investment"),
        q(102, "G", "What new patents, technical demonstrations, and engineering breakthroughs reveal potential future products?", "Paten, demonstrasi teknis, dan terobosan rekayasa baru apa yang mengisyaratkan produk masa depan?", "patent", "benchmark", "technical report", "demo", "prototype"),
        q(103, "G", "What major capital expenditure plans are these companies announcing?", "Rencana belanja modal (capex) besar apa yang diumumkan perusahaan teknologi?", "capex", "capital expenditure", "sec filing", "billion"),
        q(104, "G", "What are these companies hiring researchers and engineers to build, and what capabilities do those hiring patterns indicate?", "Untuk proyek dan kapabilitas apa perusahaan teknologi merekrut peneliti serta insinyur kunci?", "hiring", "research scientist", "engineering team"),
        q(105, "G", "What technologies are these companies publicly demonstrating, testing, or preparing to commercialize?", "Teknologi apa yang sedang didemonstrasikan secara publik, diuji, atau disiapkan untuk komersialisasi?", "pilot", "preview", "beta", "commercial release", "deployment"),
        // H. Scientific Discoveries & Research Breakthroughs (106-120)
        q(106, "H", "What significant new scientific discoveries were published today?", "Penemuan ilmiah penting baru apa yang dipublikasikan hari ini?", "discovery", "nature", "science", "pnas", "arxiv", "journal"),
        q(107, "H", "What new discoveries are emerging in physics and fundamental science?", "Penemuan baru apa yang muncul di bidang fisika dan ilmu pengetahuan fundamental?", "physics", "cern", "particle", "condensed matter", "superconductor", "quant-ph"),
        q(108, "H", "What new findings concern biology, genetics, molecular biology, and cellular mechanisms?", "Temuan baru apa yang menyangkut biologi, genetika, biologi molekuler, dan mekanisme seluler?", "biology", "crispr", "genome", "protein", "cell", "biorxiv"),
        q(109, "H", "What new medical research concerns diseases, treatments, diagnostics, and drug development?", "Riset medis baru apa yang menyangkut penyakit, terapi, diagnostik, dan pengembangan obat?", "clinical trial", "medicine", "therapy", "vaccine", "cancer", "medrxiv", "nih"),
        q(110, "H", "What new discoveries concern neuroscience, cognition, and the human brain?", "Penemuan baru apa yang menyangkut neurosains, kognisi, dan otak manusia?", "neuroscience", "brain", "cognition", "neural", "synapse"),
        q(111, "H", "What new research concerns chemistry, materials science, and molecular engineering?", "Riset baru apa yang menyangkut kimia, ilmu material, dan rekayasa molekuler?", "chemistry", "material", "catalyst", "polymer", "nanomaterial"),
        q(112, "H", "What new developments concern mathematics and theoretical computer science?", "Perkembangan baru apa yang menyangkut matematika dan ilmu komputer teoretis?", "mathematics", "theorem", "proof", "algorithm", "complexity"),
        q(113, "H", "What new discoveries are emerging in astronomy, astrophysics, and cosmology?", "Penemuan baru apa yang muncul dalam astronomi, astrofisika, dan kosmologi?", "astronomy", "astrophysics", "cosmology", "black hole", "exoplanet", "galaxy"),
        q(114, "H", "What has been discovered through space missions, telescopes, and planetary exploration?", "Apa yang ditemukan melalui misi antariksa, teleskop, dan eksplorasi planet?", "nasa", "esa", "jwst", "mars", "spacecraft", "telescope"),
        q(115, "H", "What new findings concern climate science, ecology, biodiversity, and environmental systems?", "Temuan baru apa yang menyangkut ilmu iklim, ekologi, keanekaragaman hayati, dan sistem lingkungan?", "climate", "ocean", "atmosphere", "biodiversity", "ecosystem"),
        q(116, "H", "What breakthroughs concern batteries, energy storage, nuclear energy, and fusion?", "Terobosan apa yang terjadi pada baterai, penyimpanan energi, energi nuklir, dan fusi?", "battery", "solid-state", "fusion", "plasma", "tokamak", "nuclear"),
        q(117, "H", "What new research concerns robotics, automation, and artificial intelligence?", "Riset ilmiah baru apa yang menyangkut robotika, otomasi, dan kecerdasan buatan?", "machine learning", "reinforcement learning", "neural network", "transformer"),
        q(118, "H", "What new scientific findings could lead to important industrial or commercial applications?", "Temuan ilmiah baru apa yang berpotensi melahirkan aplikasi industri atau komersial penting?", "industrial application", "fabrication", "biomanufacturing", "scalability"),
        q(119, "H", "What major scientific experiments produced unexpected or contradictory results?", "Eksperimen ilmiah besar mana yang menghasilkan temuan tak terduga atau bertentangan dengan teori sebelumnya?", "anomaly", "unexpected", "contradicts", "replication", "experiment"),
        q(120, "H", "What important research papers, datasets, or preprints deserve attention?", "Makalah riset, dataset, atau preprint penting apa yang layak mendapat perhatian?", "preprint", "dataset", "arxiv", "biorxiv", "openalex"),
        // I. Industry, Energy, Infrastructure & Economic Transformation (121-135)
        q(121, "I", "What new industrial facilities, factories, and manufacturing projects are being constructed?", "Fasilitas industri, pabrik, dan proyek manufaktur baru apa yang sedang dibangun?", "factory", "manufacturing plant", "industrial park", "gigafactory"),
        q(122, "I", "What new developments affect semiconductor manufacturing capacity?", "Perkembangan baru apa yang memengaruhi kapasitas manufaktur semikonduktor global?", "fab", "wafer", "lithography", "asml", "foundry"),
        q(123, "I", "What major investments are occurring in AI and data-center infrastructure?", "Investasi besar apa yang berlangsung pada infrastruktur AI dan pusat data?", "data center investment", "hyperscaler", "ai infrastructure", "megawatt"),
        q(124, "I", "What is changing in global electricity generation and grid infrastructure?", "Apa yang berubah pada pembangkitan listrik global dan infrastruktur jaringan transmisi?", "power grid", "transmission", "electricity demand", "substation"),
        q(125, "I", "What new developments concern nuclear power, fusion, and renewable energy?", "Perkembangan baru apa yang menyangkut tenaga nuklir, fusi, dan energi terbarukan?", "smr", "nuclear reactor", "geothermal", "solar capacity", "renewable"),
        q(126, "I", "What significant innovations affect industrial production and automation?", "Inovasi signifikan apa yang memengaruhi produksi industri dan otomasi manufaktur?", "industrial automation", "smart factory", "additive manufacturing"),
        q(127, "I", "What new developments affect global waste-management technology?", "Perkembangan baru apa yang memengaruhi teknologi pengelolaan limbah dan daur ulang global?", "waste management", "recycling", "waste-to-energy", "material recovery"),
        q(128, "I", "What new infrastructure financing models are emerging?", "Model pembiayaan infrastruktur baru apa yang mulai diterapkan?", "ppp", "project finance", "infrastructure fund", "green bond"),
        q(129, "I", "What is happening with municipal bonds, infrastructure banks, and public banking?", "Bagaimana perkembangan obligasi daerah, bank infrastruktur, dan perbankan publik?", "infrastructure bank", "public bank", "municipal finance"),
        q(130, "I", "What new developments affect construction, housing, and urban development?", "Perkembangan baru apa yang memengaruhi konstruksi, perumahan, dan tata kota?", "housing supply", "zoning", "urban transit", "construction"),
        q(131, "I", "What changes affect agriculture, food production, and agricultural technology?", "Perubahan apa yang memengaruhi pertanian, produksi pangan, dan teknologi agrikultur?", "agriculture", "fertilizer", "crop yield", "food supply"),
        q(132, "I", "What new developments affect water management and sanitation?", "Perkembangan baru apa yang memengaruhi pengelolaan air, desalinasi, dan sanitasi?", "water infrastructure", "desalination", "sanitation", "water utility"),
        q(133, "I", "What major industrial projects are being funded by governments and private capital?", "Proyek industri besar apa yang dibiayai bersama oleh pemerintah dan modal swasta?", "industrial subsidy", "private capital", "co-financing"),
        q(134, "I", "What new developments concern critical infrastructure and strategic supply chains?", "Perkembangan baru apa yang menyangkut infrastruktur kritis dan rantai pasok strategis?", "supply chain", "subsea cable", "strategic reserve", "critical infrastructure"),
        q(135, "I", "What industrial developments could significantly change productivity and production costs?", "Perkembangan industri apa yang berpotensi mengubah produktivitas dan biaya produksi secara signifikan?", "productivity", "unit cost", "economies of scale"),
        // J. Academic Research, Economic History & Institutions (136-150) — zero VOC/culture
        q(136, "J", "What new academic research examines political economy and institutional economics?", "Riset akademik baru apa yang mengkaji ekonomi politik dan ekonomi institusional?", "political economy", "institutional economics", "working paper", "nber"),
        q(137, "J", "What new research concerns public finance, taxation, and fiscal federalism?", "Riset baru apa yang membahas keuangan publik, perpajakan, dan federalisme fiskal?", "public finance", "tax incidence", "fiscal federalism", "taxation"),
        q(138, "J", "What new research examines central banking, monetary policy, and financial institutions?", "Riset baru apa yang meneliti bank sentral, kebijakan moneter, dan lembaga keuangan?", "central banking", "monetary transmission", "financial intermediation"),
        q(139, "J", "What new studies examine public choice, corruption, and bureaucratic incentives?", "Studi baru apa yang mengkaji public choice, korupsi, dan insentif birokrasi?", "public choice", "bureaucracy", "corruption", "rent seeking"),
        q(140, "J", "What research examines property rights, land taxation, and economic development?", "Riset apa yang meneliti hak kepemilikan, pajak tanah, dan pembangunan ekonomi?", "property rights", "land value tax", "georgism", "development economics"),
        q(141, "J", "What new research examines corporations, ownership, and corporate governance?", "Riset baru apa yang meneliti korporasi, struktur kepemilikan, dan tata kelola perusahaan?", "corporate governance", "shareholder", "ownership structure"),
        q(142, "J", "What academic work examines long-run institutional design and its economic consequences?", "Karya akademik apa yang mengkaji desain institusi jangka panjang dan konsekuensi ekonominya?", "institutional design", "state capacity", "rule of law", "long-run growth"),
        q(143, "J", "What new historical economic research examines the evolution of corporations, monopolies, and market regulation?", "Riset sejarah ekonomi baru apa yang mengkaji evolusi korporasi modern, monopoli, dan regulasi pasar?", "economic history", "corporate history", "monopoly", "market regulation"),
        q(144, "J", "What research examines the New Deal, American federalism, and public investment?", "Riset apa yang mengkaji New Deal, federalisme Amerika, dan investasi publik?", "new deal", "american federalism", "public investment", "fiscal history"),
        q(145, "J", "What new research examines industrialization, productivity, and technological progress?", "Riset baru apa yang mengkaji industrialisasi, produktivitas, dan kemajuan teknologi?", "industrialization", "total factor productivity", "technological progress"),
        q(146, "J", "What studies examine the relationship between financial development and real economic productivity?", "Studi apa yang menguji hubungan antara perkembangan sektor keuangan dan produktivitas ekonomi riil?", "financialization", "credit allocation", "real economy"),
        q(147, "J", "What research examines labor markets, inequality, and social protection?", "Riset apa yang meneliti pasar tenaga kerja, ketimpangan, dan sistem perlindungan sosial?", "labor market", "wage", "inequality", "welfare state"),
        q(148, "J", "What new academic research examines state capacity and institutional performance?", "Riset akademik baru apa yang mengukur kapasitas negara dan kinerja kelembagaan?", "state capacity", "administrative capacity", "fiscal capacity"),
        q(149, "J", "What historical cases provide useful explanations for current economic and political developments?", "Kasus sejarah ekonomi mana yang memberi penjelasan mekanisme berguna untuk dinamika ekonomi-politik saat ini?", "historical case", "financial crisis history", "monetary history"),
        q(150, "J", "What important academic debates, theories, or empirical findings have recently changed how scholars understand an existing problem?", "Debat akademik, teori, atau temuan empiris penting apa yang baru-baru ini mengubah pemahaman ilmuwan terhadap persoalan lama?", "empirical", "meta-analysis", "causal inference", "academic debate")
    )

    fun matchBestQuestion(text: String, categoryHint: String? = null): Pair<PermanentQuestionItem, Double> {
        val lower = text.lowercase()
        var best = all150.first()
        var bestScore = -1.0
        for (item in all150) {
            val hits = item.keywords.count { lower.contains(it) }
            var score = hits * 1.5
            if (categoryHint != null && item.categoryCode == categoryHint) {
                score += 1.6
            }
            if (score > bestScore) {
                bestScore = score
                best = item
            }
        }
        return best to bestScore
    }

    fun classifyTechStage(title: String, excerpt: String): TechProjectStage {
        val blob = "$title $excerpt".lowercase()
        return when {
            listOf("rumor", "reportedly", "could build", "speculat", "unconfirmed").any { blob.contains(it) } ->
                TechProjectStage.SPECULATIVE
            listOf("generally available", "shipping now", "commercial release", "now available", "ga release").any { blob.contains(it) } ->
                TechProjectStage.COMMERCIAL_RELEASE
            listOf("pilot program", "pilot deployment", "field trial").any { blob.contains(it) } ->
                TechProjectStage.PILOT
            listOf("beta", "preview", "testing", "benchmark", "evaluation").any { blob.contains(it) } ->
                TechProjectStage.TESTING
            listOf("prototype", "demonstration", "demo", "proof of concept", "experimental").any { blob.contains(it) } ->
                TechProjectStage.PROTOTYPE
            listOf("under development", "building", "construction", "roadmap", "r&d").any { blob.contains(it) } ->
                TechProjectStage.IN_DEVELOPMENT
            else -> TechProjectStage.ANNOUNCED
        }
    }
}
