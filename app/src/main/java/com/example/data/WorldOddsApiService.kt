package com.example.data

import com.example.BuildConfig
import com.example.R
import com.example.model.BookmakerOdds
import com.example.model.MatchItem
import com.example.model.MatchRegion
import com.example.model.MatchScope
import com.example.model.SportCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

sealed interface WorldOddsStatus {
    data object NotConfigured : WorldOddsStatus
    data object Loading : WorldOddsStatus
    data class Connected(
        val matchCount: Int,
        val bookmakerCount: Int,
        val remainingQuota: String?
    ) : WorldOddsStatus
    data class Error(val message: String) : WorldOddsStatus
}

class WorldOddsApiService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .build()

    private val apiKey: String
        get() = BuildConfig.ODDS_API_KEY.trim()

    val isConfigured: Boolean
        get() = apiKey.isNotEmpty() && !apiKey.contains("YOUR_THE_ODDS_API_KEY")

    suspend fun fetchUpcomingWorldOdds(): Pair<WorldOddsStatus, List<MatchItem>?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext WorldOddsStatus.NotConfigured to null
            }

            try {
                // Requests upcoming global fixtures across eu, uk, us, au regions in decimal format
                val url = "https://api.the-odds-api.com/v4/sports/upcoming/odds/" +
                    "?regions=eu,uk,us,au&markets=h2h&oddsFormat=decimal&apiKey=$apiKey"

                val request = Request.Builder()
                    .url(url)
                    .addHeader("Accept", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val remaining = response.header("x-requests-remaining")
                    if (!response.isSuccessful) {
                        val code = response.code
                        val hint = when (code) {
                            401 -> "Clé ODDS_API_KEY invalide (HTTP 401)."
                            422 -> "Paramètres de requête refusés (HTTP 422)."
                            429 -> "Quota API atteint ou trop de requêtes (HTTP 429)."
                            else -> "Erreur du flux mondial (HTTP $code)."
                        }
                        return@withContext WorldOddsStatus.Error(hint) to null
                    }

                    val body = response.body?.string().orEmpty()
                    val (matches, bookmakerCount) = parseEvents(body)
                    if (matches.isEmpty()) {
                        return@withContext WorldOddsStatus.Error("Aucun match retourné pour l'instant.") to null
                    }
                    WorldOddsStatus.Connected(
                        matchCount = matches.size,
                        bookmakerCount = bookmakerCount,
                        remainingQuota = remaining
                    ) to matches
                }
            } catch (_: Exception) {
                WorldOddsStatus.Error("Impossible de joindre le flux mondial. Vérifiez la connexion.") to null
            }
        }

    private fun parseEvents(jsonText: String): Pair<List<MatchItem>, Int> {
        if (jsonText.isBlank()) return emptyList<MatchItem>() to 0
        val array = JSONArray(jsonText)
        val matches = mutableListOf<MatchItem>()
        val uniqueBookmakers = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val event = array.optJSONObject(i) ?: continue
            val eventId = event.optString("id")
            val sportKey = event.optString("sport_key").lowercase(Locale.US)
            val sportTitle = event.optString("sport_title").trim()
            val homeTeam = event.optString("home_team").trim()
            val awayTeam = event.optString("away_team").trim()
            if (homeTeam.isEmpty() || awayTeam.isEmpty()) continue

            val sport = mapSportCategory(sportKey)
            val region = mapRegion(sportKey, sportTitle)
            val kickoff = formatIsoKickoff(event.optString("commence_time"))

            val bookmakersArray = event.optJSONArray("bookmakers") ?: continue
            val rawQuotes = mutableListOf<BookmakerOdds>()

            for (b in 0 until bookmakersArray.length()) {
                val bm = bookmakersArray.optJSONObject(b) ?: continue
                val bmKey = bm.optString("key").trim()
                val bmTitle = bm.optString("title").trim()
                if (bmKey.isEmpty() || bmTitle.isEmpty()) continue

                val markets = bm.optJSONArray("markets") ?: continue
                val h2h = (0 until markets.length())
                    .mapNotNull { markets.optJSONObject(it) }
                    .firstOrNull { it.optString("key") == "h2h" }
                    ?: continue

                val outcomes = h2h.optJSONArray("outcomes") ?: continue
                var homePrice = 0.0
                var drawPrice = 0.0
                var awayPrice = 0.0

                for (o in 0 until outcomes.length()) {
                    val outcome = outcomes.optJSONObject(o) ?: continue
                    val name = outcome.optString("name").trim()
                    val price = outcome.optDouble("price", 0.0)
                    if (price < 1.01) continue
                    when {
                        name.equals(homeTeam, ignoreCase = true) -> homePrice = price
                        name.equals(awayTeam, ignoreCase = true) -> awayPrice = price
                        name.equals("Draw", ignoreCase = true) -> drawPrice = price
                    }
                }

                if (homePrice < 1.01 || awayPrice < 1.01) continue
                uniqueBookmakers.add(bmKey)
                val oddsList = if (drawPrice >= 1.01) {
                    listOf(homePrice, drawPrice, awayPrice)
                } else {
                    listOf(homePrice, 0.0, awayPrice)
                }

                rawQuotes.add(
                    BookmakerOdds(
                        bookmakerKey = bmKey,
                        bookmakerName = bmTitle,
                        regionTag = detectBookmakerRegion(bmKey),
                        odds = oddsList,
                        isLiveFeed = true,
                        lastUpdateLabel = formatIsoTimeOnly(bm.optString("last_update"))
                    )
                )
            }

            if (rawQuotes.isEmpty()) continue

            val markedQuotes = markBestBookmakerOdds(rawQuotes)
            val avgHome = markedQuotes.map { it.odds[0] }.average()
            val validDraws = markedQuotes.mapNotNull { it.odds.getOrNull(1)?.takeIf { d -> d >= 1.01 } }
            val avgDraw = if (validDraws.isNotEmpty()) validDraws.average() else 0.0
            val avgAway = markedQuotes.map { it.odds[2] }.average()
            val summaryOdds = if (avgDraw >= 1.01) {
                listOf(avgHome, avgDraw, avgAway)
            } else {
                listOf(avgHome, 0.0, avgAway)
            }

            val stableId = 10_000 + (abs(eventId.hashCode()) % 890_000)

            matches.add(
                MatchItem(
                    id = stableId,
                    sport = sport,
                    scope = if (region == MatchRegion.AFRICA) MatchScope.NATIONAL else MatchScope.INTERNATIONAL,
                    region = region,
                    leagueRes = defaultLeagueRes(sport),
                    leagueLabelOverride = sportTitle.ifEmpty { null },
                    countryLabel = inferCountryLabel(sportKey, region),
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    homeInitials = buildInitials(homeTeam),
                    awayInitials = buildInitials(awayTeam),
                    kickoffLabel = kickoff,
                    odds = summaryOdds,
                    previousOdds = summaryOdds,
                    bookmakerOdds = markedQuotes,
                    isMatchOfTheDay = i < 4,
                    isLive = false,
                    isFromLiveApi = true,
                    hasDrawMarket = avgDraw >= 1.01
                )
            )
        }

        return matches to uniqueBookmakers.size
    }

    private fun markBestBookmakerOdds(quotes: List<BookmakerOdds>): List<BookmakerOdds> {
        val max1 = quotes.maxOfOrNull { it.odds.getOrNull(0) ?: 0.0 } ?: 0.0
        val maxN = quotes.mapNotNull { it.odds.getOrNull(1)?.takeIf { d -> d >= 1.01 } }.maxOrNull() ?: 0.0
        val max2 = quotes.maxOfOrNull { it.odds.getOrNull(2) ?: 0.0 } ?: 0.0
        return quotes.map { q ->
            q.copy(
                isBest1 = (q.odds.getOrNull(0) ?: 0.0) >= max1 - 0.001 && max1 >= 1.01,
                isBestN = (q.odds.getOrNull(1) ?: 0.0) >= maxN - 0.001 && maxN >= 1.01,
                isBest2 = (q.odds.getOrNull(2) ?: 0.0) >= max2 - 0.001 && max2 >= 1.01
            )
        }
    }

    private fun mapSportCategory(sportKey: String): SportCategory = when {
        sportKey.startsWith("soccer") -> SportCategory.FOOTBALL
        sportKey.startsWith("basketball") -> SportCategory.BASKETBALL
        sportKey.startsWith("tennis") -> SportCategory.TENNIS
        sportKey.startsWith("volleyball") -> SportCategory.VOLLEYBALL
        sportKey.startsWith("handball") -> SportCategory.HANDBALL
        sportKey.startsWith("rugby") -> SportCategory.RUGBY
        sportKey.startsWith("icehockey") -> SportCategory.HOCKEY
        sportKey.startsWith("esports") -> SportCategory.ESPORTS
        else -> SportCategory.FOOTBALL
    }

    private fun mapRegion(sportKey: String, sportTitle: String): MatchRegion {
        val hay = "$sportKey $sportTitle".lowercase(Locale.US)
        return when {
            listOf("africa", "caf", "egypt", "morocco", "south_africa", "congo", "nigeria").any { it in hay } ->
                MatchRegion.AFRICA
            listOf(
                "usa", "us_", "nba", "nfl", "nhl", "mlb", "mls", "ncaa", "brazil",
                "argentina", "mexico", "libertadores", "americas", "copa"
            ).any { it in hay } -> MatchRegion.AMERICAS
            listOf(
                "japan", "j_league", "korea", "k_league", "china", "saudi", "asia",
                "australia", "a_league", "nrl", "afl", "cricket"
            ).any { it in hay } -> MatchRegion.ASIA_OCEANIA
            else -> MatchRegion.EUROPE
        }
    }

    private fun inferCountryLabel(sportKey: String, region: MatchRegion): String = when {
        "epl" in sportKey || "england" in sportKey -> "Angleterre"
        "spain" in sportKey || "la_liga" in sportKey -> "Espagne"
        "italy" in sportKey || "serie_a" in sportKey -> "Italie"
        "france" in sportKey || "ligue_one" in sportKey -> "France"
        "germany" in sportKey || "bundesliga" in sportKey -> "Allemagne"
        "portugal" in sportKey -> "Portugal"
        "brazil" in sportKey -> "Brésil"
        "argentina" in sportKey -> "Argentine"
        "mexico" in sportKey -> "Mexique"
        "usa" in sportKey || "nba" in sportKey || "nhl" in sportKey || "nfl" in sportKey || "mlb" in sportKey -> "États-Unis"
        "japan" in sportKey -> "Japon"
        "korea" in sportKey -> "Corée du Sud"
        "australia" in sportKey || "nrl" in sportKey || "afl" in sportKey -> "Australie"
        "saudi" in sportKey -> "Arabie Saoudite"
        "uefa" in sportKey -> "Europe"
        else -> when (region) {
            MatchRegion.AFRICA -> "Afrique"
            MatchRegion.EUROPE -> "Europe"
            MatchRegion.AMERICAS -> "Amériques"
            MatchRegion.ASIA_OCEANIA -> "Asie / Océanie"
            MatchRegion.ALL -> "Monde"
        }
    }

    private fun detectBookmakerRegion(key: String): String = when {
        key in listOf("draftkings", "fanduel", "betmgm", "caesars", "espnbet", "bovada", "betrivers") -> "US"
        key in listOf("betfair_ex_uk", "williamhill", "ladbrokes_uk", "skybet", "paddypower", "coral", "bet365") -> "UK"
        key in listOf("sportsbet", "tab", "pointsbetau", "neds", "ladbrokes_au") -> "AU"
        else -> "EU"
    }

    private fun buildInitials(name: String): String {
        val parts = name.trim().split(" ").filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
        } else {
            name.take(2).uppercase(Locale.US)
        }
    }

    private fun formatIsoKickoff(iso: String): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(iso) ?: return@runCatching iso.take(10)
            SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(date)
        }.getOrDefault("Bientôt")
    }

    private fun formatIsoTimeOnly(iso: String): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(iso) ?: return@runCatching ""
            SimpleDateFormat("HH:mm", Locale.FRANCE).format(date)
        }.getOrDefault("")
    }

    private fun defaultLeagueRes(sport: SportCategory): Int = when (sport) {
        SportCategory.FOOTBALL -> R.string.league_euro_cl
        SportCategory.BASKETBALL -> R.string.league_intl_basket
        SportCategory.TENNIS -> R.string.league_intl_tennis
        SportCategory.VOLLEYBALL -> R.string.league_intl_volley
        SportCategory.HANDBALL -> R.string.league_handball_intl
        SportCategory.RUGBY -> R.string.league_rugby_intl
        SportCategory.HOCKEY -> R.string.league_hockey_intl
        SportCategory.ESPORTS -> R.string.league_esports_intl
        SportCategory.ALL -> R.string.league_euro_cl
    }
}
