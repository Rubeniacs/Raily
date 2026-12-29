package com.example.data.catalog

import com.example.domain.DataPoint
import com.example.domain.Horizon
import com.example.domain.InfoForm
import com.example.domain.MonitoringQuestion
import com.example.domain.ObservationSeries
import com.example.domain.ObservationStatus
import com.example.domain.SnapshotMetric
import com.example.domain.VizType

object IndicatorCatalog {

    /**
     * Exact checked metrics from the supplied HTML prototype and Claude conversation.
     * Explicitly marked as non-live snapshots checked 28 December 2026.
     */
    val verifiedSnapshotMetrics: List<SnapshotMetric> = listOf(
        SnapshotMetric(
            id = "snap_idn_gdp",
            title = "Indonesia GDP Growth (YoY)",
            valueDisplay = "5.47%",
            previousDisplay = "5.29% in Q2 2026",
            deltaLabel = "+0.18 pp",
            deltaPercent = 0.18,
            referencePeriod = "Q3 2026",
            source = "BPS releases",
            status = ObservationStatus.VERIFIED_SNAPSHOT,
            isIndonesia = true
        ),
        SnapshotMetric(
            id = "snap_idn_debt",
            title = "Gov't Debt / GDP",
            valueDisplay = "40.30%",
            previousDisplay = "41.26% in Jun 2026",
            deltaLabel = "−0.96 pp",
            deltaPercent = -0.96,
            referencePeriod = "Sep 2026",
            source = "Ministry of Finance (via press)",
            status = ObservationStatus.VERIFIED_SNAPSHOT,
            isIndonesia = true
        ),
        SnapshotMetric(
            id = "snap_brent",
            title = "Brent Crude Oil",
            valueDisplay = "\$90.80",
            previousDisplay = "\$90.02 on 18 Dec",
            deltaLabel = "+0.87%",
            deltaPercent = 0.87,
            referencePeriod = "24 Dec 2026",
            source = "ICE settlement · Global Oil Shock",
            status = ObservationStatus.VERIFIED_SNAPSHOT,
            isIndonesia = false
        )
    )

    val indonesiaGdpSeries = ObservationSeries(
        title = "Indonesia GDP Growth, Year on Year",
        unit = "% YoY",
        referencePeriod = "Q3 2025 – Q3 2026",
        publicationDate = "Checked 28 Dec 2026",
        source = "BPS (Badan Pusat Statistik) releases",
        status = ObservationStatus.OFFICIAL,
        currentValueDisplay = "5.47%",
        previousValueDisplay = "5.29% (Q2 2026)",
        baselineLabel = "5-quarter range: 5.04% – 5.61%",
        interpretation = "Growth accelerated +0.18 pp from Q2 2026 while moderating slightly from Q1 2026 peak (5.61%). Verify against expenditure decomposition before concluding broad-based strength.",
        methodology = "Constant-price year-on-year real GDP growth published quarterly by BPS.",
        points = listOf(
            DataPoint("Q3 25", 5.04, "Official BPS release"),
            DataPoint("Q4 25", 5.39, "Official BPS release"),
            DataPoint("Q1 26", 5.61, "Official BPS release"),
            DataPoint("Q2 26", 5.29, "Official BPS release"),
            DataPoint("Q3 26", 5.47, "Latest checked release")
        )
    )

    val brentOilSeries = ObservationSeries(
        title = "Brent Crude Oil Settlement",
        unit = "USD / bbl",
        referencePeriod = "18 Dec – 24 Dec 2026",
        publicationDate = "Checked 28 Dec 2026",
        source = "ICE settlement via Global Oil Shock",
        status = ObservationStatus.VERIFIED_SNAPSHOT,
        currentValueDisplay = "\$90.80",
        previousValueDisplay = "\$90.02",
        baselineLabel = "Prior weekly settlement: \$90.02/bbl",
        interpretation = "Brent edged +\$0.78 (+0.87%) higher over six days. Sustained prices above \$90/bbl pressure Indonesia's energy-subsidy assumptions and freight costs.",
        methodology = "Front-month ICE Brent settlement price; intermediate daily ticks awaiting live feed.",
        points = listOf(
            DataPoint("18 Dec", 90.02, "Weekly benchmark"),
            DataPoint("24 Dec", 90.80, "Latest checked settlement")
        )
    )

    val debtToGdpSeries = ObservationSeries(
        title = "Central Government Debt to GDP",
        unit = "% of GDP",
        referencePeriod = "Jun – Sep 2026",
        publicationDate = "Checked 28 Dec 2026",
        source = "Ministry of Finance (via press reports)",
        status = ObservationStatus.VERIFIED_SNAPSHOT,
        currentValueDisplay = "40.30%",
        previousValueDisplay = "41.26%",
        baselineLabel = "Statutory ceiling: 60.0% of GDP (State Finance Law)",
        interpretation = "Debt ratio declined 0.96 percentage points between June and September 2026, remaining nearly 20 pp below the statutory cap. International comparisons require checking gross vs general government scope.",
        methodology = "Central government debt stock divided by trailing nominal GDP.",
        points = listOf(
            DataPoint("Jun 26", 41.26, "Reported figure"),
            DataPoint("Sep 26", 40.30, "Latest checked figure")
        )
    )

    /**
     * Full 50-question monitoring catalogue preserved from Daily_Brief_1c6edab4.html
     * and the Product Master Brief.
     * Count: 12 Daily + 14 Weekly + 12 Monthly + 7 Quarterly + 5 Yearly = 50.
     */
    val allQuestions: List<MonitoringQuestion> = listOf(
        // ==================== DAILY (12) ====================
        MonitoringQuestion(
            id = 1, horizon = Horizon.DAILY, isPriority = true,
            infoForm = InfoForm.INFO_ONLY, vizType = VizType.NEWS_CARDS,
            indonesiaQuestion = "What changed most in Indonesia since yesterday?",
            internationalQuestion = "What changed most in the world since yesterday?",
            indonesiaSource = "Antara, Kompas, official ministry releases, IDX disclosures",
            internationalSource = "Reuters, AP, FT, official central bank & ministry briefings",
            comparabilityNote = "Curated salience rather than a numeric index; avoid ranking local policy changes against global shocks on the same scale.",
            methodologyNote = "Three-card ceiling: what changed, why it matters, primary source, publication timestamp.",
            updateCadence = "Daily · 07:00 WIB",
            sampleHeadlineIdn = "Checked snapshot active for Q3 GDP (5.47%) & Sep debt/GDP (40.30%). Live wire feed not connected.",
            sampleHeadlineIntl = "Brent crude checked at \$90.80 (24 Dec); US Congress 2026 AP counts checked 28 Dec."
        ),
        MonitoringQuestion(
            id = 2, horizon = Horizon.DAILY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Is the rupiah weaker or stronger?",
            internationalQuestion = "Is the US dollar weaker or stronger?",
            indonesiaSource = "Bank Indonesia (JISDOR), spot FX close",
            internationalSource = "Federal Reserve broad dollar index (DTWEXBGS), ICE DXY",
            comparabilityNote = "USD/IDR reflects bilateral flows and BI smoothing; DXY weights EUR heavily (57.6%) and omits CNY/IDR. Use the Fed broad index alongside JISDOR.",
            methodologyNote = "Daily close vs 30-day rolling mean and prior-session delta.",
            updateCadence = "Daily · Market close",
            sampleHeadlineIdn = "JISDOR reference rate feed pending integration.",
            sampleHeadlineIntl = "DXY / Fed Broad USD Index feed pending integration."
        ),
        MonitoringQuestion(
            id = 3, horizon = Horizon.DAILY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Did IHSG rise or fall?",
            internationalQuestion = "How did major global stock indexes perform?",
            indonesiaSource = "Indonesia Stock Exchange (IDX)",
            internationalSource = "S&P 500, STOXX 600, Nikkei 225, MSCI EM",
            comparabilityNote = "IHSG is market-cap weighted in IDR with heavy banking/commodity exposure; compare local-currency returns alongside USD total return.",
            methodologyNote = "Daily close-to-close percentage change with 1Y baseline.",
            updateCadence = "Daily · IDX close 16:00 WIB",
            sampleHeadlineIdn = "IHSG series template ready; awaiting live IDX feed.",
            sampleHeadlineIntl = "Global benchmark equity indices template ready."
        ),
        MonitoringQuestion(
            id = 4, horizon = Horizon.DAILY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.PRICE_TILES,
            indonesiaQuestion = "What happened to rice, chili, eggs, and cooking oil prices?",
            internationalQuestion = "What happened to international food prices?",
            indonesiaSource = "PIHPS Nasional (Bank Indonesia), National Food Agency (Bapanas)",
            internationalSource = "FAO Food Price Index, CBOT wheat/corn futures, Thai 5% rice",
            comparabilityNote = "Domestic prices are retail consumer prices in IDR/kg across provinces; international benchmarks are export FOB/futures prices in USD.",
            methodologyNote = "Price tiles with 30-day sparkline and configurable alert threshold per staple.",
            updateCadence = "Daily · PIHPS weekday update",
            sampleHeadlineIdn = "Staple basket tracked: medium rice, red chili, broiler egg, bulk/packaged cooking oil.",
            sampleHeadlineIntl = "Global benchmark basket: wheat, rice, corn (FAO monthly + daily futures)."
        ),
        MonitoringQuestion(
            id = 5, horizon = Horizon.DAILY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE_PLUS_NEWS,
            indonesiaQuestion = "How did oil prices move, and what are the implications for Indonesia?",
            internationalQuestion = "Where did Brent oil move, and what are the implications for international markets?",
            indonesiaSource = "Ministry of Energy (ESDM), Pertamina official pricing, MoF APBN ICP",
            internationalSource = "ICE Brent settlement, EIA inventory reports, OPEC+ releases",
            comparabilityNote = "Indonesia uses ICP (Indonesian Crude Price) monthly average for budget math, which typically trades near Brent with quality/freight spreads.",
            methodologyNote = "Spot Brent settlement linked to annotated fiscal-subsidy sensitivity notes.",
            updateCadence = "Daily · Settlement",
            status = ObservationStatus.VERIFIED_SNAPSHOT,
            verifiedSeries = brentOilSeries,
            sampleHeadlineIdn = "Brent at \$90.80 tests APBN energy-subsidy assumptions if sustained.",
            sampleHeadlineIntl = "ICE Brent rose +\$0.78 (+0.87%) from \$90.02 (18 Dec) to \$90.80 (24 Dec 2026)."
        ),
        MonitoringQuestion(
            id = 6, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "What happened to Indonesian 10-year government bond yields?",
            internationalQuestion = "What happened to US 10-year government bond yields?",
            indonesiaSource = "Bank Indonesia, PHEI (IBPA), Ministry of Finance DJPPR",
            internationalSource = "US Department of the Treasury, Federal Reserve H.15",
            comparabilityNote = "IDR-denominated 10Y SUN yields incorporate inflation expectations and FX risk; the spread over US 10Y Treasuries tracks emerging-market carry appeal.",
            methodologyNote = "Daily benchmark yield (%) and ID–US 10Y spread in basis points.",
            updateCadence = "Daily · Bond close",
            sampleHeadlineIdn = "SUN 10Y benchmark yield & spread monitor ready for live feed.",
            sampleHeadlineIntl = "US 10Y Treasury yield curve monitor ready for live feed."
        ),
        MonitoringQuestion(
            id = 7, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.PLUS_MINUS_BARS,
            indonesiaQuestion = "Are foreign investors buying or selling Indonesian assets?",
            internationalQuestion = "What are capital flows doing internationally?",
            indonesiaSource = "IDX foreign net flow, DJPPR SBN ownership, BI settlement",
            internationalSource = "IIF EM Portfolio Flows, EPFR global fund trackers",
            comparabilityNote = "Equity flows clear daily via IDX; bond ownership settles T+2 and releases with slight lag.",
            methodologyNote = "Signed net inflow/outflow bars above and below zero line.",
            updateCadence = "Daily (equities) / Weekly (bonds)",
            sampleHeadlineIdn = "Foreign net equity & SBN bond flow bars awaiting live data.",
            sampleHeadlineIntl = "Emerging-market debt & equity portfolio flow tracker."
        ),
        MonitoringQuestion(
            id = 8, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.HEATMAP,
            indonesiaQuestion = "Which Indonesian stock sectors led or lagged?",
            internationalQuestion = "Which global stock sectors led or lagged?",
            indonesiaSource = "IDX-IC Sectoral Indices",
            internationalSource = "GICS Global Sector Indices, MSCI World sectors",
            comparabilityNote = "IDX-IC sector weights skew heavily toward financials and energy/basic materials compared to tech-heavy US indices.",
            methodologyNote = "Color-coded daily percentage return matrix with exact numeric labels.",
            updateCadence = "Daily · Close",
            sampleHeadlineIdn = "11 IDX-IC sectors structured for heatmap comparison.",
            sampleHeadlineIntl = "11 GICS global sectors structured for cross-market scan."
        ),
        MonitoringQuestion(
            id = 9, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.RANKED_BARS,
            indonesiaQuestion = "Which major Indonesian commodities moved unusually?",
            internationalQuestion = "Which major global commodities moved unusually?",
            indonesiaSource = "Newcastle coal, CPO (Bursa Malaysia), LME nickel, Ministry of Trade HBA",
            internationalSource = "Gold, Henry Hub/TTF natural gas, LME copper, iron ore",
            comparabilityNote = "Indonesia focuses on export-relevant coal, palm oil, and nickel; global benchmark emphasizes industrial/monetary bellwethers.",
            methodologyNote = "Ranked horizontal bars ordered by 1-day or 5-day % move.",
            updateCadence = "Daily · Commodity close",
            sampleHeadlineIdn = "Coal, palm oil (CPO), and nickel ranked-bar module ready.",
            sampleHeadlineIntl = "Gold, natural gas, and copper ranked-bar module ready."
        ),
        MonitoringQuestion(
            id = 10, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.INFO_ONLY, vizType = VizType.NEWS_CARDS,
            indonesiaQuestion = "What important decisions were made by the Indonesian government or Bank Indonesia?",
            internationalQuestion = "What important decisions were made by foreign governments and major central banks?",
            indonesiaSource = "Setkab, Bank Indonesia press releases, MoF, Constitutional/Supreme Court",
            internationalSource = "Federal Reserve, ECB, BOJ, PBOC, Treasury, European Commission",
            comparabilityNote = "Only record binding rules, rate decisions, formal decrees, or court rulings — exclude informal commentary or speculation.",
            methodologyNote = "Structured institutional decision cards with effective date and source link.",
            updateCadence = "Daily · As issued",
            sampleHeadlineIdn = "Official decree & BI policy log awaiting live RSS/API connector.",
            sampleHeadlineIntl = "Central bank & sovereign policy log awaiting live connector."
        ),
        MonitoringQuestion(
            id = 11, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.MAP_PLUS_INFO, vizType = VizType.MAP_PLUS_NEWS,
            indonesiaQuestion = "Were there significant conflicts, security incidents, or shipping disruptions near Indonesia?",
            internationalQuestion = "Were there significant conflicts, attacks, or shipping disruptions internationally?",
            indonesiaSource = "Polri, TNI, Bakamla, ReCAAP ISC (Malacca Strait)",
            internationalSource = "UKMTO, ACLED, UN OCHA, reputable wire verification",
            comparabilityNote = "Distinguish event coordinates (pinpoint) from affected shipping/maritime corridor zone.",
            methodologyNote = "Verified incident log mapped with severity and confidence score.",
            updateCadence = "Daily · Alert-driven",
            sampleHeadlineIdn = "No verified maritime or security disruption logged in checked snapshot.",
            sampleHeadlineIntl = "Corridor watch: Malacca Strait, Red Sea, Black Sea, Taiwan Strait."
        ),
        MonitoringQuestion(
            id = 12, horizon = Horizon.DAILY, isPriority = false,
            infoForm = InfoForm.MAP_PLUS_INFO, vizType = VizType.ALERT_MAP,
            indonesiaQuestion = "Were there significant disasters, disease outbreaks, haze, or floods in Indonesia?",
            internationalQuestion = "Were there significant disasters or disease outbreaks abroad?",
            indonesiaSource = "BMKG, BNPB, Ministry of Health (Kemenkes), KLHK air quality",
            internationalSource = "WHO Disease Outbreak News, GDACS, USGS Earthquake Hazards",
            comparabilityNote = "Separate physical event footprint (epicenter/basin) from affected administrative provinces.",
            methodologyNote = "Alert-driven map: remain calm when no threshold is crossed.",
            updateCadence = "Daily · Alert-driven",
            sampleHeadlineIdn = "BMKG / BNPB alert feed not connected yet.",
            sampleHeadlineIntl = "GDACS / WHO global alert feed not connected yet."
        ),

        // ==================== WEEKLY (14) ====================
        MonitoringQuestion(
            id = 13, horizon = Horizon.WEEKLY, isPriority = true,
            infoForm = InfoForm.INFO_ONLY, vizType = VizType.SCORECARD,
            indonesiaQuestion = "What improved and deteriorated in Indonesia this week?",
            internationalQuestion = "What improved and deteriorated internationally this week?",
            indonesiaSource = "Aggregated from verified daily releases (BI, BPS, IDX, ministries)",
            internationalSource = "IMF, BIS, central bank releases, verified wire reporting",
            comparabilityNote = "Directional scorecard summarizes net weekly signal balance across macro, prices, policy, and risk.",
            methodologyNote = "Two-column delta table: Improved / Unchanged / Deteriorated with evidence links.",
            updateCadence = "Weekly · Friday evening",
            sampleHeadlineIdn = "Balanced scorecard template awaiting weekly live roll-up.",
            sampleHeadlineIntl = "Global weekly scorecard template awaiting live roll-up."
        ),
        MonitoringQuestion(
            id = 14, horizon = Horizon.WEEKLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.RANKED_BARS,
            indonesiaQuestion = "Which food prices increased most this week?",
            internationalQuestion = "Which global food prices increased most this week?",
            indonesiaSource = "PIHPS Nasional, Bapanas weekly bulletin",
            internationalSource = "World Bank Pink Sheet, futures curve weekly close",
            comparabilityNote = "Focus on percentage change relative to 4-week rolling average to separate seasonal noise from shocks.",
            methodologyNote = "Top movers ranked by weekly % change.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "Top-5 staple risers & fallers across tracked consumer items.",
            sampleHeadlineIntl = "Weekly export grain, oilseed, and sugar price movers."
        ),
        MonitoringQuestion(
            id = 15, horizon = Horizon.WEEKLY, isPriority = true,
            infoForm = InfoForm.MAP_PLUS_INFO, vizType = VizType.MAP,
            indonesiaQuestion = "Which provinces face the highest food-price pressures?",
            internationalQuestion = "Which countries face acute food shortages or price spikes?",
            indonesiaSource = "PIHPS 38-province matrix, BPS regional inflation",
            internationalSource = "FEWS NET, WFP HungerMap, FAO GIEWS",
            comparabilityNote = "Equal-tile provincial cartogram avoids over-weighting sparsely populated islands geographically.",
            methodologyNote = "Choropleth tile map comparing province spread vs national median.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "38-province equal-tile food stress layout prepared.",
            sampleHeadlineIntl = "Country-level acute food insecurity alert monitor."
        ),
        MonitoringQuestion(
            id = 16, horizon = Horizon.WEEKLY, isPriority = true,
            infoForm = InfoForm.INFO_ONLY, vizType = VizType.SUMMARY_CARDS,
            indonesiaQuestion = "Which new laws and regulations matter in Indonesia?",
            internationalQuestion = "Which new foreign laws, tariffs, or sanctions matter?",
            indonesiaSource = "JDIH Setneg, Kemenkeu, Kemendag, OJK regulations",
            internationalSource = "US Federal Register, EU Official Journal, MOFCOM",
            comparabilityNote = "Track binding legal acts (UU, PP, PMK, PBI, POJK), not draft rumors without official status.",
            methodologyNote = "Summary cards listing instrument number, effective date, and affected sectors.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "Regulatory gazette digest ready for official sources.",
            sampleHeadlineIntl = "Cross-border trade rules, export controls, and sanctions log."
        ),
        MonitoringQuestion(
            id = 17, horizon = Horizon.WEEKLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.RANKED_BARS,
            indonesiaQuestion = "How did the rupiah perform against Asian currencies?",
            internationalQuestion = "Which global currencies gained or lost most?",
            indonesiaSource = "Bank Indonesia, regional central bank fixings (MYR, THB, PHP, SGD, KRW, CNY)",
            internationalSource = "BIS effective exchange rates, G10 & EM FX basket",
            comparabilityNote = "Comparing IDR against ASEAN peers isolates idiosyncratic domestic shocks from broad USD strength.",
            methodologyNote = "Weekly total FX change (%) vs USD ranked horizontally.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "IDR vs ASEAN-5 & CNY relative performance bars.",
            sampleHeadlineIntl = "Global major & EM FX weekly movers."
        ),
        MonitoringQuestion(
            id = 18, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.HEATMAP,
            indonesiaQuestion = "Which Indonesian stock sectors performed best and worst?",
            internationalQuestion = "Which global stock sectors led or lagged?",
            indonesiaSource = "IDX weekly sectoral report",
            internationalSource = "S&P / MSCI weekly sector returns",
            comparabilityNote = "Weekly view strips out single-day earnings or ex-dividend spikes.",
            methodologyNote = "5-day return matrix compared against 4-week trend.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "IDX weekly sector leadership heatmap.",
            sampleHeadlineIntl = "Global sector rotation heatmap."
        ),
        MonitoringQuestion(
            id = 19, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.PLUS_MINUS_BARS,
            indonesiaQuestion = "How much foreign capital entered or left Indonesia this week?",
            internationalQuestion = "Where did global fund money go this week?",
            indonesiaSource = "Bank Indonesia weekly foreign flow press release, IDX",
            internationalSource = "EPFR Global, IMF Capital Flows Tracker",
            comparabilityNote = "Combines equity, sovereign bond (SBN), and BI instrument (SRBI) flows where disclosed.",
            methodologyNote = "Net weekly flow bars (USD billion / IDR trillion).",
            updateCadence = "Weekly · BI release",
            sampleHeadlineIdn = "Net weekly SBN + SRBI + equity flow breakdown.",
            sampleHeadlineIntl = "DM vs EM bond and equity allocation flows."
        ),
        MonitoringQuestion(
            id = 20, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.TIMELINE_PLUS_INFO, vizType = VizType.TIMELINE,
            indonesiaQuestion = "Did fuel prices, subsidies, or energy policies change?",
            internationalQuestion = "Did OPEC+ supply policy or global energy policy change?",
            indonesiaSource = "ESDM, Pertamina non-subsidized monthly resets, MoF",
            internationalSource = "OPEC+ communiqués, IEA Oil Market Report, EU energy notices",
            comparabilityNote = "Subsidized fuels (Pertalite/Biosolar) change infrequently by decree; non-subsidized fuels adjust monthly.",
            methodologyNote = "Chronological policy event timeline with effective dates.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "Energy pricing & subsidy policy timeline.",
            sampleHeadlineIntl = "OPEC+ production quota & strategic reserve timeline."
        ),
        MonitoringQuestion(
            id = 21, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.TABLE_PLUS_INFO, vizType = VizType.TABLE_PLUS_MAP,
            indonesiaQuestion = "Which companies announced significant layoffs or investments?",
            internationalQuestion = "Which global firms announced major layoffs or capital investments?",
            indonesiaSource = "IDX keterbukaan informasi, BKPM, Ministry of Manpower (Kemnaker)",
            internationalSource = "SEC 8-K filings, verified corporate press releases",
            comparabilityNote = "Separate announced MoUs/commitments from realized capital expenditure.",
            methodologyNote = "Sortable ledger table showing sector, location, value, and verification status.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "Corporate investment & workforce disclosure tracker.",
            sampleHeadlineIntl = "Global capex, AI infrastructure, and restructuring ledger."
        ),
        MonitoringQuestion(
            id = 22, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.TIMELINE_PLUS_INFO, vizType = VizType.TIMELINE,
            indonesiaQuestion = "What political or social tensions are increasing in Indonesia?",
            internationalQuestion = "Which countries show rising political or social unrest?",
            indonesiaSource = "Verified local reporting, parliamentary minutes, official statements",
            internationalSource = "ACLED protest data, V-Dem briefs, international wire reports",
            comparabilityNote = "Avoid sensationalizing isolated demonstrations; log persistence, turnout, and institutional response.",
            methodologyNote = "Annotated event timeline with geographic scope.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "Institutional & civic tension log.",
            sampleHeadlineIntl = "Global unrest & governance stress monitor."
        ),
        MonitoringQuestion(
            id = 23, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.INFO_ONLY, vizType = VizType.NEWS_CARDS,
            indonesiaQuestion = "What important developments in China affect Indonesia?",
            internationalQuestion = "What changed inside China's economy and policy leadership?",
            indonesiaSource = "BPS trade by partner, BKPM China FDI, Indonesian nickel/coal releases",
            internationalSource = "NBS China, PBOC, MOFCOM, State Council readouts",
            comparabilityNote = "China is Indonesia's largest trading partner and key source of downstream industrial capital; focus on demand & policy spillover.",
            methodologyNote = "Structured briefs linking Beijing actions to Jakarta export/FDI channels.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "China demand & investment spillover brief.",
            sampleHeadlineIntl = "Domestic China stimulus, property, and CCP policy watch."
        ),
        MonitoringQuestion(
            id = 24, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE_PLUS_NEWS,
            indonesiaQuestion = "How do US interest rates and trade policy affect Indonesia?",
            internationalQuestion = "What changed in US monetary policy and trade policy?",
            indonesiaSource = "Bank Indonesia rate-differential note, Kemendag export exposure",
            internationalSource = "Federal Reserve speeches, FOMC minutes, USTR notices",
            comparabilityNote = "Track Fed-funds futures repricing alongside actual tariff executive orders.",
            methodologyNote = "Implied policy path line paired with verified policy note.",
            updateCadence = "Weekly",
            sampleHeadlineIdn = "US rate & tariff transmission channel to Indonesia.",
            sampleHeadlineIntl = "Fed path expectations & US trade measure tracker."
        ),
        MonitoringQuestion(
            id = 25, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Is Indonesia's policy uncertainty rising?",
            internationalQuestion = "Is geopolitical risk rising internationally?",
            indonesiaSource = "Economic Policy Uncertainty (EPU) proxies, domestic CDS 5Y",
            internationalSource = "Caldara–Iacoviello Geopolitical Risk (GPR) Index",
            comparabilityNote = "Academic text-based indices lag slightly; supplement with market-implied 5Y CDS.",
            methodologyNote = "Indexed time series with historical percentile line.",
            updateCadence = "Weekly / Monthly index",
            sampleHeadlineIdn = "Indonesia 5Y CDS & policy uncertainty benchmark.",
            sampleHeadlineIntl = "Caldara–Iacoviello GPR index monitor."
        ),
        MonitoringQuestion(
            id = 26, horizon = Horizon.WEEKLY, isPriority = false,
            infoForm = InfoForm.INFO_ONLY, vizType = VizType.CALENDAR,
            indonesiaQuestion = "What important developments should be monitored next week in Indonesia?",
            internationalQuestion = "What important developments should be monitored next week abroad?",
            indonesiaSource = "BI RDG calendar, BPS release schedule, DPR sitting agenda",
            internationalSource = "FOMC/ECB/BOJ calendars, IMF/G20 summits, BLS/Eurostat releases",
            comparabilityNote = "Scheduled events only; mark confirmed time in WIB (UTC+7).",
            methodologyNote = "Forward 7-day calendar ordered chronologically.",
            updateCadence = "Weekly · Sunday preview",
            sampleHeadlineIdn = "Upcoming BPS, BI, and MoF release dates.",
            sampleHeadlineIntl = "Upcoming central bank, macro data, and summit schedule."
        ),

        // ==================== MONTHLY (12) ====================
        MonitoringQuestion(
            id = 27, horizon = Horizon.MONTHLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE_PLUS_STACKED_BARS,
            indonesiaQuestion = "Is Indonesian inflation rising, and what are its underlying drivers?",
            internationalQuestion = "Is US, China, and Eurozone inflation rising?",
            indonesiaSource = "BPS Consumer Price Index (headline, core, volatile food, administered)",
            internationalSource = "US BLS (CPI/PCE), China NBS, Eurostat (HICP)",
            comparabilityNote = "Indonesia's CPI basket gives higher weight to food (~25%) than the US/EU; compare core inflation separately from headline.",
            methodologyNote = "Headline line overlaid on component contribution stacked bars.",
            updateCadence = "Monthly · 1st business day",
            sampleHeadlineIdn = "BPS CPI headline vs volatile food & administered components.",
            sampleHeadlineIntl = "US, Eurozone, and China headline vs core CPI trends."
        ),
        MonitoringQuestion(
            id = 28, horizon = Horizon.MONTHLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.STEP_LINE,
            indonesiaQuestion = "Did Bank Indonesia change its benchmark interest rate?",
            internationalQuestion = "Did the Fed, ECB, or PBOC change interest rates?",
            indonesiaSource = "Bank Indonesia (BI-Rate, RDG statement)",
            internationalSource = "Federal Reserve (FFR), ECB (DFR), PBOC (LPR / 7-day repo)",
            comparabilityNote = "Real policy rates (policy rate minus core inflation) are more comparable across regimes than nominal rates.",
            methodologyNote = "Step-line chart of policy corridor with exact meeting dates.",
            updateCadence = "Monthly · Policy meeting",
            sampleHeadlineIdn = "BI-Rate decision step series & corridor spread.",
            sampleHeadlineIntl = "Major central bank policy-rate step comparison."
        ),
        MonitoringQuestion(
            id = 29, horizon = Horizon.MONTHLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.PLUS_MINUS_BARS,
            indonesiaQuestion = "Is Indonesia's trade balance in surplus or deficit?",
            internationalQuestion = "Is world merchandise trade growing?",
            indonesiaSource = "BPS monthly foreign trade statistics",
            internationalSource = "CPB World Trade Monitor, WTO merchandise trade barometer",
            comparabilityNote = "Break out oil & gas balance vs non-oil & gas balance to isolate commodity-price effects.",
            methodologyNote = "Signed monthly surplus/deficit bars in USD billion.",
            updateCadence = "Monthly · Mid-month",
            sampleHeadlineIdn = "Oil & gas vs non-oil & gas trade balance series.",
            sampleHeadlineIntl = "Global real merchandise trade volume growth."
        ),
        MonitoringQuestion(
            id = 30, horizon = Horizon.MONTHLY, isPriority = true,
            infoForm = InfoForm.TABLE_PLUS_INFO, vizType = VizType.PROGRESS_BARS,
            indonesiaQuestion = "Is the Indonesian state budget (APBN) on target?",
            internationalQuestion = "Which major economies' budgets show fiscal stress?",
            indonesiaSource = "Ministry of Finance APBN KiTa monthly report",
            internationalSource = "IMF Fiscal Monitor, US Treasury Monthly Statement",
            comparabilityNote = "Track revenue, expenditure, primary balance, and deficit vs the 3% of GDP statutory cap.",
            methodologyNote = "Year-to-date realization progress bars against annual APBN targets.",
            updateCadence = "Monthly · APBN KiTa",
            sampleHeadlineIdn = "YTD revenue, spending, and primary balance vs APBN target.",
            sampleHeadlineIntl = "G20 deficit & interest-service-to-revenue watchlist."
        ),
        MonitoringQuestion(
            id = 31, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Are Indonesia's foreign-exchange reserves sufficient?",
            internationalQuestion = "Which emerging economies are low on FX reserves?",
            indonesiaSource = "Bank Indonesia monthly reserve assets release",
            internationalSource = "IMF ARA metric, national central bank COFER disclosures",
            comparabilityNote = "Measure reserves in months of imports + short-term government debt service, not headline USD alone.",
            methodologyNote = "Monthly stock line with 3-month import adequacy benchmark.",
            updateCadence = "Monthly · Early month",
            sampleHeadlineIdn = "BI FX reserves (USD bn & import-cover months).",
            sampleHeadlineIntl = "IMF Assessing Reserve Adequacy (ARA) comparison."
        ),
        MonitoringQuestion(
            id = 32, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE_50_MARK,
            indonesiaQuestion = "Is Indonesian manufacturing activity expanding?",
            internationalQuestion = "Is global manufacturing expanding?",
            indonesiaSource = "S&P Global Indonesia Manufacturing PMI, Bank Indonesia PMI-BI",
            internationalSource = "J.P. Morgan Global Manufacturing PMI, ISM, NBS China PMI",
            comparabilityNote = "50.0 marks neutral expansion/contraction threshold. Always check new orders vs output sub-indices.",
            methodologyNote = "Diffusion line anchored with dashed 50.0 threshold rule.",
            updateCadence = "Monthly · 1st business day",
            sampleHeadlineIdn = "Indonesia Manufacturing PMI vs 50.0 expansion line.",
            sampleHeadlineIntl = "Global, US, EU, and China PMI diffusion series."
        ),
        MonitoringQuestion(
            id = 33, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Are Indonesian consumers confident?",
            internationalQuestion = "Are US, China, and Eurozone consumers confident?",
            indonesiaSource = "Bank Indonesia Consumer Survey (IKK / CCI)",
            internationalSource = "University of Michigan, Conference Board, EC Consumer Confidence",
            comparabilityNote = "Index scales differ across countries (Indonesia >100 = optimistic); normalize as z-score or YoY change for comparisons.",
            methodologyNote = "Monthly sentiment index separated into current conditions & expectations.",
            updateCadence = "Monthly",
            sampleHeadlineIdn = "BI Consumer Confidence Index (IKK) > 100 optimism mark.",
            sampleHeadlineIntl = "Major economy sentiment Z-score tracker."
        ),
        MonitoringQuestion(
            id = 34, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.SMALL_MULTIPLES,
            indonesiaQuestion = "Are retail sales and vehicle sales growing?",
            internationalQuestion = "Is global consumer spending growing?",
            indonesiaSource = "Bank Indonesia Real Sales Index (IPR), Gaikindo auto sales",
            internationalSource = "US Census Retail Sales, Eurostat, China NBS retail",
            comparabilityNote = "Wholesale car sales (Gaikindo) reflect dealer stocking; cross-check retail registrations and motorcycle sales (AISI).",
            methodologyNote = "Small multiples tracking YoY % growth by spending category.",
            updateCadence = "Monthly",
            sampleHeadlineIdn = "IPR retail, Gaikindo car, and AISI motorcycle panels.",
            sampleHeadlineIntl = "Major economy real retail spending multiples."
        ),
        MonitoringQuestion(
            id = 35, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Is bank credit growing in Indonesia?",
            internationalQuestion = "Is global credit tightening or expanding?",
            indonesiaSource = "OJK, Bank Indonesia monthly banking statistics",
            internationalSource = "BIS Credit-to-GDP statistics, Fed SLOOS, ECB BLS",
            comparabilityNote = "Break credit down into working capital, investment, and household consumption loans.",
            methodologyNote = "YoY nominal and inflation-adjusted credit growth lines.",
            updateCadence = "Monthly",
            sampleHeadlineIdn = "OJK / BI loan growth vs third-party deposit (DPK) growth.",
            sampleHeadlineIntl = "Global bank lending standards survey tracker."
        ),
        MonitoringQuestion(
            id = 36, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.TWO_LINES,
            indonesiaQuestion = "Is tax revenue growing?",
            internationalQuestion = "Which governments are experiencing revenue shortfalls?",
            indonesiaSource = "Ministry of Finance APBN KiTa (PPh, PPN, customs)",
            internationalSource = "OECD Revenue Statistics, national treasury bulletins",
            comparabilityNote = "Watch commodity windfall volatility inside corporate tax and non-tax revenues (PNBP).",
            methodologyNote = "Dual line comparing cumulative actual revenue vs prior year.",
            updateCadence = "Monthly",
            sampleHeadlineIdn = "Core tax collection vs commodity/PNBP revenue lines.",
            sampleHeadlineIntl = "Major economy fiscal revenue trajectory."
        ),
        MonitoringQuestion(
            id = 37, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.RANKED_BARS,
            indonesiaQuestion = "Which Indonesian exports and destination markets changed most?",
            internationalQuestion = "Which countries gained or lost global export share?",
            indonesiaSource = "BPS HS-2 digit export releases",
            internationalSource = "UN Comtrade, WTO quarterly trade statistics",
            comparabilityNote = "Values fluctuate sharply with commodity prices; monitor shipment volumes (tonnage) alongside USD values.",
            methodologyNote = "Ranked bar chart of top export products & destination countries (YoY).",
            updateCadence = "Monthly",
            sampleHeadlineIdn = "CPO, coal, iron/steel/nickel, and footwear export shifts.",
            sampleHeadlineIntl = "Global manufacturing & commodity export share shifts."
        ),
        MonitoringQuestion(
            id = 38, horizon = Horizon.MONTHLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE_PLUS_RANGE,
            indonesiaQuestion = "What is the current GDP nowcast for Indonesia?",
            internationalQuestion = "What is the global growth nowcast?",
            indonesiaSource = "Derived from BPS, BI, PMI & trade data (or fallback to latest official BPS GDP)",
            internationalSource = "Atlanta Fed GDPNow, IMF WEO interim updates, OECD Economic Outlook",
            comparabilityNote = "NEVER label a nowcast as official GDP. Explicitly show uncertainty band and model inputs.",
            methodologyNote = "Dynamic factor / bridge model indicator; fallback to official BPS 5.47% (Q3 2026) when inputs are missing.",
            updateCadence = "Monthly · Explicit nowcast",
            status = ObservationStatus.OFFICIAL,
            verifiedSeries = indonesiaGdpSeries,
            sampleHeadlineIdn = "Nowcast model pending live high-frequency inputs — displaying official Q3 2026 BPS GDP: 5.47% YoY.",
            sampleHeadlineIntl = "IMF / Atlanta Fed GDPNow feed pending live connector."
        ),

        // ==================== QUARTERLY (7) ====================
        MonitoringQuestion(
            id = 39, horizon = Horizon.QUARTERLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.COLUMNS,
            indonesiaQuestion = "How fast is Indonesia's GDP growing?",
            internationalQuestion = "How fast are major global economies growing?",
            indonesiaSource = "BPS Quarterly National Accounts",
            internationalSource = "BEA (US), Eurostat (EU), NBS (China), Cabinet Office (Japan), OECD",
            comparabilityNote = "US headlines report annualized QoQ saar, while Indonesia and China report YoY. Always standardize basis before side-by-side ranking.",
            methodologyNote = "Quarterly YoY % real GDP columns with exact value labels.",
            updateCadence = "Quarterly · ~35 days post-quarter",
            status = ObservationStatus.OFFICIAL,
            verifiedSeries = indonesiaGdpSeries,
            sampleHeadlineIdn = "Q3 2026: 5.47% YoY (Q2: 5.29%, Q1: 5.61%, Q4 25: 5.39%, Q3 25: 5.04%).",
            sampleHeadlineIntl = "Major economy YoY real GDP comparison awaiting live release feeds."
        ),
        MonitoringQuestion(
            id = 40, horizon = Horizon.QUARTERLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.STACKED_BARS,
            indonesiaQuestion = "What expenditure and production sectors are driving Indonesia's GDP?",
            internationalQuestion = "What components are driving global growth?",
            indonesiaSource = "BPS National Accounts (household, gov't, investment, net exports)",
            internationalSource = "OECD Quarterly National Accounts, IMF WEO",
            comparabilityNote = "Household consumption accounts for >50% of Indonesia's GDP; watch gross fixed capital formation (PMTB) separately.",
            methodologyNote = "Stacked contribution bars summing to headline YoY growth.",
            updateCadence = "Quarterly",
            sampleHeadlineIdn = "Household consumption vs investment, gov't, and net exports.",
            sampleHeadlineIntl = "Consumption vs capex & trade drivers across US, EU, and China."
        ),
        MonitoringQuestion(
            id = 41, horizon = Horizon.QUARTERLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE_PLUS_CAP,
            indonesiaQuestion = "How large is Indonesian government debt relative to GDP?",
            internationalQuestion = "Which countries carry the highest public debt ratios?",
            indonesiaSource = "Ministry of Finance DJPPR (via press reports checked 28 Dec 2026)",
            internationalSource = "IMF Global Debt Database, BIS public debt series",
            comparabilityNote = "Indonesia reports central government debt (statutory 60% cap); many peers report general government (incl. local/SOE).",
            methodologyNote = "Debt/GDP line plotted beneath 60% statutory ceiling line.",
            updateCadence = "Quarterly",
            status = ObservationStatus.VERIFIED_SNAPSHOT,
            verifiedSeries = debtToGdpSeries,
            sampleHeadlineIdn = "Checked: 40.30% of GDP (Sep 2026), down from 41.26% (Jun 2026).",
            sampleHeadlineIntl = "IMF general-government debt comparison pending live feed."
        ),
        MonitoringQuestion(
            id = 42, horizon = Horizon.QUARTERLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.STACKED_AREA,
            indonesiaQuestion = "How much external debt does Indonesia hold (public and private)?",
            internationalQuestion = "Where is external debt stress rising internationally?",
            indonesiaSource = "Bank Indonesia Statistik Utang Luar Negeri (SULNI)",
            internationalSource = "World Bank International Debt Statistics, IMF",
            comparabilityNote = "Evaluate currency mismatch, remaining maturity, and share of hedged corporate debt.",
            methodologyNote = "Stacked area splitting sovereign/central bank vs private corporate debt.",
            updateCadence = "Quarterly",
            sampleHeadlineIdn = "Public vs private external debt ratio & short-term share.",
            sampleHeadlineIntl = "EM external financing stress heatmap."
        ),
        MonitoringQuestion(
            id = 43, horizon = Horizon.QUARTERLY, isPriority = false,
            infoForm = InfoForm.MAP_PLUS_INFO, vizType = VizType.MAP,
            indonesiaQuestion = "Where is domestic and foreign investment (PMDN & PMA) rising?",
            internationalQuestion = "Where is global foreign direct investment (FDI) flowing?",
            indonesiaSource = "BKPM / Ministry of Investment quarterly realization",
            internationalSource = "UNCTAD World Investment Report, OECD FDI in Figures",
            comparabilityNote = "BKPM realization excludes banking and upstream oil & gas; reconcile with BI Balance of Payments FDI.",
            methodologyNote = "Regional tile map comparing Java vs outside-Java investment share.",
            updateCadence = "Quarterly",
            sampleHeadlineIdn = "Java vs outer-island downstream industrial FDI map.",
            sampleHeadlineIntl = "Global greenfield & cross-border M&A FDI flows."
        ),
        MonitoringQuestion(
            id = 44, horizon = Horizon.QUARTERLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.PLUS_MINUS_BARS,
            indonesiaQuestion = "Is Indonesia's current account deficit widening or narrowing?",
            internationalQuestion = "Which countries have large current-account imbalances?",
            indonesiaSource = "Bank Indonesia Balance of Payments (NPI)",
            internationalSource = "IMF Balance of Payments, OECD",
            comparabilityNote = "Goods surpluses often offset services deficits and primary income outflows (repatriated dividends/interest).",
            methodologyNote = "Quarterly % of GDP signed bar series.",
            updateCadence = "Quarterly",
            sampleHeadlineIdn = "Trade surplus vs primary income & services balance.",
            sampleHeadlineIntl = "Major global surplus & deficit countries (% of GDP)."
        ),
        MonitoringQuestion(
            id = 45, horizon = Horizon.QUARTERLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.LINE,
            indonesiaQuestion = "Are banking asset quality and non-performing loans (NPL) rising?",
            internationalQuestion = "Is banking stress rising anywhere globally?",
            indonesiaSource = "OJK Banking Surveillance & Financial System Stability Report",
            internationalSource = "IMF Financial Soundness Indicators, BIS, ECB/Fed reports",
            comparabilityNote = "Inspect loan-at-risk (LaR) and restructured loans alongside headline gross NPL to detect latent stress.",
            methodologyNote = "Quarterly gross NPL, net NPL, and Loan-at-Risk ratio lines.",
            updateCadence = "Quarterly",
            sampleHeadlineIdn = "Headline NPL vs Loan-at-Risk and CAR capital buffer.",
            sampleHeadlineIntl = "Global commercial real estate & regional bank stress watch."
        ),

        // ==================== YEARLY (5) ====================
        MonitoringQuestion(
            id = 46, horizon = Horizon.YEARLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.BARS_BY_GROUP,
            indonesiaQuestion = "Are more people finding decent, formal employment in Indonesia?",
            internationalQuestion = "Where is unemployment or informality rising globally?",
            indonesiaSource = "BPS Sakernas (National Labor Force Survey, Feb & Aug)",
            internationalSource = "ILO World Employment and Social Outlook, OECD",
            comparabilityNote = "Headline unemployment masks high informal employment (>50% in Indonesia) and youth underemployment.",
            methodologyNote = "Grouped bars comparing formal vs informal share by age & province.",
            updateCadence = "Semi-annual / Annual",
            sampleHeadlineIdn = "Formal vs informal employment & youth unemployment cohorts.",
            sampleHeadlineIntl = "Global labor-force participation & youth jobless rates."
        ),
        MonitoringQuestion(
            id = 47, horizon = Horizon.YEARLY, isPriority = true,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.TWO_LINES,
            indonesiaQuestion = "Are poverty and inequality (Gini) falling in Indonesia?",
            internationalQuestion = "Is extreme global poverty falling?",
            indonesiaSource = "BPS Susenas (Mar & Sep national poverty line & Gini ratio)",
            internationalSource = "World Bank Poverty & Inequality Platform (PPP \$2.15 / \$3.65 / \$6.85)",
            comparabilityNote = "BPS national poverty line uses local caloric/non-food baskets and differs materially from World Bank PPP lines.",
            methodologyNote = "Dual trend line showing urban vs rural poverty headcount and Gini.",
            updateCadence = "Semi-annual / Annual",
            sampleHeadlineIdn = "National poverty line vs World Bank lower-middle-income PPP line.",
            sampleHeadlineIntl = "Global extreme poverty headcount trajectory."
        ),
        MonitoringQuestion(
            id = 48, horizon = Horizon.YEARLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.TWO_LINES,
            indonesiaQuestion = "Are real wages beating inflation in Indonesia?",
            internationalQuestion = "Are real wages rising worldwide?",
            indonesiaSource = "BPS Sakernas wage data deflated by CPI; provincial UMP decrees",
            internationalSource = "ILO Global Wage Report, OECD real wage trackers",
            comparabilityNote = "Minimum wages (UMP) govern formal workers only; inspect agricultural/informal daily real wages too.",
            methodologyNote = "Nominal wage growth line overlaid against CPI inflation line.",
            updateCadence = "Annual",
            sampleHeadlineIdn = "Formal wage & UMP vs headline and food-basket inflation.",
            sampleHeadlineIntl = "OECD real wage purchasing-power recovery tracker."
        ),
        MonitoringQuestion(
            id = 49, horizon = Horizon.YEARLY, isPriority = false,
            infoForm = InfoForm.CHART_PLUS_INFO, vizType = VizType.COMPARE_BARS,
            indonesiaQuestion = "Are health and education outcomes improving in Indonesia?",
            internationalQuestion = "How does Indonesia rank against peer economies?",
            indonesiaSource = "BPS Human Development Index (IPM), Kemenkes, Kemendikbudristek",
            internationalSource = "OECD PISA, UNDP Human Development Report, World Bank HCI",
            comparabilityNote = "Compare against ASEAN peers (Vietnam, Thailand, Malaysia, Philippines) adjusting for GDP per capita.",
            methodologyNote = "Grouped comparison bars for learning scores, stunting, and life expectancy.",
            updateCadence = "Annual / Triennial (PISA)",
            sampleHeadlineIdn = "IPM, stunting prevalence, and literacy/numeracy progress.",
            sampleHeadlineIntl = "PISA reading/math/science benchmarks vs ASEAN peers."
        ),
        MonitoringQuestion(
            id = 50, horizon = Horizon.YEARLY, isPriority = false,
            infoForm = InfoForm.TABLE_PLUS_INFO, vizType = VizType.BULLET_CHART,
            indonesiaQuestion = "Did the Indonesian government meet its official macro and development targets?",
            internationalQuestion = "Are global development goals (SDGs) on track?",
            indonesiaSource = "Bappenas RPJMN / RKP evaluations, MoF audited LKPP",
            internationalSource = "UN SDG Progress Report, World Bank",
            comparabilityNote = "Always compare official targets set at the start of the cycle (not revised mid-year targets) against audited outcomes.",
            methodologyNote = "Bullet chart: actual outcome bar vs original official target marker.",
            updateCadence = "Annual · Post-audit",
            sampleHeadlineIdn = "APBN & RPJMN target-vs-actual accountability scorecard.",
            sampleHeadlineIntl = "Global SDG trajectory assessment."
        )
    )

    fun questionsForHorizon(horizon: Horizon, priorityOnly: Boolean, formFilter: InfoForm?): List<MonitoringQuestion> {
        return allQuestions.filter { q ->
            q.horizon == horizon &&
                (!priorityOnly || q.isPriority) &&
                (formFilter == null || q.infoForm == formFilter)
        }
    }
}
