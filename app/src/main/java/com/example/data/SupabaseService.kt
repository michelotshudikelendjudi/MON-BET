package com.example.data

import com.example.BuildConfig
import com.example.R
import com.example.model.MatchItem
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

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotEmpty() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY")

    suspend fun testAndFetchMatches(): Pair<SupabaseConnectionState, List<MatchItem>?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext SupabaseConnectionState.NotConfigured to null
            }

            try {
                val request = Request.Builder()
                    .url("$baseUrl/rest/v1/matches?select=*&order=id.asc&limit=50")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $anonKey")
                    .addHeader("Accept", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val code = response.code
                        val hint = when (code) {
                            401, 403 -> "Clé anon refusée ou RLS à vérifier (HTTP $code)"
                            404 -> "Table 'matches' introuvable : exécutez supabase_schema.sql"
                            else -> "Erreur serveur Supabase (HTTP $code)"
                        }
                        return@withContext SupabaseConnectionState.Error(hint) to null
                    }

                    val body = response.body?.string().orEmpty()
                    val parsed = parseMatches(body)
                    SupabaseConnectionState.Connected(parsed.size) to parsed.ifEmpty { null }
                }
            } catch (e: Exception) {
                SupabaseConnectionState.Error("Connexion impossible : vérifiez l'URL ou le réseau.") to null
            }
        }

    private fun parseMatches(jsonText: String): List<MatchItem> {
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

            val homeOdd = obj.optDouble("odd_home", 0.0)
            val drawOdd = obj.optDouble("odd_draw", 0.0)
            val awayOdd = obj.optDouble("odd_away", 0.0)
            if (homeOdd < 1.01 || drawOdd < 1.01 || awayOdd < 1.01) continue

            val homeTeam = obj.optString("home_team").trim()
            val awayTeam = obj.optString("away_team").trim()
            if (homeTeam.isEmpty() || awayTeam.isEmpty()) continue

            val leagueLabel = obj.optString("league_name").trim().ifEmpty { null }
            val liveScore = if (obj.isNull("live_score")) null else obj.optString("live_score").trim().ifEmpty { null }
            val liveMinute = if (obj.isNull("live_minute")) null else obj.optInt("live_minute", 0)

            results.add(
                MatchItem(
                    id = id,
                    sport = sport,
                    scope = scope,
                    leagueRes = defaultLeagueRes(sport, scope),
                    leagueLabelOverride = leagueLabel,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    homeInitials = obj.optString("home_initials", homeTeam.take(2).uppercase()).take(2),
                    awayInitials = obj.optString("away_initials", awayTeam.take(2).uppercase()).take(2),
                    kickoffLabel = obj.optString("kickoff_label", "20:00"),
                    odds = listOf(homeOdd, drawOdd, awayOdd),
                    isMatchOfTheDay = obj.optBoolean("is_match_of_the_day", false),
                    isLive = obj.optBoolean("is_live", false),
                    liveScore = liveScore,
                    liveMinute = liveMinute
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
