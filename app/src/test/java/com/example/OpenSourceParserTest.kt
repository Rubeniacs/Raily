package com.example

import com.example.data.catalog.BilingualEditorialCatalog
import com.example.data.catalog.DemoEditionCatalog
import com.example.data.remote.ArticleReaderExtractor
import com.example.data.remote.OpenSourceApiClient
import com.example.data.remote.OpenSourceBundle
import com.example.domain.AppLanguage
import com.example.domain.BriefingEnvironment
import com.example.domain.HistoricalEra
import com.example.domain.Horizon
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
}
