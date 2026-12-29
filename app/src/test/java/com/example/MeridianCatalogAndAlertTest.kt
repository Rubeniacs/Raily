package com.example

import com.example.data.catalog.ElectionsCatalog
import com.example.data.catalog.IndicatorCatalog
import com.example.data.catalog.PersonalCatalog
import com.example.domain.AlertDomain
import com.example.domain.AlertEngine
import com.example.domain.AlertSeverity
import com.example.domain.HistoricalEra
import com.example.domain.Horizon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeridianCatalogAndAlertTest {

    @Test
    fun indicatorCatalogPreservesAll50QuestionsAcrossFiveHorizons() {
        val all = IndicatorCatalog.allQuestions
        assertEquals(50, all.size)
        assertEquals(50, all.map { it.id }.toSet().size)
        assertEquals(12, all.count { it.horizon == Horizon.DAILY })
        assertEquals(14, all.count { it.horizon == Horizon.WEEKLY })
        assertEquals(12, all.count { it.horizon == Horizon.MONTHLY })
        assertEquals(7, all.count { it.horizon == Horizon.QUARTERLY })
        assertEquals(5, all.count { it.horizon == Horizon.YEARLY })
        assertTrue(all.all { it.indonesiaQuestion.isNotBlank() && it.internationalQuestion.isNotBlank() })
        assertTrue(all.all { it.indonesiaSource.isNotBlank() && it.internationalSource.isNotBlank() })
    }

    @Test
    fun alertEngineReturnsCalmUnderStrictThresholdsAndTriggersWhenRelaxed() {
        val calmEval = AlertEngine.evaluate(AlertEngine.defaultRules)
        assertEquals(5, calmEval.size)
        assertTrue("Default strict thresholds should stay calm on checked snapshot", calmEval.all { it.isCalm })

        val relaxedRules = AlertEngine.defaultRules.map { rule ->
            if (rule.domain == AlertDomain.COST_OF_LIVING) {
                rule.copy(absoluteThresholdPct = 0.5, minSeverity = AlertSeverity.LOW, minConfidencePct = 50)
            } else {
                rule
            }
        }
        val relaxedEval = AlertEngine.evaluate(relaxedRules)
        val costCheck = relaxedEval.first { it.domain == AlertDomain.COST_OF_LIVING }
        assertTrue("Relaxed rule should surface checked Brent oil signal", costCheck.triggeredSignals.isNotEmpty())
    }

    @Test
    fun electionsCatalogDataIntegrityChecks() {
        assertEquals(7, ElectionsCatalog.us2024SwingStates.size)
        assertEquals(435.0, ElectionsCatalog.usHouse2026Seats.sumOf { it.value }, 0.01)
        assertEquals(100.0, ElectionsCatalog.usSenate2026Seats.sumOf { it.value }, 0.01)
        assertEquals(100.0, ElectionsCatalog.indonesia2024Presidential.sumOf { it.value }, 0.05)
        assertEquals(38, ElectionsCatalog.indonesia38Tiles.size)
        assertEquals(
            38,
            ElectionsCatalog.indonesia38Tiles.map { it.gridRow to it.gridCol }.toSet().size
        )
    }

    @Test
    fun personalCatalogHasPrimaryBookFourErasAndIndonesiaHistory() {
        assertEquals(1, PersonalCatalog.editorialBooks.count { it.isPrimary })
        assertTrue(PersonalCatalog.editorialBooks.size >= 5)
        assertEquals(10, PersonalCatalog.nytBestsellersRef.size)
        val eras = PersonalCatalog.historicalEvents.map { it.era }.toSet()
        assertTrue(eras.containsAll(setOf(
            HistoricalEra.ANCIENT,
            HistoricalEra.MEDIEVAL,
            HistoricalEra.EARLY_MODERN,
            HistoricalEra.MODERN,
            HistoricalEra.INDONESIA
        )))
        assertEquals(14, PersonalCatalog.defaultInterests.size)
    }
}
