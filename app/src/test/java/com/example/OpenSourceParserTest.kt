package com.example

import com.example.data.catalog.BilingualEditorialCatalog
import com.example.data.catalog.DemoEditionCatalog
import com.example.data.remote.ArticleReaderExtractor
import com.example.data.remote.LiveEditorialBundle
import com.example.data.remote.LiveEditorialFetcher
import com.example.data.remote.OpenSourceApiClient
import com.example.data.remote.OpenSourceBundle
import com.example.data.remote.RailyBackendClient
import com.example.domain.AppLanguage
import com.example.domain.BriefingEnvironment
import com.example.domain.CadenceFilter
import com.example.domain.EpistemicClass
import com.example.domain.HistoricalEra
import com.example.domain.Horizon
import com.example.domain.SourceCategory
import com.example.domain.UsCensusRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenSourceParserTest {

    @Test
    fun parsesFrankfurterFxBundle() {
        val raw = """
            {
              "latest": {
                "date": "2026-12-24",
                "rates": { "IDR": 16180.5, "SGD": 1.35, "MYR": 4.46, "EUR": 0.95, "JPY": 156.2 }
              },
              "series": {
                "rates": {
                  "2026-12-17": { "IDR": 16000.0 },
                  "2026-12-18": { "IDR": 16020.0 },
                  "2026-12-19": { "IDR": 16050.0 },
                  "2026-12-22": { "IDR": 16090.0 },
                  "2026-12-23": { "IDR": 16110.0 },
                  "2026-12-24": { "IDR": 16180.5 }
                }
              }
            }
        """.trimIndent()
        val fx = OpenSourceApiClient.parseFrankfurterBundle(raw)
        assertEquals("2026-12-24", fx.date)
        assertEquals(16180.5, fx.usdToIdr, 0.01)
        assertEquals(6, fx.idr30DayPoints.size)
        assertNotNull(fx.idrWeeklyChangePct)
        assertTrue(fx.idrLatestChangePct!! > 0.0)
    }

    @Test
    fun parsesWorldBankBundleSkippingNulls() {
        val raw = """
            {
              "q27_main": [
                { "lastupdated": "2026-12-01" },
                [
                  { "date": "2025", "value": null },
                  { "date": "2024", "value": 2.30 },
                  { "date": "2023", "value": 3.67 }
                ]
              ],
              "q27_peer": [
                { "lastupdated": "2026-12-01" },
                [
                  { "date": "2024", "value": 3.12 }
                ]
              ]
            }
        """.trimIndent()
        val (series, peers) = OpenSourceApiClient.parseWorldBankBundle(raw)
        val cpi = series[27]
        assertNotNull(cpi)
        assertEquals("2.30%", cpi!!.currentValueDisplay)
        assertEquals(2, cpi.points.size)
        assertTrue(peers[27]!!.contains("3.12%"))
    }

    @Test
    fun parsesUsgsEarthquakesGeoJson() {
        val raw = """
            {
              "idn": {
                "features": [
                  {
                    "id": "us_eq_1",
                    "properties": { "mag": 5.4, "place": "100 km S of Sumatra", "time": 1735300000000, "url": "https://earthquake.usgs.gov/earthquakes/eventpage/us_eq_1" },
                    "geometry": { "coordinates": [101.2, -5.1, 35.0] }
                  }
                ]
              },
              "global": { "features": [] }
            }
        """.trimIndent()
        val list = OpenSourceApiClient.parseUsgsBundle(raw)
        assertEquals(1, list.size)
        assertTrue(list.first().isIndonesia)
        assertEquals(5.4, list.first().magnitude, 0.01)
        assertEquals(35.0, list.first().depthKm, 0.01)
    }

    @Test
    fun parsesWikimediaOnThisDayEvents() {
        val raw = """
            {
              "dateLabel": "28 December",
              "payload": {
                "selected": [
                  {
                    "year": 1949,
                    "text": "Indonesian President Sukarno returned to Jakarta.",
                    "pages": [{ "title": "Sukarno", "extract": "First President of Indonesia." }]
                  }
                ]
              }
            }
        """.trimIndent()
        val (label, events) = OpenSourceApiClient.parseWikimediaToday(raw)
        assertEquals("28 December", label)
        assertEquals(1, events.size)
        assertEquals(HistoricalEra.INDONESIA, events.first().era)
    }

    @Test
    fun parsesOpenMeteoWeatherMultiCity() {
        val raw = """
            [
              {
                "current": {
                  "time": "2026-12-28T09:00",
                  "temperature_2m": 30.4,
                  "relative_humidity_2m": 72,
                  "is_day": 1,
                  "weather_code": 2,
                  "wind_speed_10m": 11.5
                }
              },
              {
                "current": {
                  "time": "2026-12-28T11:00",
                  "temperature_2m": 9.2,
                  "relative_humidity_2m": 50,
                  "is_day": 1,
                  "weather_code": 0,
                  "wind_speed_10m": 6.0
                }
              }
            ]
        """.trimIndent()
        val list = OpenSourceApiClient.parseOpenMeteoWeather(raw)
        assertEquals(2, list.size)
        assertEquals("Jakarta", list[0].city)
        assertTrue(list[0].isIndonesia)
        assertEquals(30.4, list[0].tempCelsius, 0.01)
        assertEquals("Partly Cloudy", list[0].conditionLabel)
        assertEquals("Tokyo", list[1].city)
        assertEquals("Clear Sky", list[1].conditionLabel)
    }

    @Test
    fun parsesGdeltDoc2BundleAndDeduplicates() {
        val raw = """
            {
              "idn": {
                "articles": [
                  {
                    "url": "https://example.id/economy/rupiah-policy",
                    "title": "Bank Indonesia Holds Benchmark Rate Steady Amid Global Volatility",
                    "seendate": "20261228T071500Z",
                    "socialimage": "https://example.id/img/bi.jpg",
                    "domain": "example.id",
                    "language": "English",
                    "sourcecountry": "Indonesia"
                  }
                ]
              },
              "global": {
                "articles": [
                  {
                    "url": "https://example.id/economy/rupiah-policy",
                    "title": "Bank Indonesia Holds Benchmark Rate Steady Amid Global Volatility",
                    "seendate": "20261228T071500Z",
                    "socialimage": "https://example.id/img/bi.jpg",
                    "domain": "example.id",
                    "language": "English",
                    "sourcecountry": "Indonesia"
                  },
                  {
                    "url": "https://globalwire.org/macro/trade-2027",
                    "title": "Global Trade Corridors Shift Toward Southeast Asian Manufacturing Hubs",
                    "seendate": "20261228T064500Z",
                    "socialimage": "https://globalwire.org/img/port.jpg",
                    "domain": "globalwire.org",
                    "language": "English",
                    "sourcecountry": "United Kingdom"
                  }
                ]
              }
            }
        """.trimIndent()

        val articles = OpenSourceApiClient.parseGdeltDocBundle(raw)
        assertEquals(2, articles.size)
        assertTrue(articles[0].isIndonesia)
        assertEquals("28 Dec · 07:15 UTC", articles[0].seenDateDisplay)
        assertEquals("https://example.id/img/bi.jpg", articles[0].imageUrl)
        assertEquals("globalwire.org", articles[1].domain)
    }

    @Test
    fun extractsCleanMarkdownViaReadability4JAndRoundTripsCache() {
        val html = """
            <html>
              <head><title>Central Banks Weigh Fiscal Headwinds</title></head>
              <body>
                <nav>Skip navigation menu ads</nav>
                <article>
                  <h1>Central Banks Weigh Fiscal Headwinds</h1>
                  <p>Policymakers across emerging Asia signaled cautious liquidity management heading into 2027.</p>
                  <h2>Regional Spillovers</h2>
                  <p>Bond yields remained anchored even as external trade volumes adjusted to new tariff schedules.</p>
                  <blockquote>Disciplined fiscal anchors reduce imported inflation pressure.</blockquote>
                </article>
              </body>
            </html>
        """.trimIndent()

        val extracted = ArticleReaderExtractor.extractFromHtml(
            url = "https://globalwire.org/article/1",
            html = html,
            fallbackTitle = "Fallback Title",
            domain = "globalwire.org",
            imageUrl = null
        )
        assertEquals("Central Banks Weigh Fiscal Headwinds", extracted.title)
        assertTrue(extracted.markdownContent.contains("emerging Asia"))
        assertTrue(extracted.estimatedReadMinutes >= 1)

        val serialized = ArticleReaderExtractor.serializeToJson(extracted)
        val restored = ArticleReaderExtractor.deserializeFromJson(serialized)
        assertEquals(extracted.url, restored.url)
        assertEquals(extracted.title, restored.title)
        assertTrue(restored.isFromCache)
    }

    @Test
    fun bilingualCatalogExposesOnlyDailyMonthlyYearlyWithRealCopy() {
        assertEquals(listOf(Horizon.DAILY, Horizon.MONTHLY, Horizon.YEARLY), BilingualEditorialCatalog.visibleHorizons)
        val bundle = OpenSourceBundle()
        BilingualEditorialCatalog.visibleHorizons.forEach { horizon ->
            val stories = BilingualEditorialCatalog.storiesFor(horizon, bundle)
            assertTrue("Expected stories for $horizon", stories.isNotEmpty())
            stories.forEach { story ->
                assertTrue(story.headline(AppLanguage.ID).isNotBlank())
                assertTrue(story.headline(AppLanguage.EN).isNotBlank())
                assertTrue(!story.headline(AppLanguage.EN).contains("pending integration", ignoreCase = true))
                assertTrue(!story.headline(AppLanguage.EN).contains("template ready", ignoreCase = true))
            }
        }
    }

    @Test
    fun phase2DemoEditionMeetsAllMasterRequirements() {
        val articles = DemoEditionCatalog.buildArticles(OpenSourceBundle())
        val general = articles.filter { it.environment == BriefingEnvironment.GENERAL }
        val personal = articles.filter { it.environment == BriefingEnvironment.PERSONAL }

        assertEquals(6, general.size)
        assertEquals(6, personal.size)
        assertTrue("All demo articles must be explicitly labeled", articles.all { it.isDemonstration })
        assertTrue("Need at least 2 verified visualizations", articles.count { it.visualization != null } >= 2)
        assertTrue("Need at least 1 curated video briefing", DemoEditionCatalog.curatedVideos.isNotEmpty())
        assertTrue(
            "Every article must include verified alternative-reading links and epistemic evidence",
            articles.all { art ->
                art.evidencePoints.isNotEmpty() &&
                    art.alternativeLinks.isNotEmpty() &&
                    art.alternativeLinks.all { it.url.startsWith("https://") }
            }
        )
        val regionsCovered = DemoEditionCatalog.usStatesCoverage.map { it.region }.toSet()
        assertEquals(UsCensusRegion.entries.toSet(), regionsCovered)
    }

    @Test
    fun parsesLiveRssAtomCongressFederalRegisterAndRoundTripsCache() {
        val gdeltJson = """
            {
              "articles": [
                {
                  "url": "https://id.globalvoices.org/2026/12/29/kebijakan-publik-terbuka/",
                  "title": "Transparansi Anggaran Daerah dan Partisipasi Warga di Asia Tenggara",
                  "seendate": "20261229T053000Z",
                  "socialimage": "https://id.globalvoices.org/wp-content/uploads/civic.jpg",
                  "domain": "id.globalvoices.org",
                  "sourcecountry": "Indonesia"
                }
              ]
            }
        """.trimIndent()
        val gdeltItems = LiveEditorialFetcher.parseGdeltJsonToEditorial(
            rawJson = gdeltJson,
            pillarId = "GDELT 2.0 · INDONESIA",
            pillarEn = "GDELT 2.0 · INDONESIA",
            accentKey = "red",
            languageTag = "id",
            limit = 3
        )
        assertEquals(1, gdeltItems.size)
        assertTrue(!gdeltItems.first().isDemonstration)
        assertEquals("https://id.globalvoices.org/wp-content/uploads/civic.jpg", gdeltItems.first().imageUrl)

        val rssXml = """
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <item>
                  <title>Komunitas Terbuka Memantau Tata Kelola Data Publik di Indonesia</title>
                  <link>https://id.globalvoices.org/2026/12/29/data-publik/</link>
                  <description>Laporan berlisensi Creative Commons CC-BY mengenai transparansi data terbuka.</description>
                  <pubDate>Tue, 29 Dec 2026 12:30:00 +0700</pubDate>
                  <media:content url="https://id.globalvoices.org/wp-content/uploads/open.jpg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val rssItems = LiveEditorialFetcher.parseRssFeed(
            xml = rssXml,
            environment = BriefingEnvironment.GENERAL,
            cadence = CadenceFilter.DAILY,
            pillarId = "GLOBAL VOICES · ID (CC-BY)",
            pillarEn = "GLOBAL VOICES · ID (CC-BY)",
            publisher = "Global Voices Indonesia (CC-BY 3.0)",
            accentKey = "emerald",
            languageTag = "id",
            sourceCategory = SourceCategory.JOURNALISM,
            epistemicClass = EpistemicClass.VERIFIED_FACT,
            limit = 3
        )
        assertEquals(1, rssItems.size)
        assertTrue(!rssItems.first().isDemonstration)
        assertEquals("https://id.globalvoices.org/wp-content/uploads/open.jpg", rssItems.first().imageUrl)

        val atomXml = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <title>Mengapa Pajak Tanah Dapat Memperbaiki Keuangan Daerah di Indonesia</title>
                <link rel="alternate" type="text/html" href="https://theconversation.com/id/pajak-tanah-999"/>
                <published>2026-12-28T02:20:34Z</published>
                <author><name>Dr. Siti Rahma</name></author>
                <content type="html">&lt;p&gt;Keuangan pemerintah daerah menghadapi tekanan struktural dalam membiayai infrastruktur publik.&lt;/p&gt;&lt;h2&gt;Pelajaran Georgisme&lt;/h2&gt;&lt;p&gt;Pajak nilai tanah mendorong efisiensi lahan perkotaan tanpa menghambat pembangunan.&lt;/p&gt;</content>
              </entry>
            </feed>
        """.trimIndent()
        val atomItems = LiveEditorialFetcher.parseAtomFeed(
            xml = atomXml,
            environment = BriefingEnvironment.PERSONAL,
            cadence = CadenceFilter.MONTHLY,
            pillarId = "THE CONVERSATION · ID (CC-BY-ND)",
            pillarEn = "THE CONVERSATION · ID (CC-BY-ND)",
            publisher = "The Conversation Indonesia (CC-BY-ND)",
            accentKey = "navy",
            languageTag = "id",
            sourceCategory = SourceCategory.ACADEMIC,
            epistemicClass = EpistemicClass.ACADEMIC_FINDING,
            limit = 3
        )
        assertEquals(1, atomItems.size)
        assertTrue(atomItems.first().bodyMarkdownId.contains("## Pelajaran Georgisme"))

        val wikiJson = """
            {
              "selected": [
                {
                  "year": 1949,
                  "text": "Pengakuan kedaulatan Republik Indonesia dalam Konferensi Meja Bundar.",
                  "pages": [
                    {
                      "normalizedtitle": "Konferensi Meja Bundar",
                      "extract": "Konferensi diplomatik bersejarah di Den Haag pada tahun 1949.",
                      "content_urls": { "desktop": { "page": "https://en.wikipedia.org/wiki/Dutch%E2%80%93Indonesian_Round_Table_Conference" } }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val wikiItems = LiveEditorialFetcher.parseWikimediaHistoryToEditorial(wikiJson, limit = 2)
        assertEquals(1, wikiItems.size)
        assertEquals("SEJARAH", wikiItems.first().pillarId)

        // Verify weird HTML/shortcode/wiki/backtick/CC-BY debris is completely stripped from content
        val messy = """<!-- comment -->[caption id="att_1"]Photo[/caption] &lt;p&gt;Bank Indonesia &amp;#8217;26 `code` {{Infobox}} (CC-BY 3.0) CC.BY 3.0 <script>alert(1)</script> stabil.[…]&lt;/p&gt;"""
        val cleaned = LiveEditorialFetcher.sanitizeEditorialText(messy)
        assertTrue(!cleaned.contains("<"))
        assertTrue(!cleaned.contains("[caption"))
        assertTrue(!cleaned.contains("`"))
        assertTrue(!cleaned.contains("{{"))
        assertTrue(!cleaned.contains("alert(1)"))
        assertTrue(!cleaned.contains("CC-BY", ignoreCase = true))
        assertTrue(!cleaned.contains("CC.BY", ignoreCase = true))
        assertTrue(cleaned.contains("Bank Indonesia"))
        assertTrue(cleaned.contains("stabil"))

        val congressXml = """
            <rss version="2.0"><channel><item>
              <title>Most-Viewed Bills</title>
              <pubDate>Sun, 27 Dec 2026 00:00:00 -0500</pubDate>
              <description><![CDATA[<ol><li><a href='https://www.congress.gov/bill/119th-congress/senate-bill/6088'>S.6088</a> [119th] - Export Controls Modernization Act of 2026</li></ol>]]></description>
            </item></channel></rss>
        """.trimIndent()
        val congressItems = LiveEditorialFetcher.parseCongressBillsRss(congressXml)
        assertEquals(1, congressItems.size)
        assertTrue(congressItems.first().legislativeTracker?.isEnactedLaw == false)

        val serialized = LiveEditorialFetcher.serializeBundle(
            LiveEditorialBundle(1735450000000L, gdeltItems + rssItems + congressItems, atomItems + wikiItems)
        )
        val restored = LiveEditorialFetcher.parseLiveEditorialBundle(serialized)
        assertEquals(3, restored.general.size)
        assertEquals(2, restored.personal.size)
        assertTrue(restored.general.all { !it.isDemonstration })
    }

    @Test
    fun parsesPersistedEditionFromRailyBackendClient() {
        val rawBackendJson = """
            {
              "edition_mode": "PERSISTED_EDITION",
              "edition_id": "ed_20261229_06",
              "edition_date": "2026-12-29",
              "cycle_wib": "06:00 WIB",
              "unchanged_suppressed_count": 3,
              "general_articles": [
                {
                  "id": "art_us_1",
                  "environment": "GENERAL",
                  "cadence": "DAILY",
                  "pillar_id": "KONGRES AS",
                  "pillar_en": "US CONGRESS",
                  "institution_badge": "United States Congress",
                  "headline_id": "Komite Kongres AS Membahas RUU Pengawasan Infrastruktur",
                  "headline_en": "US Congress Committee Reviews Infrastructure Oversight Bill",
                  "subheadline_id": "Status masih di komite, belum menjadi Public Law.",
                  "subheadline_en": "Still in committee stage, not yet Public Law.",
                  "body_markdown_id": "Penjelasan mekanisme komite dan skor fiskal CBO.",
                  "body_markdown_en": "Committee mechanism and CBO fiscal score.",
                  "what_to_watch_next_id": "Pantau jadwal markup komite.",
                  "what_to_watch_next_en": "Watch committee markup schedule.",
                  "read_minutes": 4,
                  "is_demonstration": false,
                  "evidences": [
                    {
                      "epistemic_class": "VERIFIED_FACT",
                      "statement_id": "RUU berada pada tahap rujukan komite.",
                      "source_ref": "Congress.gov"
                    }
                  ],
                  "citations": [
                    {
                      "title": "H.R. 4210",
                      "publisher": "Congress.gov",
                      "url": "https://www.congress.gov/bill/119th-congress/house-bill/4210",
                      "source_category": "PRIMARY_GOV",
                      "perspective_id": "Dokumen resmi tahapan legislasi."
                    }
                  ],
                  "legislative_record": {
                    "bill_number": "H.R. 4210",
                    "congress_session": "119th Congress",
                    "chamber": "House of Representatives",
                    "committee": "House Ways and Means",
                    "stage": "IN_COMMITTEE",
                    "is_enacted_law": false,
                    "cbo_summary_id": "Menunggu skor CBO"
                  }
                }
              ],
              "personal_articles": []
            }
        """.trimIndent()

        val parsed = RailyBackendClient.parseLatestEditionJson(rawBackendJson)
        assertEquals("ed_20261229_06", parsed.editionId)
        assertEquals(3, parsed.unchangedSuppressedCount)
        assertEquals(1, parsed.bundle.general.size)
        val art = parsed.bundle.general.first()
        assertTrue(!art.isDemonstration)
        assertTrue(art.legislativeTracker?.isEnactedLaw == false)
        assertEquals(1, art.alternativeLinks.size)
    }
}
