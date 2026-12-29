# Raily

**Raily** is a bilingual (**Bahasa Indonesia & English**) Android broadsheet news & macro-briefing app built with **Jetpack Compose**, inspired by classic print newspaper typography.

## Key Features
- **Broadsheet Editorial UI**: Warm archival newsprint (`#FAF5E8`) and deep charcoal evening mode (`#151412`), `Newsreader`, `Public Sans`, `Barlow Condensed`, and `IBM Plex Mono` typography, hairline column rules, and docked navigation.
- **Bilingual (`ID | EN`)**: Instant language toggle in the masthead switching UI, curated briefings, and live news wires between Bahasa Indonesia and English.
- **Focused Time Horizons**: Strictly **Daily (`Harian`)**, **Monthly (`Bulanan`)**, and **Yearly (`Tahunan`)** editions.
- **Open-Source Live Data & Libraries**:
  - **GDELT Project DOC 2.0 API**: Live Indonesian & Global news wire with editorial photography.
  - **Readability4J** (`net.dankito.readability4j`) + **Compose Markdown Renderer** (`com.mikepenz:multiplatform-markdown-renderer-m3`): Distraction-free offline-cached Reader Mode with `A−` / `A+` typography controls.
  - **Vico** (`com.patrykandpatrick.vico`): Interactive Cartesian line and column charts for macro indicators.
  - **Frankfurter (ECB FX)**, **World Bank Open Data v2**, **USGS Earthquakes**, **Wikimedia On This Day**, and **Open Library**.

## Build Locally
1. Open the project in **Android Studio**.
2. Sync Gradle and run on an Android emulator or physical device (`minSdk 24`).
