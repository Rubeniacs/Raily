package com.example.data.catalog

import com.example.domain.BestsellerEntry
import com.example.domain.BookPick
import com.example.domain.CinemaPick
import com.example.domain.DiscoveryItem
import com.example.domain.HistoricalEra
import com.example.domain.HistoricalEvent
import com.example.domain.InterestTopic

object PersonalCatalog {

    /**
     * Primary editorial book recommendation chosen by intellectual relevance rather than bestseller rank.
     * All bibliographic details are real, verified publications.
     */
    val editorialBooks: List<BookPick> = listOf(
        BookPick(
            id = "bk_seeing_state",
            title = "Seeing Like a State",
            author = "James C. Scott",
            publicationDate = "1998",
            genre = "Institutional History · Political Economy",
            publisher = "Yale University Press",
            sourceUrl = "https://yalebooks.yale.edu/book/9780300078152/seeing-like-a-state/",
            description = "An inquiry into how states simplify complex local realities—forests, cities, taxation, and agriculture—into standardized legible grids, and why ambitious top-down schemes frequently fail when detached from local practical knowledge (mētis).",
            whyWorthReading = "Scott synthesizes agrarian history, urban planning, cartography, and colonial governance into one unforgettable analytical lens. Once read, you spot 'legibility vs. local knowledge' inside central banks, zoning laws, AI metrics, and national censuses alike.",
            whyFitsInterests = "Directly bridges economic and institutional history, colonial state-building (with deep Southeast Asian insight), governance limits, and competing moral frameworks around progress.",
            isPrimary = true,
            accentHex = 0xFFEF554C,
            monographCode = "PRIMARY PICK · 01",
            coverTag = "YALE UNIVERSITY PRESS"
        ),
        BookPick(
            id = "bk_great_transformation",
            title = "The Great Transformation",
            author = "Karl Polanyi",
            publicationDate = "1944 (rev. ed. 2001)",
            genre = "Economic History · Political Philosophy",
            publisher = "Beacon Press",
            sourceUrl = "https://www.beacon.org/The-Great-Transformation-P1348.aspx",
            description = "Polanyi traces the rise of the self-regulating market system in 19th-century England, the gold standard's collapse, and society's protective 'double movement' against treating land, labor, and money purely as commodities.",
            whyWorthReading = "Essential reading for understanding why financial crises and trade disruptions consistently trigger political backlashes across centuries.",
            whyFitsInterests = "Connects monetary systems, capitalism's historical origins, industrialization, and moral conflicts around social protection.",
            accentHex = 0xFFFF7900,
            monographCode = "02",
            coverTag = "POLITICAL ECONOMY"
        ),
        BookPick(
            id = "bk_lords_of_finance",
            title = "Lords of Finance",
            author = "Liaquat Ahamed",
            publicationDate = "2009",
            genre = "Monetary History · Biography",
            publisher = "Penguin Press",
            sourceUrl = "https://www.penguinrandomhouse.com/books/301016/lords-of-finance-by-liaquat-ahamed/",
            description = "A vivid narrative portrait of four central bankers—Montagu Norman, Émile Moreau, Hjalmar Schacht, and Benjamin Strong—whose adherence to the interwar gold standard helped turn a downturn into the Great Depression.",
            whyWorthReading = "Reveals central banking not as mechanical algebra, but as human judgment constrained by dogma, institutional rivalry, and sovereign debt.",
            whyFitsInterests = "Aligns directly with monetary systems, banking history, fiscal policy, and decision-making under uncertainty.",
            accentHex = 0xFF5BA4F5,
            monographCode = "03",
            coverTag = "MONETARY HISTORY"
        ),
        BookPick(
            id = "bk_power_progress",
            title = "Power and Progress",
            author = "Daron Acemoglu & Simon Johnson",
            publicationDate = "2023",
            genre = "Technology & Institutions",
            publisher = "PublicAffairs",
            sourceUrl = "https://www.hachettebookgroup.com/titles/daron-acemoglu/power-and-progress/9781541702530/",
            description = "Examines a thousand years of technological change—from medieval watermills and weaving looms to modern AI—arguing that productivity gains only lift broad wages when countervailing institutions steer innovation.",
            whyWorthReading = "Challenges technological determinism with rigorous historical comparisons between industrial Britain, the US postwar boom, and digital automation.",
            whyFitsInterests = "Unites industrial organization, technology & AI, labor history, and institutional governance.",
            accentHex = 0xFFF1EEE6,
            monographCode = "04",
            coverTag = "TECHNOLOGY & LABOR"
        ),
        BookPick(
            id = "bk_indonesia_etc",
            title = "Indonesia, Etc.",
            author = "Elizabeth Pisani",
            publicationDate = "2014",
            genre = "Contemporary History · Reportage",
            publisher = "W. W. Norton & Company",
            sourceUrl = "https://wwnorton.com/books/Indonesia-Etc/",
            description = "Drawn from over 20,000 kilometers of travel across the archipelago, Pisani examines how decentralization, local politics, patronage, and everyday pragmatism actually hold Indonesia together after Reformasi.",
            whyWorthReading = "Replaces Jakarta-centric macro abstractions with nuanced field reporting on how diverse provinces experience national law and development.",
            whyFitsInterests = "Grounds Indonesian institutional history, regional development, and political economy in concrete geography.",
            accentHex = 0xFFEF554C,
            monographCode = "05",
            coverTag = "ARCHIPELAGO"
        ),
        BookPick(
            id = "bk_history_cinema",
            title = "The Story of Film",
            author = "Mark Cousins",
            publicationDate = "2004 (rev. ed. 2020)",
            genre = "Cinema History · Culture",
            publisher = "Pavilion Books",
            sourceUrl = "https://www.pavilionbooks.com/",
            description = "A global, non-Hollywood-centric history of cinema organized around innovation—tracing how filmmakers in France, Japan, Iran, India, Europe, and America reinvented visual grammar.",
            whyWorthReading = "Frames film as an evolving craft shaped by optical technology, industry economics, and cultural exchange.",
            whyFitsInterests = "Matches the user's interest in cinema history, entertainment industries, and narrative form.",
            accentHex = 0xFFFF7900,
            monographCode = "06",
            coverTag = "FILM HISTORY"
        )
    )

    /**
     * Clearly segregated bestseller reference list preserved from Daily_Brief_1c6edab4.html
     * (Hardcover lists dated 3 January 2027 — NOT automatically updated).
     */
    val nytBestsellersRef: List<BestsellerEntry> = listOf(
        BestsellerEntry(1, "The Calamity Club", "Kathryn Stockett", "Fiction"),
        BestsellerEntry(2, "A Court of Splintered Harmony", "Sarah J. Maas", "Fiction"),
        BestsellerEntry(3, "Whale Harbor", "Mary Beth Keane", "Fiction"),
        BestsellerEntry(4, "Dungeon Crawler Carl", "Matt Dinniman", "Fiction"),
        BestsellerEntry(5, "Mad Mabel", "Sally Hepworth", "Fiction"),
        BestsellerEntry(1, "This Vast Enterprise", "Craig Fehrman", "Nonfiction"),
        BestsellerEntry(2, "Secrets", "Bob Woodward with Claire McMullen", "Nonfiction"),
        BestsellerEntry(3, "The Steps", "Sylvester Stallone", "Nonfiction"),
        BestsellerEntry(4, "London Falling", "Patrick Radden Keefe", "Nonfiction"),
        BestsellerEntry(5, "Blockers", "Michael Lewis", "Nonfiction")
    )

    /**
     * Today in History (28 December) across the four major eras plus Indonesian history,
     * preserved from Daily_Brief_1c6edab4.html and enriched with historical significance and sources.
     */
    val historicalEvents: List<HistoricalEvent> = listOf(
        HistoricalEvent(
            id = "hist_418",
            era = HistoricalEra.ANCIENT,
            year = "418 CE",
            dateDisplay = "28 December 418",
            location = "Rome, Western Roman Empire",
            title = "Contested papal election opens path to Boniface I",
            summary = "Following the death of Pope Zosimus, rival factions in Rome triggered a disputed election that ultimately led Emperor Honorius to intervene and recognize Pope Boniface I.",
            historicalContext = "In late antique Rome, ecclesiastical office increasingly carried civic, legal, and administrative authority as imperial control in the West fractured.",
            whyItMattered = "The dispute established an early precedent of secular rulers adjudicating contested church elections.",
            longTermSignificance = "Shaped centuries of institutional friction between ecclesiastical autonomy and sovereign state power across medieval Europe.",
            sources = listOf("Liber Pontificalis", "Oxford Dictionary of Popes")
        ),
        HistoricalEvent(
            id = "hist_1065",
            era = HistoricalEra.MEDIEVAL,
            year = "1065",
            dateDisplay = "28 December 1065",
            location = "London, Kingdom of England",
            title = "Consecration of Westminster Abbey",
            summary = "King Edward the Confessor's Romanesque abbey at Westminster was consecrated just eight days before his death on 5 January 1066.",
            historicalContext = "Built near Edward's royal palace rather than inside the commercial City of London, linking monarchy and ritual architecture.",
            whyItMattered = "Within a year, both Harold Godwinson and William the Conqueror used the site to legitimize royal succession.",
            longTermSignificance = "Every English and British monarch since 1066 has been crowned at Westminster, illustrating how physical institutions anchor political continuity.",
            sources = listOf("Anglo-Saxon Chronicle", "Westminster Abbey Archive")
        ),
        HistoricalEvent(
            id = "hist_1612",
            era = HistoricalEra.EARLY_MODERN,
            year = "1612",
            dateDisplay = "28 December 1612",
            location = "Florence, Grand Duchy of Tuscany",
            title = "Galileo observes Neptune — recorded as a fixed star",
            summary = "Using his improved refracting telescope while plotting Jupiter's moons, Galileo Galilei drew Neptune in his notebook without recognizing it as a planet.",
            historicalContext = "The earliest optical instruments expanded observable reality faster than existing mathematical models could classify what astronomers saw.",
            whyItMattered = "Demonstrates that empirical observation alone does not immediately produce scientific discovery without theoretical expectation.",
            longTermSignificance = "Neptune was only formally identified in 1846 via mathematical perturbations in Uranus's orbit—234 years after Galileo's sketch.",
            sources = listOf("Galileo Galilei observing notebooks (BNCF)", "Kowal & Drake (1980), Scientific American")
        ),
        HistoricalEvent(
            id = "hist_1895",
            era = HistoricalEra.MODERN,
            year = "1895",
            dateDisplay = "28 December 1895",
            location = "Salon Indien du Grand Café, Paris",
            title = "First commercial screening by the Lumière brothers",
            summary = "Auguste and Louis Lumière projected ten short Cinématographe films to 33 paying spectators, marking the commercial birth of public cinema.",
            historicalContext = "The Cinématographe combined camera, printer, and projector in one portable hand-cranked box, unlike Edison's heavier peep-show Kinetoscope.",
            whyItMattered = "Converted moving images from a solitary novelty into a collective, scalable entertainment industry.",
            longTermSignificance = "Launched the global film economy, documentary reportage, and visual narrative grammar of the 20th century.",
            sources = listOf("Institut Lumière Archives", "Bordwell & Thompson, Film History")
        ),
        HistoricalEvent(
            id = "hist_1949_idn",
            era = HistoricalEra.INDONESIA,
            year = "1949",
            dateDisplay = "28 December 1949",
            location = "Jakarta, Indonesia",
            title = "President Sukarno returns to Jakarta",
            summary = "One day after the formal transfer of sovereignty from the Netherlands on 27 December 1949, President Sukarno flew back from Yogyakarta to Jakarta to massive public crowds.",
            historicalContext = "Yogyakarta had served as the wartime revolutionary capital during the Indonesian National Revolution (1945–1949).",
            whyItMattered = "Symbolized the transition from armed diplomatic struggle to sovereign national state administration in the colonial capital.",
            longTermSignificance = "Consolidated Jakarta as the political, monetary, and institutional center of the Republic, framing decades of center–region balance questions.",
            sources = listOf("ANRI (Arsip Nasional Republik Indonesia)", "M.C. Ricklefs, A History of Modern Indonesia")
        )
    )

    /**
     * Curated cinema history selections spanning four eras + Indonesian history & capitalism.
     */
    val cinemaPicks: List<CinemaPick> = listOf(
        CinemaPick(
            id = "cin_hugo",
            title = "Hugo",
            year = 2011,
            director = "Martin Scorsese",
            country = "United States / UK",
            era = HistoricalEra.MODERN,
            productionNote = "Native stereoscopic 3D cinematography recreating 1930s Paris.",
            techNote = "Pays direct homage to Georges Méliès, hand-tinted nitrate reels, and early studio optical tricks.",
            editorialReason = "Directly connects to 28 December 1895 — an essay disguised as family adventure about why film preservation and early cinema engineering matter."
        ),
        CinemaPick(
            id = "cin_tjoet",
            title = "Tjoet Nja' Dhien",
            year = 1988,
            director = "Eros Djarot",
            country = "Indonesia",
            era = HistoricalEra.INDONESIA,
            productionNote = "First Indonesian film selected for Cannes Critics' Week (1989); 8 Citra Awards.",
            techNote = "Shot on location in Aceh with meticulous colonial-era costume and ambient sound staging.",
            editorialReason = "Examines anti-colonial resistance without simplistic triumphalism, capturing moral exhaustion, leadership dilemmas, and institutional power."
        ),
        CinemaPick(
            id = "cin_amadeus",
            title = "Amadeus",
            year = 1984,
            director = "Miloš Forman",
            country = "United States",
            era = HistoricalEra.EARLY_MODERN,
            productionNote = "Filmed on preserved 18th-century Prague locations using natural candlelight.",
            techNote = "Miroslav Ondříček's cinematography captures court patronage economics and pre-modern acoustics.",
            editorialReason = "A sharp study of patronage, artistic originality, and envy inside Habsburg court institutions."
        ),
        CinemaPick(
            id = "cin_kingdom",
            title = "Kingdom of Heaven",
            year = 2005,
            director = "Ridley Scott",
            country = "UK / Spain / US",
            era = HistoricalEra.MEDIEVAL,
            productionNote = "Large-scale practical siege builds in Morocco (Director's Cut restores narrative depth).",
            techNote = "Notable contrast between theatrical studio edit and restored 190-minute political cut.",
            editorialReason = "Worth watching in the Director's Cut for its meditation on institutional restraint, diplomacy, and competing moral codes."
        ),
        CinemaPick(
            id = "cin_gladiator",
            title = "Gladiator",
            year = 2000,
            director = "Ridley Scott",
            country = "United States / UK",
            era = HistoricalEra.ANCIENT,
            productionNote = "Revived the historical epic through blended physical sets and early CGI crowd extension.",
            techNote = "Landmark example of late-1990s digital compositing reshaping studio production economics.",
            editorialReason = "Though dramatized, it invites reflection on imperial succession, public spectacle as political currency, and Senate legitimacy."
        ),
        CinemaPick(
            id = "cin_blood",
            title = "There Will Be Blood",
            year = 2007,
            director = "Paul Thomas Anderson",
            country = "United States",
            era = HistoricalEra.MODERN,
            productionNote = "Shot on 35mm Panavision with Jonny Greenwood's avant-garde orchestral score.",
            techNote = "Minimalist industrial sound design turns wooden oil derricks into visceral characters.",
            editorialReason = "Perhaps the defining modern American film on extractive capitalism, resource booms, institutional capture, and moral isolation."
        )
    )

    val unexpectedDiscoveries: List<DiscoveryItem> = listOf(
        DiscoveryItem(
            id = "disc_subak",
            discipline = "AGRI-INSTITUTIONS · INDONESIA",
            title = "Bali's Subak Water Temples",
            subtitle = "Decentralized irrigation governance since the 9th century",
            explanation = "Before state hydraulics existed, Balinese rice terraces balanced pest control and water scarcity through temple-linked farmer cooperatives. Anthropologist J. Stephen Lansing showed mathematically that their decentralized ritual schedule outperformed top-down Green Revolution planting calendars.",
            source = "J. Stephen Lansing, Priests and Programmers (Princeton UP, 1991)"
        ),
        DiscoveryItem(
            id = "disc_double_entry",
            discipline = "ACCOUNTING & CAPITALISM",
            title = "Double-Entry Bookkeeping in 1494",
            subtitle = "How Luca Pacioli made balance sheets legible",
            explanation = "The Franciscan friar Luca Pacioli codified the Venetian method of debits and credits inside a math textbook. By turning scattered merchant memory into verifiable equity and liability ledgers, double-entry laid the informational spine of joint-stock corporations and modern banking.",
            source = "Luca Pacioli, Summa de arithmetica (Venice, 1494)"
        ),
        DiscoveryItem(
            id = "disc_antikythera",
            discipline = "ANCIENT TECHNOLOGY",
            title = "The Antikythera Mechanism",
            subtitle = "A 2nd-century BCE bronze analog computer",
            explanation = "Recovered from a Greek shipwreck in 1901, this geared bronze device modeled lunar anomalies, eclipse cycles, and Olympiad dates centuries before mechanical clocks reappeared in medieval Europe—a stark reminder that technological capability is not strictly linear.",
            source = "Freeth et al., Scientific Reports / Nature"
        )
    )

    const val QUESTION_FOR_TONIGHT = "Which invention of your lifetime will people still talk about in 100 years?"

    /**
     * Established intellectual interests strictly from the Product Master Brief.
     * Excludes coursework, software projects, political affiliation, and sensitive traits.
     */
    val defaultInterests: List<InterestTopic> = listOf(
        InterestTopic("int_econ_hist", "Economic & Institutional History", "Political Economy", "Long-run causes of growth, state capacity, and institutional persistence."),
        InterestTopic("int_pol_econ", "Political Economy", "Political Economy", "Interaction between markets, coalitions, distributional conflicts, and policy."),
        InterestTopic("int_monetary", "Monetary Systems & Banking", "Macro & Finance", "Central banking history, currency regimes, credit cycles, and liquidity."),
        InterestTopic("int_fiscal", "Fiscal Policy & Public Finance", "Macro & Finance", "Taxation, sovereign debt sustainability, subsidies, and public budgets."),
        InterestTopic("int_capitalism", "Capitalism & Industrialization", "Political Economy", "Historical shifts from agrarian societies to industrial and digital economies."),
        InterestTopic("int_business_hist", "Business History & Governance", "Institutions", "How firms scale, finance themselves, and structure corporate accountability."),
        InterestTopic("int_colonial", "Colonial History & Institutions", "History", "Legacy of legal, fiscal, and extraction systems across Asia and globally."),
        InterestTopic("int_geopolitics", "Geopolitics & Development", "Global Affairs", "Strategic trade corridors, great-power rivalry, and late-industrializer paths."),
        InterestTopic("int_philosophy", "Philosophy & Moral Conflicts", "Ethics & Ideas", "Compensating justice, liberty vs. stability, and competing ethical frameworks."),
        InterestTopic("int_env_ethics", "Environmental Ethics", "Ethics & Ideas", "Intergenerational trade-offs, commons governance, and energy transition fairness."),
        InterestTopic("int_tech_ai", "Technology, AI & Industrial Org.", "Tech & Society", "Economics of compute, productivity waves, labor shifts, and platform structure."),
        InterestTopic("int_ent_hist", "History of Entertainment Industries", "Culture", "Studio economics, distribution bottlenecks, rights, and media ecosystems."),
        InterestTopic("int_narrative", "Cinema, Comics, Games & Fiction", "Culture", "Narrative craft, worldbuilding, and cultural eras reflected in visual media."),
        InterestTopic("int_scholarship", "Books & Academic Research", "Knowledge", "Original primary sources, peer-reviewed evidence, and competing explanations.")
    )
}
