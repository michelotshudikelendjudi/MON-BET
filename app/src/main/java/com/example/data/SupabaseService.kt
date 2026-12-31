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
import java.util.concurrent.TimeUnit

sealed interface SupabaseConnectionState {
    data object NotConfigured : SupabaseConnectionState
    data object Checking : SupabaseConnectionState
    data class Connected(val matchCount: Int) : SupabaseConnectionState
    data class Error(val message: String) : SupabaseConnectionState
}

class SupabaseService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    private val isSecretKeyAccidentallyUsed: Boolean
        get() = anonKey.startsWith("sb_secret_")

    private val isLegacyJwtKey: Boolean
        get() = anonKey.startsWith("eyJ")

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotEmpty() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY")

    private fun Request.Builder.applySupabaseHeaders(): Request.Builder {
        addHeader("apikey", anonKey)
        addHeader("Accept", "application/json")
        // Modern sb_publishable_ keys are NOT JWTs and must only be sent in apikey header.
        if (isLegacyJwtKey) {
            addHeader("Authorization", "Bearer $anonKey")
        }
        return this
    }

    suspend fun testAndFetchMatches(): Pair<SupabaseConnectionState, List<MatchItem>?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext SupabaseConnectionState.NotConfigured to null
            }
            if (isSecretKeyAccidentallyUsed) {
                return@withContext SupabaseConnectionState.Error(
                    "Sécurité : ne placez jamais une clé sb_secret_ dans l'application Android. Utilisez uniquement la clé Publishable (sb_publishable_...) ou anon."
                ) to null
            }

            try {
                val request = Request.Builder()
                    .url("$baseUrl/rest/v1/matches?select=*&order=id.asc&limit=100")
                    .applySupabaseHeaders()
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val code = response.code
                        val hint = when (code) {
                            401, 403 -> "Clé Publishable/anon refusée ou RLS à vérifier (HTTP $code)"
                            404 -> "Table 'matches' introuvable : exécutez supabase_schema.sql"
                            else -> "Erreur serveur Supabase (HTTP $code)"
                        }
                        return@withContext SupabaseConnectionState.Error(hint) to null
                    }

                    val body = response.body?.string().orEmpty()
                    val oddsByMatchId = fetchBookmakerOddsMap()
                    val parsed = parseMatches(body, oddsByMatchId)
                    SupabaseConnectionState.Connected(parsed.size) to parsed.ifEmpty { null }
                }
            } catch (e: Exception) {
                SupabaseConnectionState.Error("Connexion impossible : vérifiez l'URL ou le réseau.") to null
            }
        }

    private fun fetchBookmakerOddsMap(): Map<Int, List<BookmakerOdds>> {
        return runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/bookmaker_odds?select=*&limit=500")
                .applySupabaseHeaders()
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyMap()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return emptyMap()

                val array = JSONArray(body)
                val grouped = mutableMapOf<Int, MutableList<BookmakerOdds>>()

                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val matchId = obj.optInt("match_id", -1)
                    if (matchId <= 0) continue

                    val oddHome = obj.optDouble("odd_home", 0.0)
                    val oddDraw = if (obj.isNull("odd_draw")) 0.0 else obj.optDouble("odd_draw", 0.0)
                    val oddAway = obj.optDouble("odd_away", 0.0)
                    if (oddHome < 1.01 || oddAway < 1.01) continue

                    val name = obj.optString("bookmaker_name").trim()
                    val key = obj.optString("bookmaker_key", name.lowercase().replace(" ", "_")).trim()
                    if (name.isEmpty()) continue

                    grouped.getOrPut(matchId) { mutableListOf() }.add(
                        BookmakerOdds(
                            bookmakerKey = key,
                            bookmakerName = name,
                            regionTag = obj.optString("region_tag", "INTL").uppercase(),
                            odds = listOf(oddHome, if (oddDraw >= 1.01) oddDraw else 0.0, oddAway),
                            isLiveFeed = true,
                            lastUpdateLabel = obj.optString("updated_at").take(16).replace("T", " ")
                        )
                    )
                }

                grouped.mapValues { (_, list) ->
                    val max1 = list.maxOfOrNull { it.odds.getOrElse(0) { 0.0 } } ?: 0.0
                    val maxN = list.map { it.odds.getOrElse(1) { 0.0 } }.filter { it >= 1.01 }.maxOrNull() ?: 0.0
                    val max2 = list.maxOfOrNull { it.odds.getOrElse(2) { 0.0 } } ?: 0.0

                    list.map { item ->
                        item.copy(
                            isBest1 = item.odds.getOrElse(0) { 0.0 } == max1 && max1 >= 1.01,
                            isBestN = maxN >= 1.01 && item.odds.getOrElse(1) { 0.0 } == maxN,
                            isBest2 = item.odds.getOrElse(2) { 0.0 } == max2 && max2 >= 1.01
                        )
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun parseMatches(
        jsonText: String,
        bookmakerMap: Map<Int, List<BookmakerOdds>>
    ): List<MatchItem> {
        if (jsonText.isBlank()) return emptyList()
        val array = JSONArray(jsonText)
        val results = mutableListOf<MatchItem>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optInt("id", -1)
            if (id <= 0) continue

            val sport = runCatching {
                SportCategory.valueOf(obj.optString("sport", "FOOTBALL").uppercase())
            }.getOrDefault(SportCategory.FOOTBALL)

            val scope = runCatching {
                MatchScope.valueOf(obj.optString("scope", "NATIONAL").uppercase())
            }.getOrDefault(MatchScope.NATIONAL)

            val region = runCatching {
                val raw = obj.optString("region", "").uppercase()
                if (raw.isNotBlank()) MatchRegion.valueOf(raw)
                else if (scope == MatchScope.NATIONAL) MatchRegion.AFRICA else MatchRegion.EUROPE
            }.getOrDefault(if (scope == MatchScope.NATIONAL) MatchRegion.AFRICA else MatchRegion.EUROPE)

            val homeOdd = obj.optDouble("odd_home", 0.0)
            val rawDrawOdd = if (obj.isNull("odd_draw")) 0.0 else obj.optDouble("odd_draw", 0.0)
            val awayOdd = obj.optDouble("odd_away", 0.0)
            if (homeOdd < 1.01 || awayOdd < 1.01) continue

            val hasDrawMarket = if (obj.has("has_draw_market") && !obj.isNull("has_draw_market")) {
                obj.optBoolean("has_draw_market", rawDrawOdd >= 1.01) && rawDrawOdd >= 1.01
            } else {
                rawDrawOdd >= 1.01
            }
            val normalizedDrawOdd = if (hasDrawMarket) rawDrawOdd else 0.0

            val homeTeam = obj.optString("home_team").trim()
            val awayTeam = obj.optString("away_team").trim()
            if (homeTeam.isEmpty() || awayTeam.isEmpty()) continue

            val leagueLabel = obj.optString("league_name").trim().ifEmpty { null }
            val countryLabel = obj.optString("country_label").trim()
            val liveScore = if (obj.isNull("live_score")) null else obj.optString("live_score").trim().ifEmpty { null }
            val liveMinute = if (obj.isNull("live_minute")) null else obj.optInt("live_minute", 0)
            val bkOdds = bookmakerMap[id].orEmpty()

            results.add(
                MatchItem(
                    id = id,
                    sport = sport,
                    scope = scope,
                    region = region,
                    countryLabel = countryLabel,
                    leagueRes = defaultLeagueRes(sport, scope),
                    leagueLabelOverride = leagueLabel,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    homeInitials = obj.optString("home_initials", homeTeam.take(2).uppercase()).take(2),
                    awayInitials = obj.optString("away_initials", awayTeam.take(2).uppercase()).take(2),
                    kickoffLabel = obj.optString("kickoff_label", "20:00"),
                    odds = listOf(homeOdd, normalizedDrawOdd, awayOdd),
                    isMatchOfTheDay = obj.optBoolean("is_match_of_the_day", false),
                    isLive = obj.optBoolean("is_live", false),
                    liveScore = liveScore,
                    liveMinute = liveMinute,
                    bookmakerOdds = bkOdds,
                    isFromLiveApi = bkOdds.isNotEmpty(),
                    hasDrawMarket = hasDrawMarket
                )
            )
        }
        return results
    }

    private fun defaultLeagueRes(sport: SportCategory, scope: MatchScope): Int = when (sport) {
        SportCategory.FOOTBALL -> if (scope == MatchScope.NATIONAL) R.string.league_congo_foot else R.string.league_euro_cl
        SportCategory.BASKETBALL -> if (scope == MatchScope.NATIONAL) R.string.league_congo_basket else R.string.league_intl_basket
        SportCategory.TENNIS -> if (scope == MatchScope.NATIONAL) R.string.league_congo_tennis else R.string.league_intl_tennis
        SportCategory.VOLLEYBALL -> if (scope == MatchScope.NATIONAL) R.string.league_congo_volley else R.string.league_intl_volley
        SportCategory.HANDBALL -> if (scope == MatchScope.NATIONAL) R.string.league_handball_af else R.string.league_handball_intl
        SportCategory.RUGBY -> R.string.league_rugby_intl
        SportCategory.HOCKEY -> R.string.league_hockey_intl
        SportCategory.ESPORTS -> R.string.league_esports_intl
        SportCategory.ALL -> R.string.league_congo_foot
    }
}
