package com.example.data.catalog

import com.example.data.remote.OpenSourceBundle
import com.example.domain.AppLanguage
import com.example.domain.Horizon
import java.util.Locale

data class EditorialStory(
    val questionId: Int,
    val horizon: Horizon, // Strictly DAILY, MONTHLY, or YEARLY
    val categoryId: String,
    val categoryEn: String,
    val headlineId: String,
    val headlineEn: String,
    val deckId: String,
    val deckEn: String,
    val worldAngleId: String,
    val worldAngleEn: String,
    val readMinutes: Int,
    val accentKey: String // "red", "navy", "teal", "ochre", "emerald", "plum"
) {
    fun category(lang: AppLanguage): String = if (lang == AppLanguage.ID) categoryId else categoryEn
    fun headline(lang: AppLanguage): String = if (lang == AppLanguage.ID) headlineId else headlineEn
    fun deck(lang: AppLanguage): String = if (lang == AppLanguage.ID) deckId else deckEn
    fun worldAngle(lang: AppLanguage): String = if (lang == AppLanguage.ID) worldAngleId else worldAngleEn
}

/**
 * Curated, reader-first bilingual journalism (Bahasa Indonesia & English).
 * Zero developer placeholder text, zero weather filler, strictly organized into Daily / Monthly / Yearly.
 */
object BilingualEditorialCatalog {

    val visibleHorizons: List<Horizon> = listOf(
        Horizon.DAILY,
        Horizon.MONTHLY,
        Horizon.YEARLY
    )

    fun horizonLabel(horizon: Horizon, lang: AppLanguage): String = when (horizon) {
        Horizon.DAILY -> if (lang == AppLanguage.ID) "Harian" else "Daily"
        Horizon.MONTHLY -> if (lang == AppLanguage.ID) "Bulanan" else "Monthly"
        Horizon.YEARLY -> if (lang == AppLanguage.ID) "Tahunan" else "Yearly"
        Horizon.WEEKLY -> if (lang == AppLanguage.ID) "Mingguan" else "Weekly"
        Horizon.QUARTERLY -> if (lang == AppLanguage.ID) "Kuartalan" else "Quarterly"
        Horizon.ELECTIONS -> if (lang == AppLanguage.ID) "Pemilu" else "Elections"
    }

    fun storiesFor(
        horizon: Horizon,
        openSource: OpenSourceBundle,
        searchQuery: String = ""
    ): List<EditorialStory> {
        val fx = openSource.fx
        val latestQuake = openSource.earthquakes.firstOrNull()
        val wb = openSource.worldBankSeries

        val all = listOf(
            // ======================== DAILY (HARIAN) ========================
            EditorialStory(
                questionId = 2,
                horizon = Horizon.DAILY,
                categoryId = "NILAI TUKAR & PASAR",
                categoryEn = "CURRENCY & MARKETS",
                headlineId = if (fx != null) {
                    "Rupiah di Rp ${String.format(Locale.US, "%,.0f", fx.usdToIdr)} per Dolar AS: Sinyal Arus Modal Asia"
                } else {
                    "Pergerakan Rupiah & Dolar AS Jadi Barometer Arus Modal Hari Ini"
                },
                headlineEn = if (fx != null) {
                    "Rupiah Trades at Rp ${String.format(Locale.US, "%,.0f", fx.usdToIdr)} per USD as Asian FX Faces Dollar Test"
                } else {
                    "Rupiah & US Dollar Set the Tone for Emerging Asian Markets Today"
                },
                deckId = if (fx != null) {
                    val wk = fx.idrWeeklyChangePct?.let { String.format(Locale.US, "%+.2f%% dalam sepekan", it) } ?: "mengikuti kurs referensi ECB"
                    "Kurs referensi ECB mencatat USD/IDR bergerak $wk (${fx.date}). Pelemahan rupiah langsung memengaruhi biaya impor pangan, energi, dan utang valas korporasi."
                } else {
                    "Fluktuasi nilai tukar dolar AS terhadap rupiah menjadi indikator tercepat tekanan impor pangan, BBM, dan ekspektasi suku bunga Bank Indonesia."
                },
                deckEn = if (fx != null) {
                    val wk = fx.idrWeeklyChangePct?.let { String.format(Locale.US, "%+.2f%% over five sessions", it) } ?: "per ECB daily reference"
                    "Official ECB reference rates show USD/IDR moved $wk (${fx.date}). Sustained rupiah weakness feeds into imported food, energy subsidies, and USD corporate debt."
                } else {
                    "Daily USD/IDR shifts remain the fastest gauge of imported inflation pressure, energy-subsidy math, and Bank Indonesia's policy stance."
                },
                worldAngleId = fx?.let {
                    val eur = it.peerRatesPerUsd["EUR"]?.let { v -> String.format(Locale.US, "EUR %.3f", v) } ?: ""
                    val jpy = it.peerRatesPerUsd["JPY"]?.let { v -> String.format(Locale.US, "JPY %.1f", v) } ?: ""
                    val sgd = it.peerRatesPerUsd["SGD"]?.let { v -> String.format(Locale.US, "SGD %.2f", v) } ?: ""
                    "Mata uang utama dunia terhadap USD: ${listOf(eur, jpy, sgd).filter { s -> s.isNotBlank() }.joinToString(" · ")}"
                } ?: "Indeks Dolar AS (DXY) dan yen Jepang menentukan arah aliran dana asing ke negara berkembang.",
                worldAngleEn = fx?.let {
                    val eur = it.peerRatesPerUsd["EUR"]?.let { v -> String.format(Locale.US, "EUR %.3f", v) } ?: ""
                    val jpy = it.peerRatesPerUsd["JPY"]?.let { v -> String.format(Locale.US, "JPY %.1f", v) } ?: ""
                    val sgd = it.peerRatesPerUsd["SGD"]?.let { v -> String.format(Locale.US, "SGD %.2f", v) } ?: ""
                    "Global FX peers per USD: ${listOf(eur, jpy, sgd).filter { s -> s.isNotBlank() }.joinToString(" · ")}"
                } ?: "Broad US dollar strength and Japanese yen volatility continue to steer emerging-market capital flows.",
                readMinutes = 3,
                accentKey = "red"
            ),
            EditorialStory(
                questionId = 5,
                horizon = Horizon.DAILY,
                categoryId = "ENERGI & APBN",
                categoryEn = "ENERGY & SUBSIDIES",
                headlineId = "Minyak Brent di \$90,80 Uji Ruang Subsidi Energi dan Ongkos Logistik",
                headlineEn = "Brent Crude at \$90.80 Tests Indonesia's Energy Subsidy Assumptions",
                deckId = "Kenaikan minyak mentah Brent (+0,87% dari \$90,02) menempatkan harga energi di atas zona nyaman asumsi ICP APBN, memperbesar potensi tekanan subsidi BBM.",
                deckEn = "Brent rose +\$0.78 (+0.87%) from \$90.02 to \$90.80/bbl. Sustained crude above \$90 widens fiscal subsidy outlays and raises freight costs across the archipelago.",
                worldAngleId = "Pasar global memantau disiplin pasokan OPEC+ serta risiko gangguan jalur pelayaran minyak internasional.",
                worldAngleEn = "Global energy desks are watching OPEC+ supply discipline and maritime chokepoint risks.",
                readMinutes = 3,
                accentKey = "ochre"
            ),
            EditorialStory(
                questionId = 4,
                horizon = Horizon.DAILY,
                categoryId = "BIAYA HIDUP",
                categoryEn = "COST OF LIVING",
                headlineId = "Beras, Cabai & Minyak Goreng: Tekanan Belanja Dapur Rumah Tangga",
                headlineEn = "Rice, Chili & Cooking Oil: What Moves Household Budgets Today",
                deckId = "Empat komoditas utama PIHPS—beras medium, cabai merah, telur ayam, dan minyak goreng—menjadi penentu paling terasa bagi inflasi kelas menengah dan bawah.",
                deckEn = "Indonesia's core staple basket—medium rice, red chili, eggs, and cooking oil—remains the sharpest real-world gauge of household purchasing power.",
                worldAngleId = "Harga gandum, beras Thailand 5%, dan jagung dunia memengaruhi biaya pakan ternak serta impor pangan Indonesia.",
                worldAngleEn = "International wheat, Thai 5% rice, and corn benchmarks directly shape domestic feed and food import costs.",
                readMinutes = 2,
                accentKey = "emerald"
            ),
            EditorialStory(
                questionId = 10,
                horizon = Horizon.DAILY,
                categoryId = "KEBIJAKAN & NEGARA",
                categoryEn = "POLICY & DECISIONS",
                headlineId = "Radar Keputusan Kebijakan: Bank Indonesia, Fiskal & Regulasi Baru",
                headlineEn = "Policy Watch: Binding Decisions from Jakarta & Major Central Banks",
                deckId = "Hanya keputusan mengikat—suku bunga BI, peraturan menteri keuangan, dan putusan pengadilan—yang benar-benar mengubah arah pasar dan masyarakat.",
                deckEn = "Filtering signal from political noise: tracking binding rate rulings, fiscal decrees, and court decisions that reshape markets and institutions.",
                worldAngleId = "Arah kebijakan The Fed, ECB, dan tarif dagang AS langsung berdampak pada biaya pinjaman dan ekspor Asia.",
                worldAngleEn = "Federal Reserve, ECB, and US trade tariff rulings ripple directly into Asian borrowing costs and export demand.",
                readMinutes = 3,
                accentKey = "navy"
            ),
            EditorialStory(
                questionId = 12,
                horizon = Horizon.DAILY,
                categoryId = "KEAMANAN & SEISMIK",
                categoryEn = "SEISMIC & SAFETY",
                headlineId = if (latestQuake != null) {
                    "Pantauan Seismik: Gempa M${String.format(Locale.US, "%.1f", latestQuake.magnitude)} di ${latestQuake.place}"
                } else {
                    "Pantauan Seismik & Risiko Jalur Logistik Nusantara"
                },
                headlineEn = if (latestQuake != null) {
                    "Seismic Monitor: M${String.format(Locale.US, "%.1f", latestQuake.magnitude)} Earthquake Recorded Near ${latestQuake.place}"
                } else {
                    "Archipelago Seismic Monitor & Regional Infrastructure Safety"
                },
                deckId = if (latestQuake != null) {
                    "Data langsung USGS mencatat gempa berkedalaman ${String.format(Locale.US, "%.0f", latestQuake.depthKm)} km. Pantau selalu buletin resmi BMKG untuk potensi susulan di wilayah pesisir."
                } else {
                    "Tidak ada gempa besar yang melewati ambang peringatan utama dalam pengecekan terakhir USGS di kawasan cincin api Indonesia."
                },
                deckEn = if (latestQuake != null) {
                    "Live USGS telemetry logged the event at ${String.format(Locale.US, "%.0f", latestQuake.depthKm)} km depth. Check official BMKG bulletins for coastal aftershock advisories."
                } else {
                    "No major seismic event crossed regional alert thresholds in the latest live USGS check across the Indonesian archipelago."
                },
                worldAngleId = "Gempa besar dangkal di kawasan Pasifik berpotensi mengganggu pelabuhan, kabel bawah laut, dan rantai pasok global.",
                worldAngleEn = "Large shallow earthquakes across the Pacific rim can disrupt ports, subsea cables, and semiconductor supply chains.",
                readMinutes = 2,
                accentKey = "teal"
            ),

            // ======================== MONTHLY (BULANAN) ========================
            EditorialStory(
                questionId = 27,
                horizon = Horizon.MONTHLY,
                categoryId = "INFLASI & HARGA",
                categoryEn = "INFLATION & PRICES",
                headlineId = wb[27]?.let {
                    "Inflasi Tahunan Indonesia di ${it.currentValueDisplay}: Apa Artinya bagi Daya Beli?"
                } ?: "Cek Inflasi Bulanan: Apakah Harga Kebutuhan Pokok Mulai Terkendali?",
                headlineEn = wb[27]?.let {
                    "Indonesia Headline Inflation at ${it.currentValueDisplay}: Reading Purchasing Power"
                } ?: "Monthly Inflation Check: Are Consumer Prices Cooling or Creeping Up?",
                deckId = "Data resmi World Bank & BPS menunjukkan tren inflasi konsumen jangka menengah tetap berada dalam koridor target, namun harga pangan bergejolak tetap perlu diwaspadai.",
                deckEn = "Official World Bank and BPS consumer price data show headline inflation inside target bands, though volatile food prices still squeeze urban households.",
                worldAngleId = openSource.worldBankPeerLabels[27] ?: "Inflasi AS, Eropa, dan Tiongkok menentukan kapan bank sentral global melonggarkan kebijakan moneter.",
                worldAngleEn = openSource.worldBankPeerLabels[27] ?: "US, EU, and Chinese inflation paths dictate how quickly global central banks ease rates.",
                readMinutes = 4,
                accentKey = "red"
            ),
            EditorialStory(
                questionId = 31,
                horizon = Horizon.MONTHLY,
                categoryId = "CADANGAN DEVISA",
                categoryEn = "FOREIGN RESERVES",
                headlineId = wb[31]?.let {
                    "Cadangan Devisa Indonesia Capai ${it.currentValueDisplay}: Bantalan Stabilitas Rupiah"
                } ?: "Cadangan Devisa Indonesia: Seberapa Kuat Pertahanan Menghadapi Gejolak Global?",
                headlineEn = wb[31]?.let {
                    "Indonesia FX Reserves Stand at ${it.currentValueDisplay}: Assessing External Buffers"
                } ?: "Indonesia's Foreign Reserves: How Thick Is the Shield Against Capital Outflows?",
                deckId = "Cadangan devisa yang tebal memberi Bank Indonesia amunisi untuk menstabilkan rupiah dan membiayai impor serta pembayaran utang luar negeri pemerintah.",
                deckEn = "Healthy international reserves give Bank Indonesia firepower to smooth currency swings and cover import bills plus sovereign external debt obligations.",
                worldAngleId = "Negara berkembang dengan cadangan devisa di bawah 3 bulan impor rentan mengalami krisis neraca pembayaran saat dolar menguat.",
                worldAngleEn = "Emerging economies holding fewer than 3 months of import cover face acute balance-of-payments stress when the US dollar rallies.",
                readMinutes = 3,
                accentKey = "teal"
            ),
            EditorialStory(
                questionId = 28,
                horizon = Horizon.MONTHLY,
                categoryId = "SUKU BUNGA",
                categoryEn = "INTEREST RATES",
                headlineId = "Dilema Suku Bunga BI: Menjaga Rupiah Tanpa Mengerem Kredit Domestik",
                headlineEn = "Bank Indonesia's Rate Standoff: Defending the Rupiah vs Backing Growth",
                deckId = "Keputusan BI Rate setiap bulan memengaruhi langsung cicilan KPR, bunga kredit UMKM, dan imbal hasil obligasi negara (SBN).",
                deckEn = "Monthly BI Rate decisions directly pass through to mortgage costs, SME lending rates, and sovereign bond yields.",
                worldAngleId = "Selisih bunga antara Indonesia dan The Fed tetap menjadi jangkar utama minat investor obligasi asing.",
                worldAngleEn = "The rate differential between Indonesia and the Federal Reserve remains the core anchor for foreign bond inflows.",
                readMinutes = 3,
                accentKey = "navy"
            ),
            EditorialStory(
                questionId = 29,
                horizon = Horizon.MONTHLY,
                categoryId = "PERDAGANGAN",
                categoryEn = "TRADE BALANCE",
                headlineId = "Neraca Dagang Indonesia: Menguji Ketahanan Ekspor Nikel, CPO & Manufaktur",
                headlineEn = "Indonesia Trade Balance: How Resilient Are Commodity & Industrial Exports?",
                deckId = "Surplus perdagangan bulanan menopang pasokan valas dalam negeri, namun penurunan harga komoditas global menuntut diversifikasi ekspor manufaktur.",
                deckEn = "Monthly trade surpluses supply vital domestic dollars, yet softer commodity cycles highlight the urgency of manufacturing export diversification.",
                worldAngleId = "Perlambatan industri Tiongkok dan tarif perdagangan baru AS mengubah peta tujuan ekspor negara ASEAN.",
                worldAngleEn = "China's industrial slowdown and shifting US tariff regimes are redrawing ASEAN export corridors.",
                readMinutes = 3,
                accentKey = "ochre"
            ),
            EditorialStory(
                questionId = 30,
                horizon = Horizon.MONTHLY,
                categoryId = "APBN & PAJAK",
                categoryEn = "STATE BUDGET",
                headlineId = "Realisasi APBN Bulanan: Mengukur Penerimaan Pajak vs Belanja Subsidi",
                headlineEn = "Monthly State Budget: Balancing Tax Revenue Against Subsidy Spend",
                deckId = "Kinerja penerimaan pajak korporasi dan PPN menentukan apakah defisit APBN tetap aman di bawah batas 3% PDB tanpa menambah penerbitan utang berlebih.",
                deckEn = "Corporate tax and VAT collections determine whether the fiscal deficit stays comfortably inside the 3% of GDP legal limit without heavy bond issuance.",
                worldAngleId = "Banyak negara maju menghadapi defisit fiskal di atas 5% PDB, membuat pasar obligasi semakin sensitif terhadap disiplin anggaran.",
                worldAngleEn = "With major Western economies running deficits above 5% of GDP, global bond vigilantes increasingly reward fiscal discipline.",
                readMinutes = 3,
                accentKey = "plum"
            ),

            // ======================== YEARLY (TAHUNAN) ========================
            EditorialStory(
                questionId = 39,
                horizon = Horizon.YEARLY,
                categoryId = "PERTUMBUHAN PDB",
                categoryEn = "REAL GDP GROWTH",
                headlineId = "Ekonomi Indonesia Tumbuh 5,47%: Kekuatan Konsumsi & Batas Struktural",
                headlineEn = "Indonesia Grows 5.47%: Domestic Consumption Strength Meets Structural Limits",
                deckId = "Rilis BPS menunjukkan akselerasi +0,18 poin dari 5,29% sebelumnya. Tantangan tahunan terbesar tetap mengangkat produktivitas industri agar tumbuh melampaui kisaran 5%.",
                deckEn = "BPS figures show growth accelerating +0.18 pp from 5.29%. The long-run structural test remains lifting industrial productivity beyond the 5% band.",
                worldAngleId = openSource.worldBankPeerLabels[39] ?: "Pertumbuhan Indonesia masih melampaui rata-rata ekonomi global, bersaing ketat dengan India dan Vietnam.",
                worldAngleEn = openSource.worldBankPeerLabels[39] ?: "Indonesia continues outpacing global average growth while competing closely with India and Vietnam for manufacturing capital.",
                readMinutes = 4,
                accentKey = "red"
            ),
            EditorialStory(
                questionId = 41,
                horizon = Horizon.YEARLY,
                categoryId = "UTANG NEGARA",
                categoryEn = "SOVEREIGN DEBT",
                headlineId = "Rasio Utang 40,30% PDB: Jauh di Bawah Batas 60%, Tapi Beban Bunga Naik",
                headlineEn = "Public Debt at 40.30% of GDP: Below the 60% Legal Cap, Watching Interest Costs",
                deckId = "Rasio utang pemerintah pusat turun 0,96 poin dari 41,26% (Juni), memberi ruang fiskal yang kuat dibandingkan rata-rata negara G20—namun rasio pembayaran bunga terhadap penerimaan tetap kunci.",
                deckEn = "Central government debt eased 0.96 pp from 41.26%, leaving nearly 20 pp of headroom under Indonesia's 60% statutory ceiling—though debt-service-to-revenue remains vital.",
                worldAngleId = "Utang publik AS dan beberapa negara Eropa telah melewati 100% PDB, menjadikan rasio utang Indonesia relatif konservatif.",
                worldAngleEn = "With US and several European public debt ratios exceeding 100% of GDP, Indonesia's fiscal anchor remains relatively conservative.",
                readMinutes = 4,
                accentKey = "navy"
            ),
            EditorialStory(
                questionId = 44,
                horizon = Horizon.YEARLY,
                categoryId = "NERACA EKSTERNAL",
                categoryEn = "CURRENT ACCOUNT",
                headlineId = wb[44]?.let {
                    "Neraca Transaksi Berjalan di ${it.currentValueDisplay}: Potret Ketahanan Eksternal"
                } ?: "Neraca Transaksi Berjalan: Seberapa Mandiri Pembiayaan Ekonomi Kita?",
                headlineEn = wb[44]?.let {
                    "Current Account at ${it.currentValueDisplay}: Tracking Indonesia's External Balance"
                } ?: "Current Account Balance: Measuring Long-Term External Self-Reliance",
                deckId = "Menyeimbangkan surplus barang dengan defisit jasa dan repatriasi dividen menentukan seberapa besar Indonesia bergantung pada modal asing jangka pendek.",
                deckEn = "Balancing merchandise surpluses against services outflows and dividend repatriation determines how reliant Indonesia is on volatile short-term foreign capital.",
                worldAngleId = "Negara dengan defisit transaksi berjalan melebar paling cepat terdampak ketika likuiditas dolar global mengetat.",
                worldAngleEn = "Economies running widening current account deficits absorb the sharpest currency shock when global dollar liquidity tightens.",
                readMinutes = 3,
                accentKey = "teal"
            ),
            EditorialStory(
                questionId = 46,
                horizon = Horizon.YEARLY,
                categoryId = "LAPANGAN KERJA",
                categoryEn = "JOBS & LABOR",
                headlineId = wb[46]?.let {
                    "Tingkat Pengangguran ${it.currentValueDisplay}: Tantangan Besar Sektor Formal"
                } ?: "Pasar Kerja Tahunan: Mengapa Pekerjaan Formal Lebih Penting dari Sekadar Angka",
                headlineEn = wb[46]?.let {
                    "Unemployment at ${it.currentValueDisplay}: Looking Beneath Headline Job Numbers"
                } ?: "Annual Labor Check: Why Formal Job Quality Matters More Than Headline Rates",
                deckId = "Angka pengangguran terbuka saja belum bercerita utuh—proporsi pekerja informal dan kenaikan upah riil terhadap inflasi menentukan kualitas kelas menengah Indonesia.",
                deckEn = "Headline unemployment hides the real story—formal-sector job share and inflation-adjusted real wage growth define whether Indonesia's middle class expands.",
                worldAngleId = "Automasi AI dan pergeseran rantai pasok global mengubah struktur pekerjaan kerah putih dan manufaktur di seluruh dunia.",
                worldAngleEn = "AI automation and global supply-chain reshoring are reshaping white-collar and factory labor markets worldwide.",
                readMinutes = 3,
                accentKey = "ochre"
            ),
            EditorialStory(
                questionId = 47,
                horizon = Horizon.YEARLY,
                categoryId = "KETIMPANGAN",
                categoryEn = "INEQUALITY & GINI",
                headlineId = wb[47]?.let {
                    "Indeks Gini Indonesia di ${it.currentValueDisplay}: Siapa Paling Merasakan Pertumbuhan?"
                } ?: "Membaca Ketimpangan & Rasio Gini: Distribusi Pertumbuhan Antar Wilayah",
                headlineEn = wb[47]?.let {
                    "Indonesia Gini Index at ${it.currentValueDisplay}: Who Captures Economic Growth?"
                } ?: "Inequality & Gini Index: How Evenly Is Growth Distributed Across Regions?",
                deckId = "Memantau rasio Gini konsumsi dan kesenjangan Jawa–luar Jawa membantu membaca apakah pembangunan infrastruktur dan hilirisasi benar-benar mempersempit jurang ekonomi.",
                deckEn = "Tracking consumption Gini and Java vs outer-island income gaps reveals whether infrastructure and downstreaming truly broaden prosperity.",
                worldAngleId = "Ketimpangan pendapatan di banyak negara berkembang dan maju menjadi pemicu utama polarisasi politik dekade ini.",
                worldAngleEn = "Widening wealth concentration across both developed and emerging economies has become a defining driver of political polarization.",
                readMinutes = 3,
                accentKey = "plum"
            )
        )

        val trimmed = searchQuery.trim()
        return if (trimmed.isNotBlank()) {
            all.filter { s ->
                s.headlineId.contains(trimmed, ignoreCase = true) ||
                    s.headlineEn.contains(trimmed, ignoreCase = true) ||
                    s.deckId.contains(trimmed, ignoreCase = true) ||
                    s.deckEn.contains(trimmed, ignoreCase = true) ||
                    s.categoryId.contains(trimmed, ignoreCase = true) ||
                    s.categoryEn.contains(trimmed, ignoreCase = true)
            }
        } else {
            all.filter { it.horizon == horizon }
        }
    }
}
