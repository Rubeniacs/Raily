from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class MonitoringQuestionDef:
    code: str  # Q001..Q150
    number: int  # 1..150
    category_code: str  # A..J
    category_id: str
    category_en: str
    question_id: str
    question_en: str
    default_section: str  # WORLD_TODAY | LEGISLATIVE_WATCH | SCIENCE_TODAY | TECH_BUILDING | ECONOMY_CAPITAL | GLOBAL_DEV | RESEARCH_DESK | STILL_DEVELOPING
    domain_type: str  # LEGISLATION | REGULATION | MACRO_POLICY | TECH_PROJECT | SCIENCE | INDUSTRY | ACADEMIC
    keywords: tuple[str, ...]


CATEGORY_META: dict[str, tuple[str, str, str, str]] = {
    # code -> (category_id, category_en, default_section, domain_type)
    "A": (
        "Amerika Serikat — Kongres & Legislasi",
        "United States — Congress & Legislation",
        "LEGISLATIVE_WATCH",
        "LEGISLATION",
    ),
    "B": (
        "Amerika Serikat — Eksekutif, Regulasi & Keuangan",
        "United States — Executive Government, Regulation & Finance",
        "ECONOMY_CAPITAL",
        "REGULATION",
    ),
    "C": (
        "Indonesia — Legislasi & Pemerintahan",
        "Indonesia — Legislation & Government",
        "LEGISLATIVE_WATCH",
        "LEGISLATION",
    ),
    "D": (
        "Indonesia — Keuangan Publik & Pembangunan Daerah",
        "Indonesia — Public Finance & Regional Development",
        "ECONOMY_CAPITAL",
        "MACRO_POLICY",
    ),
    "E": (
        "Tiongkok — PKT, Pemerintahan & Ekonomi Politik",
        "China — CCP, Government & Political Economy",
        "LEGISLATIVE_WATCH",
        "MACRO_POLICY",
    ),
    "F": (
        "Ekonomi Politik Internasional & Lembaga Global",
        "International Political Economy & Global Institutions",
        "GLOBAL_DEV",
        "MACRO_POLICY",
    ),
    "G": (
        "Perusahaan Teknologi & Proyek yang Sedang Dibangun",
        "Technology Companies & What They Are Building",
        "TECH_BUILDING",
        "TECH_PROJECT",
    ),
    "H": (
        "Penemuan Ilmiah & Terobosan Riset",
        "Scientific Discoveries & Research Breakthroughs",
        "SCIENCE_TODAY",
        "SCIENCE",
    ),
    "I": (
        "Industri, Energi, Infrastruktur & Transformasi Ekonomi",
        "Industry, Energy, Infrastructure & Economic Transformation",
        "ECONOMY_CAPITAL",
        "INDUSTRY",
    ),
    "J": (
        "Riset Akademik, Sejarah Ekonomi & Institusi",
        "Academic Research, Economic History & Institutions",
        "RESEARCH_DESK",
        "ACADEMIC",
    ),
}

MONITORED_TECH_COMPANIES: tuple[str, ...] = (
    "OpenAI",
    "Google",
    "Alphabet",
    "DeepMind",
    "Microsoft",
    "Anthropic",
    "Meta",
    "Amazon",
    "AWS",
    "Apple",
    "NVIDIA",
    "AMD",
    "Intel",
    "TSMC",
    "Samsung",
    "Huawei",
    "Alibaba",
    "Tencent",
    "ByteDance",
    "Tesla",
    "xAI",
)

# (number, category_code, question_en, question_id, keywords)
_RAW_150_QUESTIONS: tuple[tuple[int, str, str, str, tuple[str, ...]], ...] = (
    # A. UNITED STATES — CONGRESS & LEGISLATION (1-15)
    (1, "A", "What new bills were introduced in the US House of Representatives and Senate?", "RUU baru apa yang diperkenalkan di DPR (House) dan Senat Amerika Serikat?", ("bill", "introduced", "house", "senate", "congress", "h.r.", "s.")),
    (2, "A", "Which bills entered committee review, hearings, markups, or amendment procedures?", "RUU mana yang masuk peninjauan komite, dengar pendapat, markup, atau prosedur amendemen?", ("committee", "hearing", "markup", "amendment", "subcommittee", "congress")),
    (3, "A", "Which bills passed the House or Senate?", "RUU mana yang telah disetujui oleh House of Representatives atau Senat AS?", ("passed house", "passed senate", "vote", "roll call", "passage", "congress")),
    (4, "A", "Which bills were enacted, vetoed, withdrawn, or stalled?", "RUU mana yang resmi disahkan menjadi undang-undang, diveto, ditarik, atau mandek?", ("enacted", "public law", "signed into law", "veto", "stalled", "congress")),
    (5, "A", "What substantive amendments changed pending legislation?", "Amendemen substantif apa yang mengubah isi rancangan undang-undang yang sedang dibahas?", ("amendment", "substitute", "manager's amendment", "legislation", "congress")),
    (6, "A", "What new proposals concern federal taxation, government spending, and appropriations?", "Usulan baru apa yang menyangkut perpajakan federal, belanja pemerintah, dan alokasi anggaran (appropriations)?", ("appropriations", "tax", "spending", "ways and means", "finance committee", "fiscal")),
    (7, "A", "What is happening with federal budget negotiations, continuing resolutions, and government shutdown risks?", "Bagaimana perkembangan negosiasi anggaran federal, continuing resolution, dan risiko penutupan pemerintahan?", ("budget", "continuing resolution", "shutdown", "debt ceiling", "reconciliation")),
    (8, "A", "What new congressional investigations and oversight hearings are taking place?", "Investigasi dan dengar pendapat pengawasan baru apa yang sedang dijalankan Kongres AS?", ("oversight", "investigation", "subpoena", "testimony", "hearing", "inspector general")),
    (9, "A", "What new CRS, CBO, and GAO reports reveal about federal policies?", "Apa temuan laporan terbaru dari CRS, CBO, dan GAO mengenai kebijakan federal AS?", ("cbo", "gao", "crs", "congressional budget office", "government accountability")),
    (10, "A", "What new proposals concern federalism and the distribution of federal and state authority?", "Usulan baru apa yang memengaruhi federalisme dan pembagian kewenangan pemerintah federal serta negara bagian?", ("federalism", "state authority", "preemption", "intergovernmental", "governor")),
    (11, "A", "What federal projects are being funded through congressional appropriations and district-directed spending?", "Proyek federal apa yang dibiayai melalui appropriations Kongres dan belanja terarah distrik?", ("earmark", "community project funding", "district", "appropriations", "grant")),
    (12, "A", "What changes are being proposed to federal procurement and contracting?", "Perubahan apa yang diusulkan terhadap sistem pengadaan dan kontrak pemerintah federal?", ("procurement", "federal contracting", "far", "defense acquisition", "contractor")),
    (13, "A", "What new legislation concerns competition, monopolies, and corporate regulation?", "Legislasi baru apa yang mengatur persaingan usaha, monopoli, dan regulasi korporasi?", ("antitrust", "monopoly", "competition", "corporate governance", "merger")),
    (14, "A", "What significant changes concern immigration, labor, and social protection legislation?", "Perubahan signifikan apa yang terjadi pada legislasi imigrasi, ketenagakerjaan, dan perlindungan sosial?", ("immigration", "labor", "social security", "medicare", "medicaid", "workforce")),
    (15, "A", "What new legislation affects technology, AI, semiconductors, and scientific research?", "Legislasi baru apa yang berdampak pada teknologi, kecerdasan buatan, semikonduktor, dan riset ilmiah?", ("ai bill", "chips", "semiconductor", "science funding", "nsf", "technology legislation")),
    # B. UNITED STATES — EXECUTIVE GOVERNMENT, REGULATION & FINANCE (16-30)
    (16, "B", "What new presidential executive orders or memoranda were issued?", "Executive order atau memorandum presiden baru apa yang diterbitkan Gedung Putih?", ("executive order", "presidential memorandum", "proclamation", "white house")),
    (17, "B", "What proposed and final rules appeared in the Federal Register?", "Rancangan regulasi (proposed rule) dan regulasi final apa yang terbit di Federal Register?", ("federal register", "proposed rule", "final rule", "rulemaking", "cfr")),
    (18, "B", "Which existing federal regulations were amended, repealed, or made effective?", "Regulasi federal yang sudah ada mana yang diubah, dicabut, atau mulai berlaku efektif?", ("effective date", "repeal", "amended rule", "oira", "deregulation", "federal register")),
    (19, "B", "What significant actions were taken by the SEC, FTC, FCC, FDIC, OCC, EPA, and other federal agencies?", "Tindakan penting apa yang diambil oleh SEC, FTC, FCC, FDIC, OCC, EPA, dan lembaga federal lainnya?", ("sec", "ftc", "fcc", "fdic", "occ", "epa", "enforcement", "consent decree")),
    (20, "B", "What is changing in administrative law and the authority of federal agencies?", "Apa yang berubah dalam hukum administrasi negara dan kewenangan lembaga federal AS?", ("administrative law", "chevron", "loper bright", "agency authority", "apa")),
    (21, "B", "What did the Federal Reserve announce or implement?", "Apa yang diumumkan atau diterapkan oleh Federal Reserve?", ("federal reserve", "fomc", "powell", "fed funds", "monetary policy")),
    (22, "B", "What changed in the Federal Reserve balance sheet, reserves, repo markets, and liquidity operations?", "Apa yang berubah pada neraca Federal Reserve, cadangan perbankan, pasar repo, dan operasi likuiditas?", ("balance sheet", "quantitative tightening", "repo", "reverse repo", "bank reserves", "fred")),
    (23, "B", "What is happening with US Treasury debt issuance, auctions, and yields?", "Bagaimana perkembangan penerbitan utang US Treasury, lelang obligasi, dan imbal hasilnya?", ("treasury", "auction", "yield", "t-bill", "refunding", "sovereign bond")),
    (24, "B", "What is happening with federal debt, deficits, and interest expenditure?", "Bagaimana perkembangan utang federal, defisit fiskal, dan beban bunga utang AS?", ("federal deficit", "national debt", "interest expense", "treasury statement", "cbo")),
    (25, "B", "What new developments affect commercial banks, regional banks, and credit allocation?", "Perkembangan baru apa yang memengaruhi bank komersial, bank regional, dan alokasi kredit?", ("commercial bank", "regional bank", "credit", "capital requirement", "basel", "loan")),
    (26, "B", "What is happening in municipal bonds and local-government financing?", "Bagaimana perkembangan obligasi daerah (municipal bonds) dan pembiayaan pemerintah lokal AS?", ("municipal bond", "muni", "local government", "county budget", "city finance")),
    (27, "B", "What new financial regulations affect banking, capital markets, and financial technology?", "Regulasi keuangan baru apa yang memengaruhi perbankan, pasar modal, dan teknologi finansial?", ("financial regulation", "capital markets", "fintech", "stablecoin", "clearing", "sec")),
    (28, "B", "What significant developments affect the dollar and international financial liquidity?", "Perkembangan signifikan apa yang memengaruhi dolar AS dan likuiditas keuangan internasional?", ("dollar", "fx swap", "international liquidity", "cross-border", "eurodollar")),
    (29, "B", "What new federal programs support infrastructure, small businesses, and local economic development?", "Program federal baru apa yang mendukung infrastruktur, usaha kecil, dan pembangunan ekonomi lokal?", ("infrastructure grant", "sba", "economic development", "dot", "doe", "federal program")),
    (30, "B", "What important judicial decisions change the interpretation or implementation of federal policies?", "Putusan pengadilan penting apa yang mengubah penafsiran atau pelaksanaan kebijakan federal?", ("supreme court", "federal court", "injunction", "ruling", "circuit court", "judicial")),
    # C. INDONESIA — LEGISLATION & GOVERNMENT (31-45)
    (31, "C", "What new bills entered the DPR and Prolegnas?", "RUU baru apa yang masuk ke DPR RI dan Prolegnas?", ("dpr", "prolegnas", "ruu", "rancangan undang-undang", "legislasi")),
    (32, "C", "Which bills are undergoing committee discussions, hearings, and amendments?", "RUU mana yang sedang dibahas di komisi/Baleg DPR, rapat dengar pendapat, atau tahap perubahan?", ("baleg", "komisi dpr", "rdpu", "dim", "pembahasan ruu")),
    (33, "C", "Which bills passed DPR or completed the legislative process?", "RUU mana yang disahkan dalam paripurna DPR atau menyelesaikan proses legislasi?", ("paripurna", "disahkan dpr", "undang-undang", "pengesahan")),
    (34, "C", "What new Undang-Undang, Perppu, Peraturan Pemerintah, and Peraturan Presiden were issued?", "Undang-Undang, Perppu, Peraturan Pemerintah (PP), dan Peraturan Presiden (Perpres) baru apa yang diterbitkan?", ("perppu", "peraturan pemerintah", "perpres", "jdih", "setneg", "undang-undang")),
    (35, "C", "What new ministerial regulations were issued?", "Peraturan Menteri (Permen/PMK) baru apa yang diterbitkan kementerian terkait?", ("permen", "pmk", "peraturan menteri", "kementerian", "kemenkeu")),
    (36, "C", "Which existing laws and regulations were amended, revoked, or replaced?", "Undang-undang atau regulasi lama mana yang diubah, dicabut, atau digantikan?", ("dicabut", "perubahan atas", "revisi uu", "amendemen", "regulasi")),
    (37, "C", "What significant Constitutional Court and Supreme Court decisions affect public policy?", "Putusan penting Mahkamah Konstitusi (MK) dan Mahkamah Agung (MA) apa yang memengaruhi kebijakan publik?", ("mahkamah konstitusi", "putusan mk", "mahkamah agung", "judicial review", "uji materi")),
    (38, "C", "What new government policies affect investment and business licensing?", "Kebijakan pemerintah baru apa yang memengaruhi investasi dan perizinan berusaha di Indonesia?", ("investasi", "oss", "bkpm", "perizinan", "hilirisasi", "indonesia")),
    (39, "C", "What changes affect customs, imports, exports, and international trade?", "Perubahan apa yang terjadi pada kepabeanan, impor, ekspor, dan perdagangan internasional Indonesia?", ("bea cukai", "ekspor", "impor", "tarif", "kemendag", "perdagangan")),
    (40, "C", "What is changing in BUMN governance and Danantara?", "Apa yang berubah dalam tata kelola BUMN dan operasional Danantara?", ("bumn", "danantara", "holding bumn", "sovereign", "dividen negara")),
    (41, "C", "What new government procurement and public contracting policies were introduced?", "Kebijakan pengadaan barang/jasa pemerintah dan kontrak publik baru apa yang diterapkan?", ("lkpp", "e-katalog", "pengadaan pemerintah", "tender", "kpbu")),
    (42, "C", "What new government policies affect land ownership, property rights, and land administration?", "Kebijakan pemerintah baru apa yang memengaruhi kepemilikan tanah, hak properti, dan administrasi pertanahan?", ("atr/bpn", "sertifikat tanah", "hak guna", "agraria", "pertanahan", "njop")),
    (43, "C", "What is happening with KPK, BPK, BPKP, and public-sector accountability?", "Bagaimana perkembangan di KPK, BPK, BPKP, dan akuntabilitas sektor publik Indonesia?", ("kpk", "bpk", "bpkp", "audit negara", "akuntabilitas", "korupsi")),
    (44, "C", "What changes affect ministries, state institutions, and the distribution of administrative authority?", "Perubahan apa yang memengaruhi kementerian, lembaga negara, dan pembagian kewenangan administratif?", ("kementerian", "kelembagaan", "kewenangan", "birokrasi", "pan-rb")),
    (45, "C", "What new government policies affect education, universities, and public services?", "Kebijakan pemerintah baru apa yang memengaruhi pendidikan, perguruan tinggi negeri, dan layanan publik?", ("pendidikan", "ptn", "ukt", "layanan publik", "kesehatan", "bpjs")),
    # D. INDONESIA — PUBLIC FINANCE & REGIONAL DEVELOPMENT (46-60)
    (46, "D", "What changed in APBN revenue, expenditure, deficits, and financing?", "Apa yang berubah pada penerimaan, belanja, defisit, dan pembiayaan APBN?", ("apbn", "kemenkeu", "defisit fiskal", "penerimaan negara", "belanja negara")),
    (47, "D", "What new tax policies affect central and regional government revenue?", "Kebijakan pajak baru apa yang memengaruhi penerimaan pemerintah pusat dan daerah?", ("pajak", "djp", "ppn", "pph", "pbb", "coretax", "tax ratio")),
    (48, "D", "What is happening with DAU, DAK, and DBH allocations?", "Bagaimana perkembangan alokasi Dana Alokasi Umum (DAU), DAK, dan Dana Bagi Hasil (DBH)?", ("dau", "dak", "dbh", "tkd", "transfer ke daerah")),
    (49, "D", "What changes affect fiscal decentralization and regional autonomy?", "Perubahan apa yang memengaruhi desentralisasi fiskal dan otonomi daerah di Indonesia?", ("hkpd", "desentralisasi fiskal", "otonomi daerah", "pemda")),
    (50, "D", "What new Perda and regional fiscal policies are being introduced?", "Peraturan Daerah (Perda) dan kebijakan fiskal daerah baru apa yang sedang diperkenalkan?", ("perda", "retribusi daerah", "pajak daerah", "dprd")),
    (51, "D", "Which regional governments are experiencing significant changes in PAD?", "Pemerintah daerah mana yang mengalami perubahan signifikan pada Pendapatan Asli Daerah (PAD)?", ("pad", "pendapatan asli daerah", "kapasitas fiskal daerah")),
    (52, "D", "What is happening with APBD allocations and regional expenditure priorities?", "Bagaimana perkembangan alokasi APBD dan prioritas belanja pemerintah daerah?", ("apbd", "belanja modal daerah", "silpa", "anggaran daerah")),
    (53, "D", "What new developments concern regional development banks, including Bank Sumsel Babel?", "Perkembangan baru apa yang menyangkut Bank Pembangunan Daerah (BPD), termasuk Bank Sumsel Babel?", ("bank sumsel babel", "bpd", "bank daerah", "ojk", "kredit daerah")),
    (54, "D", "What new municipal and provincial infrastructure projects are being financed?", "Proyek infrastruktur kota dan provinsi baru apa yang sedang dibiayai di Indonesia?", ("infrastruktur daerah", "jalan tol", "pelabuhan", "bandara", "proyek strategis")),
    (55, "D", "What is happening with public transportation investment and service delivery?", "Bagaimana perkembangan investasi dan penyelenggaraan transportasi publik di Indonesia?", ("transportasi publik", "lrt", "mrt", "kereta", "brt", "kemenhub")),
    (56, "D", "What changes affect Indonesian energy, electricity, and natural-resource policy?", "Perubahan apa yang memengaruhi kebijakan energi, kelistrikan, dan sumber daya alam Indonesia?", ("pln", "esdm", "listrik", "batu bara", "nikel", "subsidi energi", "royalti")),
    (57, "D", "What new waste-management and water-infrastructure initiatives are emerging?", "Inisiatif baru apa yang muncul dalam pengelolaan sampah dan infrastruktur air bersih?", ("pengelolaan sampah", "pltsa", "air bersih", "pdam", "sanitasi", "limbah")),
    (58, "D", "What is happening with Indonesian public debt and government bond markets?", "Bagaimana perkembangan utang publik Indonesia dan pasar Surat Berharga Negara (SBN)?", ("sbn", "sun", "sukuk", "utang negara", "djppr", "bank indonesia")),
    (59, "D", "What new developments affect UMKM financing and cooperatives?", "Perkembangan baru apa yang memengaruhi pembiayaan UMKM dan koperasi di Indonesia?", ("umkm", "kur", "koperasi", "pembiayaan mikro")),
    (60, "D", "What important developments affect Palembang, South Sumatra, and other regional economies?", "Perkembangan struktural penting apa yang memengaruhi ekonomi Palembang, Sumatra Selatan, dan daerah lainnya?", ("palembang", "sumatra selatan", "sumsel", "bps", "ekonomi regional")),
    # E. CHINA — CCP, GOVERNMENT & POLITICAL ECONOMY (61-75)
    (61, "E", "What significant decisions or directives emerged from the CCP and Politburo?", "Keputusan atau arahan penting apa yang keluar dari PKT dan Politburo?", ("politburo", "ccp", "communist party", "xi jinping", "directive", "china")),
    (62, "E", "What new Central Committee policies were announced?", "Kebijakan baru apa yang diumumkan oleh Komite Sentral PKT?", ("central committee", "plenum", "communique", "five-year plan", "china")),
    (63, "E", "What new State Council decisions and administrative regulations were issued?", "Keputusan dan peraturan administratif baru apa yang diterbitkan State Council Tiongkok?", ("state council", "beijing", "administrative regulation", "li qiang", "china")),
    (64, "E", "What new laws and amendments are being considered by the National People's Congress?", "Undang-undang dan amendemen baru apa yang dibahas oleh National People's Congress (NPC)?", ("national people's congress", "npc", "standing committee", "china law")),
    (65, "E", "What is happening with China's industrial policy and manufacturing strategy?", "Bagaimana perkembangan kebijakan industri dan strategi manufaktur Tiongkok?", ("ndrc", "miit", "industrial policy", "manufacturing", "new quality productive forces", "china")),
    (66, "E", "What sectors are receiving significant state investment and policy support?", "Sektor mana yang menerima investasi negara dan dukungan kebijakan besar di Tiongkok?", ("state investment", "subsidy", "strategic sector", "ev", "battery", "china")),
    (67, "E", "What is happening with Chinese SOEs and state-owned enterprise restructuring?", "Bagaimana perkembangan BUMN Tiongkok (SOE) dan restrukturisasi perusahaan milik negara?", ("sasac", "chinese soe", "state-owned enterprise", "restructuring", "china")),
    (68, "E", "What is the PBOC doing with interest rates, liquidity, and monetary policy?", "Apa langkah People's Bank of China (PBOC) terkait suku bunga, likuiditas, dan kebijakan moneter?", ("pboc", "lpr", "rrr", "yuan", "renminbi", "china monetary")),
    (69, "E", "What is happening with local-government debt and local-government financing vehicles?", "Bagaimana perkembangan utang pemerintah daerah Tiongkok dan LGFV?", ("lgfv", "local government debt", "provincial debt", "bond swap", "china")),
    (70, "E", "What is happening with China's property market and financial institutions?", "Bagaimana perkembangan sektor properti dan lembaga keuangan Tiongkok?", ("china property", "real estate", "developer", "mortgage", "china bank")),
    (71, "E", "What new developments affect Chinese semiconductor and AI capabilities?", "Perkembangan baru apa yang memengaruhi kapabilitas semikonduktor dan AI Tiongkok?", ("smic", "huawei", "china semiconductor", "china ai", "big fund", "chip")),
    (72, "E", "What is changing in China's trade, export controls, and foreign investment regulations?", "Apa yang berubah pada kebijakan perdagangan, kontrol ekspor, dan regulasi investasi asing Tiongkok?", ("mofcom", "export control", "tariff", "foreign investment", "china trade")),
    (73, "E", "What new developments concern provincial governments and regional development?", "Perkembangan baru apa yang menyangkut pemerintah provinsi dan pembangunan regional Tiongkok?", ("guangdong", "jiangsu", "zhejiang", "shanghai", "provincial government", "china")),
    (74, "E", "What is happening with China's infrastructure, energy, and electricity markets?", "Bagaimana perkembangan infrastruktur, energi, dan pasar ketenagalistrikan Tiongkok?", ("state grid", "china energy", "nuclear china", "solar", "infrastructure china")),
    (75, "E", "What new developments affect China's economic relationships with Indonesia, ASEAN, and the rest of the world?", "Perkembangan baru apa yang memengaruhi hubungan ekonomi Tiongkok dengan Indonesia, ASEAN, dan dunia?", ("china asean", "china indonesia", "belt and road", "bri", "trade surplus")),
    # F. INTERNATIONAL POLITICAL ECONOMY & GLOBAL INSTITUTIONS (76-90)
    (76, "F", "What significant decisions were made by ASEAN?", "Keputusan penting apa yang dihasilkan oleh ASEAN?", ("asean", "southeast asia", "rcep", "regional integration")),
    (77, "F", "What new developments affect international trade agreements and WTO rules?", "Perkembangan baru apa yang memengaruhi perjanjian dagang internasional dan aturan WTO?", ("wto", "trade agreement", "tariff", "dispute settlement", "trade policy")),
    (78, "F", "What is happening with IMF, World Bank, and BIS policies?", "Bagaimana perkembangan kebijakan IMF, World Bank, dan Bank for International Settlements (BIS)?", ("imf", "world bank", "bis", "sdr", "structural reform", "global economy")),
    (79, "F", "What significant changes affect international development financing?", "Perubahan signifikan apa yang terjadi pada pembiayaan pembangunan internasional?", ("adb", "aiib", "development finance", "concessional loan", "multilateral")),
    (80, "F", "What is happening with India's economic reforms and RBI monetary policy?", "Bagaimana perkembangan reformasi ekonomi India dan kebijakan moneter RBI?", ("india", "rbi", "reserve bank of india", "new delhi", "pli")),
    (81, "F", "What significant developments affect Japan, South Korea, and Taiwan?", "Perkembangan signifikan apa yang memengaruhi Jepang, Korea Selatan, dan Taiwan?", ("boj", "japan", "south korea", "taiwan", "yen", "bank of korea")),
    (82, "F", "What new developments affect international investment and FDI flows?", "Perkembangan baru apa yang memengaruhi arus investasi internasional dan FDI?", ("fdi", "foreign direct investment", "capital flow", "unctad", "oecd")),
    (83, "F", "What is happening with global energy, oil, and natural-gas markets?", "Bagaimana perkembangan pasar energi global, minyak bumi, dan gas alam?", ("opec", "crude oil", "lng", "natural gas", "iea", "energy market")),
    (84, "F", "What is changing in critical-mineral supply chains?", "Apa yang berubah pada rantai pasok mineral kritis global?", ("critical minerals", "lithium", "cobalt", "rare earth", "nickel", "copper")),
    (85, "F", "What new developments affect international shipping and logistics?", "Perkembangan baru apa yang memengaruhi pelayaran internasional dan logistik global?", ("shipping", "container", "suez", "panama canal", "freight", "port", "logistics")),
    (86, "F", "What is happening with international sanctions and financial restrictions?", "Bagaimana perkembangan sanksi internasional dan pembatasan sistem keuangan global?", ("sanctions", "ofac", "swift", "export restriction", "asset freeze")),
    (87, "F", "What significant developments affect oil-dependent economies and resource-rich states?", "Perkembangan signifikan apa yang memengaruhi negara pengekspor minyak dan negara kaya sumber daya alam?", ("saudi", "uae", "sovereign wealth fund", "resource curse", "commodity exporter")),
    (88, "F", "What is happening with global sovereign debt and fiscal sustainability?", "Bagaimana perkembangan utang negara global dan keberlanjutan fiskal lintas negara?", ("sovereign debt", "debt restructuring", "paris club", "bond yield", "fiscal sustainability")),
    (89, "F", "What new international policies affect taxation and cross-border capital?", "Kebijakan internasional baru apa yang memengaruhi perpajakan global dan arus modal lintas batas?", ("oecd pillar two", "global minimum tax", "cross-border tax", "capital controls")),
    (90, "F", "What important institutional or economic changes are occurring outside the major global powers?", "Perubahan institusional atau ekonomi penting apa yang berlangsung di negara di luar kekuatan utama global?", ("latin america", "africa", "european union", "ecb", "uk", "emerging market")),
    # G. TECHNOLOGY COMPANIES & WHAT THEY ARE BUILDING (91-105)
    (91, "G", "What new products, technologies, or major projects are these companies developing?", "Produk, teknologi, atau proyek besar baru apa yang sedang dikembangkan perusahaan teknologi utama?", ("openai", "google", "microsoft", "anthropic", "meta", "amazon", "apple", "nvidia", "tesla", "xai", "project")),
    (92, "G", "What are their latest AI model and AI agent developments?", "Apa perkembangan terbaru model AI dan sistem agen AI dari perusahaan-perusahaan tersebut?", ("llm", "ai model", "agent", "reasoning", "multimodal", "openai", "anthropic", "deepmind", "meta ai")),
    (93, "G", "What new hardware, processors, chips, and semiconductor architectures are they building?", "Perangkat keras, prosesor, cip, dan arsitektur semikonduktor baru apa yang sedang mereka bangun?", ("gpu", "tpu", "chip", "processor", "nvidia", "amd", "intel", "tsmc", "samsung", "blackwell", "nm")),
    (94, "G", "What new data centers, cloud infrastructure, and computing facilities are being constructed?", "Pusat data, infrastruktur cloud, dan fasilitas komputasi baru apa yang sedang dibangun?", ("data center", "cloud", "aws", "azure", "supercomputer", "cluster", "compute")),
    (95, "G", "What are they developing in robotics, autonomous systems, and industrial automation?", "Apa yang mereka kembangkan di bidang robotika, sistem otonom, dan otomasi industri?", ("robotics", "humanoid", "autonomous", "waymo", "optimus", "automation")),
    (96, "G", "What new operating systems, software platforms, and developer tools are under development?", "Sistem operasi, platform perangkat lunak, dan alat pengembang baru apa yang sedang dikembangkan?", ("operating system", "sdk", "compiler", "developer platform", "open weights", "framework")),
    (97, "G", "What are they building in consumer electronics and next-generation computing devices?", "Apa yang sedang dibangun pada elektronik konsumen dan perangkat komputasi generasi berikutnya?", ("apple", "wearable", "ar glasses", "spatial computing", "device", "silicon")),
    (98, "G", "What new research projects concern quantum computing?", "Proyek riset baru apa yang berfokus pada komputasi kuantum?", ("quantum", "qubit", "error correction", "willow", "majorana", "ibm quantum")),
    (99, "G", "What new technologies are being developed for energy efficiency and computing infrastructure?", "Teknologi baru apa yang dikembangkan untuk efisiensi energi dan pendinginan infrastruktur komputasi?", ("liquid cooling", "photonics", "interconnect", "power efficiency", "nuclear data center")),
    (100, "G", "What major research laboratories and internal R&D programs are expanding?", "Laboratorium riset besar dan program R&D internal mana yang sedang diperluas?", ("research lab", "r&d", "deepmind", "fair", "microsoft research", "apple ml")),
    (101, "G", "What new acquisitions, strategic investments, partnerships, and joint ventures are taking place?", "Akuisisi, investasi strategis, kemitraan, dan usaha patungan baru apa yang berlangsung?", ("acquisition", "partnership", "joint venture", "investment", "foundry", "deal")),
    (102, "G", "What new patents, technical demonstrations, and engineering breakthroughs reveal potential future products?", "Paten, demonstrasi teknis, dan terobosan rekayasa baru apa yang mengisyaratkan produk masa depan?", ("patent", "benchmark", "technical report", "demo", "architecture", "prototype")),
    (103, "G", "What major capital expenditure plans are these companies announcing?", "Rencana belanja modal (capex) besar apa yang diumumkan perusahaan teknologi?", ("capex", "capital expenditure", "10-k", "10-q", "sec filing", "billion")),
    (104, "G", "What are these companies hiring researchers and engineers to build, and what capabilities do those hiring patterns indicate?", "Untuk proyek dan kapabilitas apa perusahaan teknologi merekrut peneliti serta insinyur kunci?", ("hiring", "research scientist", "engineering team", "talent", "lab")),
    (105, "G", "What technologies are these companies publicly demonstrating, testing, or preparing to commercialize?", "Teknologi apa yang sedang didemonstrasikan secara publik, diuji, atau disiapkan untuk komersialisasi?", ("pilot", "preview", "beta", "commercial release", "deployment", "rollout")),
    # H. SCIENTIFIC DISCOVERIES & RESEARCH BREAKTHROUGHS (106-120)
    (106, "H", "What significant new scientific discoveries were published today?", "Penemuan ilmiah penting baru apa yang dipublikasikan hari ini?", ("discovery", "nature", "science", "pnas", "arxiv", "journal", "study")),
    (107, "H", "What new discoveries are emerging in physics and fundamental science?", "Penemuan baru apa yang muncul di bidang fisika dan ilmu pengetahuan fundamental?", ("physics", "cern", "particle", "condensed matter", "superconductor", "hep", "quant-ph")),
    (108, "H", "What new findings concern biology, genetics, molecular biology, and cellular mechanisms?", "Temuan baru apa yang menyangkut biologi, genetika, biologi molekuler, dan mekanisme seluler?", ("biology", "crispr", "genome", "protein", "cell", "biorxiv", "molecular")),
    (109, "H", "What new medical research concerns diseases, treatments, diagnostics, and drug development?", "Riset medis baru apa yang menyangkut penyakit, terapi, diagnostik, dan pengembangan obat?", ("clinical trial", "medicine", "therapy", "vaccine", "cancer", "medrxiv", "nih")),
    (110, "H", "What new discoveries concern neuroscience, cognition, and the human brain?", "Penemuan baru apa yang menyangkut neurosains, kognisi, dan otak manusia?", ("neuroscience", "brain", "cognition", "neural", "synapse", "memory")),
    (111, "H", "What new research concerns chemistry, materials science, and molecular engineering?", "Riset baru apa yang menyangkut kimia, ilmu material, dan rekayasa molekuler?", ("chemistry", "material", "catalyst", "polymer", "alloy", "nanomaterial")),
    (112, "H", "What new developments concern mathematics and theoretical computer science?", "Perkembangan baru apa yang menyangkut matematika dan ilmu komputer teoretis?", ("mathematics", "theorem", "proof", "algorithm", "complexity", "math.", "cs.")),
    (113, "H", "What new discoveries are emerging in astronomy, astrophysics, and cosmology?", "Penemuan baru apa yang muncul dalam astronomi, astrofisika, dan kosmologi?", ("astronomy", "astrophysics", "cosmology", "black hole", "exoplanet", "galaxy", "astro-ph")),
    (114, "H", "What has been discovered through space missions, telescopes, and planetary exploration?", "Apa yang ditemukan melalui misi antariksa, teleskop, dan eksplorasi planet?", ("nasa", "esa", "jwst", "james webb", "mars", "spacecraft", "telescope")),
    (115, "H", "What new findings concern climate science, ecology, biodiversity, and environmental systems?", "Temuan baru apa yang menyangkut ilmu iklim, ekologi, keanekaragaman hayati, dan sistem lingkungan?", ("climate", "ocean", "atmosphere", "biodiversity", "ecosystem", "carbon")),
    (116, "H", "What breakthroughs concern batteries, energy storage, nuclear energy, and fusion?", "Terobosan apa yang terjadi pada baterai, penyimpanan energi, energi nuklir, dan fusi?", ("battery", "solid-state", "fusion", "plasma", "tokamak", "nuclear", "energy storage")),
    (117, "H", "What new research concerns robotics, automation, and artificial intelligence?", "Riset ilmiah baru apa yang menyangkut robotika, otomasi, dan kecerdasan buatan?", ("cs.ai", "cs.lg", "cs.ro", "machine learning", "reinforcement learning", "robotics paper")),
    (118, "H", "What new scientific findings could lead to important industrial or commercial applications?", "Temuan ilmiah baru apa yang berpotensi melahirkan aplikasi industri atau komersial penting?", ("industrial application", "fabrication", "biomanufacturing", "scalability", "breakthrough")),
    (119, "H", "What major scientific experiments produced unexpected or contradictory results?", "Eksperimen ilmiah besar mana yang menghasilkan temuan tak terduga atau bertentangan dengan teori sebelumnya?", ("anomaly", "unexpected", "contradicts", "replication", "null result", "experiment")),
    (120, "H", "What important research papers, datasets, or preprints deserve attention?", "Makalah riset, dataset, atau preprint penting apa yang layak mendapat perhatian?", ("preprint", "dataset", "arxiv", "biorxiv", "openalex", "benchmark paper")),
    # I. INDUSTRY, ENERGY, INFRASTRUCTURE & ECONOMIC TRANSFORMATION (121-135)
    (121, "I", "What new industrial facilities, factories, and manufacturing projects are being constructed?", "Fasilitas industri, pabrik, dan proyek manufaktur baru apa yang sedang dibangun?", ("factory", "manufacturing plant", "industrial park", "gigafactory", "production capacity")),
    (122, "I", "What new developments affect semiconductor manufacturing capacity?", "Perkembangan baru apa yang memengaruhi kapasitas manufaktur semikonduktor global?", ("fab", "wafer", "lithography", "asml", "packaging", "cowos", "foundry")),
    (123, "I", "What major investments are occurring in AI and data-center infrastructure?", "Investasi besar apa yang berlangsung pada infrastruktur AI dan pusat data?", ("data center investment", "hyperscaler", "ai infrastructure", "gw", "megawatt")),
    (124, "I", "What is changing in global electricity generation and grid infrastructure?", "Apa yang berubah pada pembangkitan listrik global dan infrastruktur jaringan transmisi?", ("power grid", "transmission", "electricity demand", "transformer", "substation")),
    (125, "I", "What new developments concern nuclear power, fusion, and renewable energy?", "Perkembangan baru apa yang menyangkut tenaga nuklir, fusi, dan energi terbarukan?", ("smr", "nuclear reactor", "geothermal", "solar capacity", "wind power", "renewable")),
    (126, "I", "What significant innovations affect industrial production and automation?", "Inovasi signifikan apa yang memengaruhi produksi industri dan otomasi manufaktur?", ("industrial automation", "smart factory", "cnc", "additive manufacturing", "robotics")),
    (127, "I", "What new developments affect global waste-management technology?", "Perkembangan baru apa yang memengaruhi teknologi pengelolaan limbah dan daur ulang global?", ("waste management", "recycling", "waste-to-energy", "material recovery", "landfill")),
    (128, "I", "What new infrastructure financing models are emerging?", "Model pembiayaan infrastruktur baru apa yang mulai diterapkan?", ("ppp", "project finance", "infrastructure fund", "blended finance", "green bond")),
    (129, "I", "What is happening with municipal bonds, infrastructure banks, and public banking?", "Bagaimana perkembangan obligasi daerah, bank infrastruktur, dan perbankan publik?", ("infrastructure bank", "public bank", "municipal finance", "subnational bond")),
    (130, "I", "What new developments affect construction, housing, and urban development?", "Perkembangan baru apa yang memengaruhi konstruksi, perumahan, dan tata kota?", ("housing supply", "zoning", "urban transit", "construction", "real estate supply")),
    (131, "I", "What changes affect agriculture, food production, and agricultural technology?", "Perubahan apa yang memengaruhi pertanian, produksi pangan, dan teknologi agrikultur?", ("agriculture", "fertilizer", "crop yield", "food supply", "agritech")),
    (132, "I", "What new developments affect water management and sanitation?", "Perkembangan baru apa yang memengaruhi pengelolaan air, desalinasi, dan sanitasi?", ("water infrastructure", "desalination", "sanitation", "reservoir", "water utility")),
    (133, "I", "What major industrial projects are being funded by governments and private capital?", "Proyek industri besar apa yang dibiayai bersama oleh pemerintah dan modal swasta?", ("industrial subsidy", "private capital", "co-financing", "megaproject")),
    (134, "I", "What new developments concern critical infrastructure and strategic supply chains?", "Perkembangan baru apa yang menyangkut infrastruktur kritis dan rantai pasok strategis?", ("supply chain", "subsea cable", "strategic reserve", "critical infrastructure")),
    (135, "I", "What industrial developments could significantly change productivity and production costs?", "Perkembangan industri apa yang berpotensi mengubah produktivitas dan biaya produksi secara signifikan?", ("productivity", "unit cost", "learning curve", "economies of scale", "efficiency")),
    # J. ACADEMIC RESEARCH, ECONOMIC HISTORY & INSTITUTIONS (136-150) — VOC/culture scrubbed cleanly
    (136, "J", "What new academic research examines political economy and institutional economics?", "Riset akademik baru apa yang mengkaji ekonomi politik dan ekonomi institusional?", ("political economy", "institutional economics", "working paper", "nber", "journal")),
    (137, "J", "What new research concerns public finance, taxation, and fiscal federalism?", "Riset baru apa yang membahas keuangan publik, perpajakan, dan federalisme fiskal?", ("public finance", "tax incidence", "fiscal federalism", "optimal taxation")),
    (138, "J", "What new research examines central banking, monetary policy, and financial institutions?", "Riset baru apa yang meneliti bank sentral, kebijakan moneter, dan lembaga keuangan?", ("central banking", "monetary transmission", "financial intermediation", "bis working paper")),
    (139, "J", "What new studies examine public choice, corruption, and bureaucratic incentives?", "Studi baru apa yang mengkaji public choice, korupsi, dan insentif birokrasi?", ("public choice", "bureaucracy", "corruption", "rent seeking", "governance")),
    (140, "J", "What research examines property rights, land taxation, and economic development?", "Riset apa yang meneliti hak kepemilikan, pajak tanah, dan pembangunan ekonomi?", ("property rights", "land value tax", "georgism", "land tenure", "development economics")),
    (141, "J", "What new research examines corporations, ownership, and corporate governance?", "Riset baru apa yang meneliti korporasi, struktur kepemilikan, dan tata kelola perusahaan?", ("corporate governance", "shareholder", "ownership structure", "firm theory")),
    (142, "J", "What academic work examines long-run institutional design and its economic consequences?", "Karya akademik apa yang mengkaji desain institusi jangka panjang dan konsekuensi ekonominya?", ("institutional design", "state capacity", "rule of law", "long-run growth", "institutions")),
    (143, "J", "What new historical economic research examines the evolution of corporations, monopolies, and market regulation?", "Riset sejarah ekonomi baru apa yang mengkaji evolusi korporasi modern, monopoli, dan regulasi pasar?", ("economic history", "corporate history", "monopoly", "antitrust history", "market regulation")),
    (144, "J", "What research examines the New Deal, American federalism, and public investment?", "Riset apa yang mengkaji New Deal, federalisme Amerika, dan investasi publik?", ("new deal", "american federalism", "public investment", "fiscal history")),
    (145, "J", "What new research examines industrialization, productivity, and technological progress?", "Riset baru apa yang mengkaji industrialisasi, produktivitas, dan kemajuan teknologi?", ("industrialization", "total factor productivity", "technological progress", "structural transformation")),
    (146, "J", "What studies examine the relationship between financial development and real economic productivity?", "Studi apa yang menguji hubungan antara perkembangan sektor keuangan dan produktivitas ekonomi riil?", ("financialization", "credit allocation", "real economy", "capital formation")),
    (147, "J", "What research examines labor markets, inequality, and social protection?", "Riset apa yang meneliti pasar tenaga kerja, ketimpangan, dan sistem perlindungan sosial?", ("labor market", "wage", "inequality", "welfare state", "automation labor")),
    (148, "J", "What new academic research examines state capacity and institutional performance?", "Riset akademik baru apa yang mengukur kapasitas negara dan kinerja kelembagaan?", ("state capacity", "administrative capacity", "fiscal capacity", "public administration")),
    (149, "J", "What historical cases provide useful explanations for current economic and political developments?", "Kasus sejarah ekonomi mana yang memberi penjelasan mekanisme berguna untuk dinamika ekonomi-politik saat ini?", ("historical case", "economic history", "financial crisis history", "monetary history")),
    (150, "J", "What important academic debates, theories, or empirical findings have recently changed how scholars understand an existing problem?", "Debat akademik, teori, atau temuan empiris penting apa yang baru-baru ini mengubah pemahaman ilmuwan terhadap persoalan lama?", ("empirical", "meta-analysis", "causal inference", "replication", "academic debate")),
)


def _build_registry() -> tuple[MonitoringQuestionDef, ...]:
    items: list[MonitoringQuestionDef] = []
    for num, cat_code, q_en, q_id, kw in _RAW_150_QUESTIONS:
        cat_id, cat_en, default_section, domain_type = CATEGORY_META[cat_code]
        items.append(
            MonitoringQuestionDef(
                code=f"Q{num:03d}",
                number=num,
                category_code=cat_code,
                category_id=cat_id,
                category_en=cat_en,
                question_id=q_id,
                question_en=q_en,
                default_section=default_section,
                domain_type=domain_type,
                keywords=kw,
            )
        )
    assert len(items) == 150, f"Expected exactly 150 questions, got {len(items)}"
    return tuple(items)


PERMANENT_QUESTIONS_150: tuple[MonitoringQuestionDef, ...] = _build_registry()
QUESTIONS_BY_CODE: dict[str, MonitoringQuestionDef] = {q.code: q for q in PERMANENT_QUESTIONS_150}


def match_best_question(text: str, category_hint: str | None = None) -> tuple[MonitoringQuestionDef, float]:
    """
    Deterministically map normalized document text to the best-fitting permanent
    question among Q001..Q150 without forcing arbitrary rotation.
    """
    lower = text.lower()
    best_q = PERMANENT_QUESTIONS_150[0]
    best_score = 0.0

    for q in PERMANENT_QUESTIONS_150:
        hits = sum(1 for kw in q.keywords if kw in lower)
        score = hits * 1.4
        if category_hint and q.category_code == category_hint:
            score += 1.5
        if score > best_score:
            best_score = score
            best_q = q

    return best_q, best_score
