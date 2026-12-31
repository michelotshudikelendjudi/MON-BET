package com.example.model

import com.example.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Generates deterministic simulated multi-source reference odds for offline/test-mode matches
 * when real bookmaker feeds from The Odds API (ODDS_API_KEY) are not configured yet.
 * Every simulated feed is explicitly tagged "(sim.)" to avoid misrepresenting real operators.
 */
object SimulatedBookmakerOddsFactory {

    private data class FeedProfile(
        val key: String,
        val name: String,
        val regionTag: String,
        val bias1: Double,
        val biasN: Double,
        val bias2: Double
    )

    private val profiles = listOf(
        FeedProfile("sim_eu_1", "Marché Europe A (sim.)", "EU", 0.03, -0.04, 0.02),
        FeedProfile("sim_eu_2", "Marché Europe B (sim.)", "EU", -0.02, 0.05, 0.04),
        FeedProfile("sim_uk_1", "Référence UK (sim.)", "UK", 0.05, 0.02, -0.03),
        FeedProfile("sim_us_1", "Référence US (sim.)", "US", -0.03, 0.06, 0.05),
        FeedProfile("sim_af_1", "Référence Afrique (sim.)", "AF", 0.01, -0.02, 0.06),
        FeedProfile("sim_au_1", "Référence Asie/AU (sim.)", "AU", 0.04, 0.00, -0.02)
    )

    fun buildFor(match: MatchItem): List<BookmakerOdds> {
        val seed = abs(match.id * 31 + match.homeTeam.hashCode())
        val raw = profiles.mapIndexed { idx, profile ->
            val jitter = (((seed + idx * 17) % 9) - 4) * 0.01
            val o1 = ((match.odds.getOrNull(0) ?: 1.80) + profile.bias1 + jitter)
                .coerceIn(1.08, 12.0).round2()
            val oN = if (match.hasDrawMarket && (match.odds.getOrNull(1) ?: 0.0) >= 1.01) {
                ((match.odds.getOrNull(1) ?: 3.20) + profile.biasN - jitter * 0.5)
                    .coerceIn(1.80, 15.0).round2()
            } else {
                0.0
            }
            val o2 = ((match.odds.getOrNull(2) ?: 2.10) + profile.bias2 - jitter)
                .coerceIn(1.08, 12.0).round2()

            BookmakerOdds(
                bookmakerKey = profile.key,
                bookmakerName = profile.name,
                regionTag = profile.regionTag,
                odds = listOf(o1, oN, o2),
                isLiveFeed = false,
                lastUpdateLabel = "Test"
            )
        }

        val max1 = raw.maxOfOrNull { it.odds[0] } ?: 0.0
        val maxN = raw.mapNotNull { it.odds.getOrNull(1)?.takeIf { v -> v >= 1.01 } }.maxOrNull() ?: 0.0
        val max2 = raw.maxOfOrNull { it.odds[2] } ?: 0.0

        return raw.map { row ->
            row.copy(
                isBest1 = row.odds[0] >= max1 - 0.001,
                isBestN = match.hasDrawMarket && (row.odds.getOrNull(1) ?: 0.0) >= maxN - 0.001 && maxN >= 1.01,
                isBest2 = row.odds[2] >= max2 - 0.001
            )
        }
    }

    private fun Double.round2(): Double = (this * 100.0).roundToInt() / 100.0
}

/**
 * Worldwide demo catalog covering Africa, Europe, Americas, and Asia/Oceania across all 8 sports.
 * Used as fallback until The Odds API (ODDS_API_KEY) or Supabase returns live records.
 */
object WorldMatchFixtures {
    val allMatches: List<MatchItem> = listOf(
        // === EUROPE ===
        MatchItem(
            id = 101,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_euro_cl,
            countryLabel = "Europe",
            homeTeam = "Madrid Royal",
            awayTeam = "Paris Métropole",
            homeInitials = "MR",
            awayInitials = "PM",
            kickoffLabel = "21:00",
            odds = listOf(2.05, 3.30, 3.45),
            isMatchOfTheDay = true
        ),
        MatchItem(
            id = 102,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_epl,
            countryLabel = "Angleterre",
            homeTeam = "London Blues",
            awayTeam = "Manchester Red",
            homeInitials = "LB",
            awayInitials = "MN",
            kickoffLabel = "17:30",
            odds = listOf(1.95, 3.25, 3.80),
            isMatchOfTheDay = true,
            isLive = true,
            liveScore = "2 - 1",
            liveMinute = 71
        ),
        MatchItem(
            id = 110,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_laliga,
            countryLabel = "Espagne",
            homeTeam = "Barcelona Blau",
            awayTeam = "Séville Blanc",
            homeInitials = "BB",
            awayInitials = "SB",
            kickoffLabel = "20:45",
            odds = listOf(1.62, 3.90, 5.10)
        ),
        MatchItem(
            id = 111,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_serie_a,
            countryLabel = "Italie",
            homeTeam = "Milano Nero",
            awayTeam = "Torino Zebra",
            homeInitials = "MN",
            awayInitials = "TZ",
            kickoffLabel = "20:45",
            odds = listOf(2.15, 3.10, 3.55)
        ),
        MatchItem(
            id = 112,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_ligue_1,
            countryLabel = "France",
            homeTeam = "Lyon Olympique",
            awayTeam = "Marseille Sud",
            homeInitials = "LO",
            awayInitials = "MS",
            kickoffLabel = "21:00",
            odds = listOf(2.30, 3.25, 3.05)
        ),
        MatchItem(
            id = 113,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_bundesliga,
            countryLabel = "Allemagne",
            homeTeam = "Munich Rouge",
            awayTeam = "Dortmund Jaune",
            homeInitials = "MR",
            awayInitials = "DJ",
            kickoffLabel = "18:30",
            odds = listOf(1.70, 4.00, 4.40),
            isMatchOfTheDay = true
        ),
        MatchItem(
            id = 114,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_primeira,
            countryLabel = "Portugal",
            homeTeam = "Lisbonne Aigles",
            awayTeam = "Porto Dragons",
            homeInitials = "LA",
            awayInitials = "PD",
            kickoffLabel = "21:15",
            odds = listOf(2.20, 3.20, 3.30)
        ),
        MatchItem(
            id = 115,
            sport = SportCategory.BASKETBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_euroleague_basket,
            countryLabel = "Europe",
            homeTeam = "Madrid Basket",
            awayTeam = "Athènes Vert",
            homeInitials = "MB",
            awayInitials = "AV",
            kickoffLabel = "20:00",
            odds = listOf(1.68, 0.0, 2.22),
            hasDrawMarket = false
        ),
        MatchItem(
            id = 104,
            sport = SportCategory.TENNIS,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_intl_tennis,
            countryLabel = "Suisse / Espagne",
            homeTeam = "Geneva Open A",
            awayTeam = "Madrid Clay B",
            homeInitials = "GO",
            awayInitials = "MC",
            kickoffLabel = "15:30",
            odds = listOf(1.82, 0.0, 2.02),
            isLive = true,
            liveScore = "1 - 1",
            liveMinute = 64,
            hasDrawMarket = false
        ),
        MatchItem(
            id = 106,
            sport = SportCategory.HANDBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_handball_intl,
            countryLabel = "France / Danemark",
            homeTeam = "France Sélection",
            awayTeam = "Danemark Hand",
            homeInitials = "FR",
            awayInitials = "DK",
            kickoffLabel = "20:00",
            odds = listOf(1.94, 7.20, 2.05)
        ),
        MatchItem(
            id = 116,
            sport = SportCategory.RUGBY,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.EUROPE,
            leagueRes = R.string.league_six_nations,
            countryLabel = "Europe",
            homeTeam = "Irlande XV",
            awayTeam = "France XV",
            homeInitials = "IR",
            awayInitials = "FR",
            kickoffLabel = "16:15",
            odds = listOf(1.85, 19.00, 2.15)
        ),

        // === AMÉRIQUES ===
        MatchItem(
            id = 117,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_brasileirao,
            countryLabel = "Brésil",
            homeTeam = "Rio Flamengo FC",
            awayTeam = "São Paulo Vert",
            homeInitials = "RF",
            awayInitials = "SP",
            kickoffLabel = "23:00",
            odds = listOf(1.98, 3.25, 3.90),
            isMatchOfTheDay = true
        ),
        MatchItem(
            id = 118,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_argentina,
            countryLabel = "Argentine",
            homeTeam = "Buenos Aires Bleu",
            awayTeam = "River Blanc",
            homeInitials = "BA",
            awayInitials = "RB",
            kickoffLabel = "01:00",
            odds = listOf(2.45, 3.05, 3.00)
        ),
        MatchItem(
            id = 119,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_mls,
            countryLabel = "États-Unis",
            homeTeam = "Miami Herons",
            awayTeam = "LA Galaxy Club",
            homeInitials = "MH",
            awayInitials = "LG",
            kickoffLabel = "01:30",
            odds = listOf(1.75, 3.70, 4.30)
        ),
        MatchItem(
            id = 120,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_liga_mx,
            countryLabel = "Mexique",
            homeTeam = "Mexico Aigles",
            awayTeam = "Monterrey Nord",
            homeInitials = "MA",
            awayInitials = "MN",
            kickoffLabel = "03:00",
            odds = listOf(2.08, 3.30, 3.50)
        ),
        MatchItem(
            id = 121,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_libertadores,
            countryLabel = "Amérique du Sud",
            homeTeam = "Bogotá Tigres",
            awayTeam = "Montevideo Or",
            homeInitials = "BT",
            awayInitials = "MO",
            kickoffLabel = "02:00",
            odds = listOf(1.92, 3.20, 4.15)
        ),
        MatchItem(
            id = 103,
            sport = SportCategory.BASKETBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_nba,
            countryLabel = "États-Unis",
            homeTeam = "Boston Greens",
            awayTeam = "LA Waves",
            homeInitials = "BG",
            awayInitials = "LW",
            kickoffLabel = "23:30",
            odds = listOf(1.78, 0.0, 2.15),
            hasDrawMarket = false
        ),
        MatchItem(
            id = 108,
            sport = SportCategory.HOCKEY,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_nhl,
            countryLabel = "Canada / USA",
            homeTeam = "Toronto Ice",
            awayTeam = "Montréal Nord",
            homeInitials = "TI",
            awayInitials = "MN",
            kickoffLabel = "22:00",
            odds = listOf(1.86, 4.10, 3.45)
        ),
        MatchItem(
            id = 105,
            sport = SportCategory.VOLLEYBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AMERICAS,
            leagueRes = R.string.league_intl_volley,
            countryLabel = "Brésil / Pologne",
            homeTeam = "Brésil Sélection",
            awayTeam = "Pologne Volley",
            homeInitials = "BR",
            awayInitials = "PL",
            kickoffLabel = "18:00",
            odds = listOf(1.88, 0.0, 1.98),
            hasDrawMarket = false
        ),

        // === ASIE & OCÉANIE ===
        MatchItem(
            id = 122,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_jleague,
            countryLabel = "Japon",
            homeTeam = "TokyoFC Bleu",
            awayTeam = "Yokohama Ports",
            homeInitials = "TB",
            awayInitials = "YP",
            kickoffLabel = "11:00",
            odds = listOf(2.12, 3.30, 3.35)
        ),
        MatchItem(
            id = 123,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_saudi_pro,
            countryLabel = "Arabie Saoudite",
            homeTeam = "Riyadh Hilal",
            awayTeam = "Jeddah Union",
            homeInitials = "RH",
            awayInitials = "JU",
            kickoffLabel = "18:00",
            odds = listOf(1.74, 3.80, 4.25),
            isLive = true,
            liveScore = "1 - 1",
            liveMinute = 52
        ),
        MatchItem(
            id = 124,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_kleague,
            countryLabel = "Corée du Sud",
            homeTeam = "Seoul FC",
            awayTeam = "Ulsan Tigers",
            homeInitials = "SF",
            awayInitials = "UT",
            kickoffLabel = "12:30",
            odds = listOf(2.55, 3.15, 2.75)
        ),
        MatchItem(
            id = 125,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_aleague,
            countryLabel = "Australie",
            homeTeam = "Sydney Sky",
            awayTeam = "Melbourne City",
            homeInitials = "SS",
            awayInitials = "MC",
            kickoffLabel = "09:45",
            odds = listOf(2.05, 3.40, 3.40)
        ),
        MatchItem(
            id = 126,
            sport = SportCategory.RUGBY,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_nrl,
            countryLabel = "Australie",
            homeTeam = "Brisbane Broncos",
            awayTeam = "Penrith Panthers",
            homeInitials = "BB",
            awayInitials = "PP",
            kickoffLabel = "10:00",
            odds = listOf(2.20, 18.00, 1.72)
        ),
        MatchItem(
            id = 127,
            sport = SportCategory.TENNIS,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_atp_asia,
            countryLabel = "Japon",
            homeTeam = "Tokyo Seed 1",
            awayTeam = "Sydney Ace 2",
            homeInitials = "TS",
            awayInitials = "SA",
            kickoffLabel = "08:00",
            odds = listOf(1.65, 0.0, 2.30),
            hasDrawMarket = false
        ),
        MatchItem(
            id = 128,
            sport = SportCategory.VOLLEYBALL,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_svleague_volley,
            countryLabel = "Japon",
            homeTeam = "Osaka Sunbirds",
            awayTeam = "Tokyo Bears",
            homeInitials = "OS",
            awayInitials = "TB",
            kickoffLabel = "07:00",
            odds = listOf(1.58, 0.0, 2.40),
            hasDrawMarket = false
        ),
        MatchItem(
            id = 109,
            sport = SportCategory.ESPORTS,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.ASIA_OCEANIA,
            leagueRes = R.string.league_esports_intl,
            countryLabel = "Corée du Sud / Monde",
            homeTeam = "Seoul Pulse",
            awayTeam = "Kivu Cyber",
            homeInitials = "SP",
            awayInitials = "KC",
            kickoffLabel = "19:30",
            odds = listOf(1.92, 0.0, 2.02),
            isLive = true,
            liveScore = "1 - 0",
            liveMinute = 32,
            hasDrawMarket = false
        ),

        // === AFRIQUE (RDC, Maroc, Égypte, Nigeria, Sénégal, Afrique du Sud, Côte d'Ivoire) ===
        MatchItem(
            id = 1,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_congo_foot,
            countryLabel = "RDC",
            homeTeam = "Lubumbashi FC",
            awayTeam = "Kinshasa United",
            homeInitials = "LF",
            awayInitials = "KU",
            kickoffLabel = "16:30",
            odds = listOf(1.85, 3.20, 4.10),
            isMatchOfTheDay = true,
            isLive = true,
            liveScore = "1 - 0",
            liveMinute = 58
        ),
        MatchItem(
            id = 4,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_caf_cl,
            countryLabel = "Maroc / Sénégal",
            homeTeam = "Casablanca Atlas",
            awayTeam = "Dakar Lions",
            homeInitials = "CA",
            awayInitials = "DL",
            kickoffLabel = "21:00",
            odds = listOf(1.90, 3.15, 3.95)
        ),
        MatchItem(
            id = 129,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_egypt_foot,
            countryLabel = "Égypte",
            homeTeam = "Le Caire Rouge",
            awayTeam = "Gizeh Blanc",
            homeInitials = "CR",
            awayInitials = "GB",
            kickoffLabel = "19:00",
            odds = listOf(1.80, 3.25, 4.50)
        ),
        MatchItem(
            id = 130,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_nigeria_foot,
            countryLabel = "Nigeria",
            homeTeam = "Lagos Warriors",
            awayTeam = "Abuja Stars",
            homeInitials = "LW",
            awayInitials = "AS",
            kickoffLabel = "16:00",
            odds = listOf(2.00, 3.15, 3.65)
        ),
        MatchItem(
            id = 131,
            sport = SportCategory.FOOTBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_sa_foot,
            countryLabel = "Afrique du Sud",
            homeTeam = "Pretoria Jaune",
            awayTeam = "Soweto Noirs",
            homeInitials = "PJ",
            awayInitials = "SN",
            kickoffLabel = "18:30",
            odds = listOf(1.78, 3.30, 4.60)
        ),
        MatchItem(
            id = 3,
            sport = SportCategory.BASKETBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_congo_basket,
            countryLabel = "RDC",
            homeTeam = "Copper Stars",
            awayTeam = "City Hoopers",
            homeInitials = "CS",
            awayInitials = "CH",
            kickoffLabel = "20:15",
            odds = listOf(1.72, 0.0, 2.05),
            isLive = true,
            liveScore = "48 - 44",
            liveMinute = 24,
            hasDrawMarket = false
        ),
        MatchItem(
            id = 7,
            sport = SportCategory.HANDBALL,
            scope = MatchScope.NATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_handball_af,
            countryLabel = "Côte d'Ivoire / Cameroun",
            homeTeam = "Abidjan Hand",
            awayTeam = "Yaoundé Force",
            homeInitials = "AH",
            awayInitials = "YF",
            kickoffLabel = "16:00",
            odds = listOf(1.80, 7.00, 2.25)
        ),
        MatchItem(
            id = 107,
            sport = SportCategory.RUGBY,
            scope = MatchScope.INTERNATIONAL,
            region = MatchRegion.AFRICA,
            leagueRes = R.string.league_rugby_intl,
            countryLabel = "Afrique du Sud / NZ",
            homeTeam = "Boks Sélection",
            awayTeam = "Kiwis XV",
            homeInitials = "BS",
            awayInitials = "KX",
            kickoffLabel = "17:00",
            odds = listOf(1.75, 19.50, 2.28)
        )
    )
}
