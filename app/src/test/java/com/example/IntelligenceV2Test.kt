package com.example

import com.example.data.remote.IntelligenceV2Fetcher
import com.example.domain.AppLanguage
import com.example.domain.BriefingSection
import com.example.domain.CompanyProjectDossier
import com.example.domain.EditorialTier
import com.example.domain.PermanentQuestions150Catalog
import com.example.domain.ScientificDossier
import com.example.domain.TechProjectStage
import com.example.domain.V2BriefingItem
import com.example.domain.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceV2Test {

    @Test
    fun permanent150CatalogHasExactCountTenCategoriesAndZeroVoc() {
        val all = PermanentQuestions150Catalog.all150
        assertEquals(150, all.size)
        val byCat = all.groupBy { it.categoryCode }
        assertEquals(10, byCat.size)
        byCat.values.forEach { list -> assertEquals(15, list.size) }
        all.forEach { q ->
            assertTrue(q.questionId.isNotBlank())
            assertTrue(q.questionEn.isNotBlank())
            assertFalse("VOC must be removed from ${q.code}", q.questionId.lowercase().contains("voc"))
            assertFalse("VOC must be removed from ${q.code}", q.questionEn.lowercase().contains("voc"))
        }
    }

    @Test
    fun techStageClassifierDistinguishesSpeculativeFromConfirmed() {
        assertEquals(
            TechProjectStage.SPECULATIVE,
            PermanentQuestions150Catalog.classifyTechStage("Apple reportedly could build glasses", "unconfirmed rumor")
        )
        assertEquals(
            TechProjectStage.PROTOTYPE,
            PermanentQuestions150Catalog.classifyTechStage("NVIDIA silicon photonics lab prototype", "proof of concept demo")
        )
        assertEquals(
            TechProjectStage.COMMERCIAL_RELEASE,
            PermanentQuestions150Catalog.classifyTechStage("OpenAI model now available globally", "generally available")
        )
    }

    @Test
    fun sanitizerStripsHtmlShortcodesAndCcByArtifacts() {
        val dirty = "<p>[caption id='x']Policy update[/caption] {{cite}} `code` CC-BY 3.0 cc by 3.o CC.BY-ND 4.0 Creative Commons Attribution.</p>"
        val clean = IntelligenceV2Fetcher.sanitizeClean(dirty)
        assertFalse(clean.contains("<p>"))
        assertFalse(clean.contains("[caption"))
        assertFalse(clean.contains("{{cite}}"))
        assertFalse(clean.contains("`"))
        assertFalse(clean.lowercase().contains("cc-by"))
        assertFalse(clean.lowercase().contains("cc by"))
        assertFalse(clean.lowercase().contains("cc.by"))
        assertFalse(clean.lowercase().contains("3.o"))
        assertFalse(clean.lowercase().contains("creative commons"))
        assertTrue(clean.contains("Policy update"))
    }

    @Test
    fun curatedEditionDeduplicatesPromotesMustKnowAndSupportsQuietDay() {
        val quiet = IntelligenceV2Fetcher.buildCuratedEdition(emptyList(), "2026-12-30")
        assertTrue(quiet.isQuietDay)
        assertEquals(0, quiet.selectedCount)
        assertEquals(150, quiet.monitoredQuestions)

        val item1 = sampleItem("id_1", "Q017", "B", "https://federalregister.gov/d/1", 92)
        val dup = sampleItem("id_2", "Q017", "B", "https://federalregister.gov/d/1", 90)
        val sci = sampleItem("id_3", "Q107", "H", "https://arxiv.org/abs/2612.11111", 88)
        val tech = sampleItem("id_4", "Q093", "G", "https://blogs.nvidia.com/post/1", 85)

        val edition = IntelligenceV2Fetcher.buildCuratedEdition(listOf(item1, dup, sci, tech), "2026-12-30")
        assertEquals(3, edition.selectedCount)
        assertEquals(1, edition.suppressedDuplicates)
        assertTrue(edition.mustKnowCount in 1..5)

        val json = IntelligenceV2Fetcher.serializeEdition(edition)
        val restored = IntelligenceV2Fetcher.deserializeEdition(json)
        assertEquals(edition.selectedCount, restored.selectedCount)
        assertEquals(edition.items.first().questionCode, restored.items.first().questionCode)
        assertEquals("id", restored.items.first { it.id == "id_1" }.contentLang)
    }

    @Test
    fun multiParagraphExtractorAndHumanDatesPreserveCleanReadingFormat() {
        val html = """
            <div>
              <p>Paragraf pertama menjelaskan kebijakan fiskal dan dampaknya terhadap belanja publik daerah secara mendalam.</p>
              <figure><img src="https://counter.theconversation.com/pixel.png" /><figcaption>Caption</figcaption></figure>
              <p>Paragraf kedua menguraikan mekanisme alokasi anggaran serta implikasi jangka panjang bagi produktivitas ekonomi nasional.</p>
              <p>Baca juga: tautan promosi</p>
            </div>
        """.trimIndent()
        val prose = IntelligenceV2Fetcher.extractCleanParagraphProse(html)
        assertTrue(prose.contains("\n\n"))
        assertTrue(prose.contains("Paragraf pertama"))
        assertTrue(prose.contains("Paragraf kedua"))
        assertFalse(prose.contains("Baca juga"))

        val idDate = IntelligenceV2Fetcher.formatHumanDate("2026-08-17", AppLanguage.ID)
        val enDate = IntelligenceV2Fetcher.formatHumanDate("2026-08-17", AppLanguage.EN)
        assertTrue(idDate.contains("2026"))
        assertTrue(enDate.contains("2026") && enDate.contains(","))

        val compactId = IntelligenceV2Fetcher.formatCompactDate("2026-12-28", AppLanguage.ID)
        val compactEn = IntelligenceV2Fetcher.formatCompactDate("2026-12-28", AppLanguage.EN)
        assertTrue(compactId.contains("2026") && !compactId.contains("00:00"))
        assertTrue(compactEn.contains("2026") && !compactEn.contains("00:00"))
    }

    @Test
    fun recencyFilterRejectsStaleAndFluffItemsAndSortsNewestFirst() {
        val newest = sampleItem("id_new", "Q017", "B", "https://federalregister.gov/d/new", 80).copy(publishedDate = "2026-12-30")
        val older = sampleItem("id_old", "Q018", "B", "https://federalregister.gov/d/old", 95).copy(publishedDate = "2026-12-22")
        val stale = sampleItem("id_stale", "Q019", "B", "https://federalregister.gov/d/stale", 99).copy(publishedDate = "2026-06-20")
        val fluff = sampleItem("id_fluff", "Q020", "C", "https://example.org/fluff", 99).copy(
            headlineEn = "How romance author turned a fandom into a force",
            headlineId = "How romance author turned a fandom into a force",
            publishedDate = "2026-12-30"
        )

        val edition = IntelligenceV2Fetcher.buildCuratedEdition(listOf(older, stale, fluff, newest), "2026-12-30")
        assertEquals(2, edition.selectedCount)
        assertEquals("id_new", edition.items.first().id)
        assertFalse(edition.items.any { it.id == "id_stale" })
        assertFalse(edition.items.any { it.id == "id_fluff" })
    }

    private fun sampleItem(id: String, qCode: String, cat: String, url: String, score: Int): V2BriefingItem {
        return V2BriefingItem(
            id = id,
            questionCode = qCode,
            categoryCode = cat,
            categoryId = "Kategori $cat",
            categoryEn = "Category $cat",
            questionId = "Pertanyaan $qCode",
            questionEn = "Question $qCode",
            section = BriefingSection.LEGISLATIVE_WATCH,
            tier = EditorialTier.WORTH_UNDERSTANDING,
            verificationStatus = VerificationStatus.CONFIRMED,
            changeType = "NEW_DEVELOPMENT",
            headlineId = "Judul $id",
            headlineEn = "Headline $id",
            whatHappenedId = "Penjelasan lengkap mengenai perkembangan $id hari ini.",
            whatHappenedEn = "Full explanation of development $id today.",
            whatChangedId = "Perubahan status terbaru tercatat.",
            whatChangedEn = "New status change recorded.",
            whyItMattersId = "Penting bagi analisis institusi.",
            whyItMattersEn = "Important for institutional analysis.",
            mechanismId = "Bekerja melalui insentif regulasi dan fiskal.",
            mechanismEn = "Operates through regulatory and fiscal incentives.",
            actors = listOf("Institusi A"),
            sourceName = "Primary Source $id",
            sourceUrl = url,
            eventDate = "2026-12-30",
            publishedDate = "2026-12-30",
            statusLabelId = "Terkonfirmasi",
            statusLabelEn = "Confirmed",
            relevanceScore = score,
            contentLang = if (id == "id_1") "id" else "en",
            scientificDossier = if (cat == "H") ScientificDossier(
                authors = "A. Researcher",
                institutionLab = "CERN",
                publishedDate = "2026-12-30",
                methodologyId = "Eksperimen",
                methodologyEn = "Experiment",
                evidenceId = "Bukti",
                evidenceEn = "Evidence",
                isPeerReviewed = false,
                isReplicated = false,
                verificationTier = "PREPRINT",
                limitationsId = "Belum direplikasi",
                limitationsEn = "Not yet replicated",
                implicationsId = "Implikasi",
                implicationsEn = "Implications",
                paperUrl = url
            ) else null,
            companyProjectDossier = if (cat == "G") CompanyProjectDossier(
                companyName = "NVIDIA",
                projectName = "Optical Interconnect",
                intendedPurposeId = "Efisiensi daya klaster AI",
                intendedPurposeEn = "AI cluster power efficiency",
                stage = TechProjectStage.PROTOTYPE,
                technicalNoveltyId = "Fotonik silikon",
                technicalNoveltyEn = "Silicon photonics",
                infrastructureOrCapex = "Pusat data skala besar",
                commercialApplicationId = "Infrastruktur cloud",
                commercialApplicationEn = "Cloud infrastructure",
                competitiveImplicationsId = "Persaingan chip",
                competitiveImplicationsEn = "Chip competition",
                claimVsEvidenceId = "Klaim resmi perusahaan",
                claimVsEvidenceEn = "Official company claim",
                evidenceUrl = url
            ) else null
        )
    }
}
