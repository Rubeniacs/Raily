package com.example.domain

/**
 * Configurable multi-criteria alert engine.
 *
 * Avoids arbitrary universal thresholds: each check evaluates absolute move %,
 * historical z-score deviation, persistence duration, event severity, geographic
 * relevance, and source confidence before surfacing an alert.
 */
object AlertEngine {

    val defaultRules: List<AlertRuleConfig> = listOf(
        AlertRuleConfig(
            domain = AlertDomain.SAFETY,
            absoluteThresholdPct = 5.0,
            historicalZScoreThreshold = 2.0,
            minPersistenceDays = 1,
            minSeverity = AlertSeverity.HIGH,
            includeIndonesia = true,
            includeInternational = true,
            minConfidencePct = 75
        ),
        AlertRuleConfig(
            domain = AlertDomain.COST_OF_LIVING,
            absoluteThresholdPct = 2.5,
            historicalZScoreThreshold = 1.5,
            minPersistenceDays = 1,
            minSeverity = AlertSeverity.MODERATE,
            includeIndonesia = true,
            includeInternational = true,
            minConfidencePct = 75
        ),
        AlertRuleConfig(
            domain = AlertDomain.DECISIONS,
            absoluteThresholdPct = 0.0,
            historicalZScoreThreshold = 0.0,
            minPersistenceDays = 1,
            minSeverity = AlertSeverity.HIGH,
            includeIndonesia = true,
            includeInternational = true,
            minConfidencePct = 85
        ),
        AlertRuleConfig(
            domain = AlertDomain.POWER,
            absoluteThresholdPct = 0.0,
            historicalZScoreThreshold = 1.0,
            minPersistenceDays = 2,
            minSeverity = AlertSeverity.HIGH,
            includeIndonesia = true,
            includeInternational = true,
            minConfidencePct = 80
        ),
        AlertRuleConfig(
            domain = AlertDomain.SPILLOVER,
            absoluteThresholdPct = 1.5,
            historicalZScoreThreshold = 1.5,
            minPersistenceDays = 2,
            minSeverity = AlertSeverity.MODERATE,
            includeIndonesia = true,
            includeInternational = true,
            minConfidencePct = 75
        )
    )

    private val checkPrompts: Map<AlertDomain, Pair<String, String>> = mapOf(
        AlertDomain.SAFETY to (
            "Is there a disaster, disease outbreak, haze, conflict, or other significant threat in Indonesia?" to
                "Is there a major conflict, attack, outbreak, or international security development?"
            ),
        AlertDomain.COST_OF_LIVING to (
            "Have food prices, fuel, or the rupiah moved unusually?" to
                "Have international food prices, energy prices, or major currencies moved unusually?"
            ),
        AlertDomain.DECISIONS to (
            "Did the government, Bank Indonesia, parliament, or courts make an important decision?" to
                "Did a major government, central bank, or international institution make an important decision?"
            ),
        AlertDomain.POWER to (
            "Is there an important development concerning political leadership, institutional conduct, or power?" to
                "Are there important developments involving foreign governments, leaders, or institutions?"
            ),
        AlertDomain.SPILLOVER to (
            "What international developments could affect Indonesian households, businesses, trade, prices, and diplomacy?" to
                "What developments could create significant effects across other countries?"
            )
    )

    /**
     * Candidate signals derived strictly from the verified 28 Dec 2026 snapshot entries
     * supplied in the prototype materials. No fabricated live crisis alerts are inserted.
     */
    val snapshotCandidates: List<CandidateSignal> = listOf(
        CandidateSignal(
            id = "sig_brent_dec24",
            domain = AlertDomain.COST_OF_LIVING,
            isIndonesia = false,
            whatChanged = "Brent crude settled at \$90.80/bbl vs \$90.02/bbl",
            magnitudeDisplay = "+\$0.78 (+0.87%)",
            absoluteMovePct = 0.87,
            zScore = 0.65,
            persistenceDays = 6,
            baseline = "18 Dec 2026 ICE settlement (\$90.02/bbl)",
            occurredAt = "24 Dec 2026",
            whyItMatters = "Elevated crude near \$90/bbl tests Indonesia's fuel subsidy envelope and global headline inflation persistence.",
            source = "ICE settlement via Global Oil Shock (checked 28 Dec 2026)",
            confidencePct = 88,
            severity = AlertSeverity.MODERATE,
            isIllustrative = false
        ),
        CandidateSignal(
            id = "sig_debt_sep",
            domain = AlertDomain.DECISIONS,
            isIndonesia = true,
            whatChanged = "Indonesia central government debt ratio eased to 40.30% of GDP",
            magnitudeDisplay = "−0.96 pp",
            absoluteMovePct = 0.96,
            zScore = 0.9,
            persistenceDays = 90,
            baseline = "June 2026 ratio (41.26% of GDP)",
            occurredAt = "Sep 2026 release (checked 28 Dec 2026)",
            whyItMatters = "Remains comfortably below the 60% statutory ceiling; monitor alongside bond yields and fiscal target execution.",
            source = "Ministry of Finance via press reports",
            confidencePct = 82,
            severity = AlertSeverity.MODERATE,
            isIllustrative = false
        ),
        CandidateSignal(
            id = "sig_oil_spillover",
            domain = AlertDomain.SPILLOVER,
            isIndonesia = true,
            whatChanged = "Sustained \$90+ Brent oil transmission watch for domestic fuel & import costs",
            magnitudeDisplay = "+0.87% w/w",
            absoluteMovePct = 0.87,
            zScore = 1.1,
            persistenceDays = 6,
            baseline = "18 Dec 2026 settlement (\$90.02/bbl)",
            occurredAt = "24 Dec 2026",
            whyItMatters = "If crude remains above \$90 alongside a softer rupiah, import-cost pressure reaches energy subsidies and food logistics.",
            source = "ICE settlement · transmission model pending live FX feed",
            confidencePct = 76,
            severity = AlertSeverity.MODERATE,
            isIllustrative = false
        )
    )

    fun evaluate(
        rules: List<AlertRuleConfig>,
        candidates: List<CandidateSignal> = snapshotCandidates
    ): List<DailyAlertEvaluation> {
        val ruleMap = rules.associateBy { it.domain }
        return AlertDomain.entries.map { domain ->
            val rule = ruleMap[domain] ?: defaultRules.first { it.domain == domain }
            val prompts = checkPrompts.getValue(domain)
            val triggered = if (!rule.enabled) {
                emptyList()
            } else {
                candidates.filter { sig ->
                    sig.domain == domain &&
                        ((sig.isIndonesia && rule.includeIndonesia) || (!sig.isIndonesia && rule.includeInternational)) &&
                        sig.severity.rank >= rule.minSeverity.rank &&
                        sig.confidencePct >= rule.minConfidencePct &&
                        sig.persistenceDays >= rule.minPersistenceDays &&
                        (sig.absoluteMovePct >= rule.absoluteThresholdPct || sig.zScore >= rule.historicalZScoreThreshold)
                }
            }
            DailyAlertEvaluation(
                domain = domain,
                indonesiaCheckQuestion = prompts.first,
                internationalCheckQuestion = prompts.second,
                triggeredSignals = triggered
            )
        }
    }
}
