package com.example.data

import com.example.BuildConfig
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
import com.example.model.Currency
import com.example.model.DemoUserProfile
import com.example.model.WalletOperationType
import com.example.model.WalletTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Arrays
import java.util.UUID
import java.util.concurrent.TimeUnit

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String
)

sealed interface SupabaseAuthResult {
    data class Success(
        val session: SupabaseSession,
        val emailConfirmationRequired: Boolean = false
    ) : SupabaseAuthResult

    data class EmailConfirmationNeeded(val message: String) : SupabaseAuthResult
    data class Error(val message: String) : SupabaseAuthResult
}

data class SupabaseUserSnapshot(
    val profile: DemoUserProfile?,
    val balanceCdf: Double?,
    val balanceUsd: Double?,
    val bonusBalanceCdf: Double?,
    val bonusBalanceUsd: Double?,
    val tickets: List<BetTicketRecord>?,
    val transactions: List<WalletTransaction>?
)

/**
 * Handles HTTPS Supabase Auth (sign-up, password sign-in, session refresh, logout)
 * and RLS-scoped sync for profiles, bet_tickets, and wallet_transactions.
 *
 * Security notes:
 * - Reads SUPABASE_URL & SUPABASE_ANON_KEY solely from BuildConfig (Secrets panel).
 * - Never sends sb_publishable_ keys inside Authorization: Bearer.
 * - Uses Authorization: Bearer exclusively for authenticated user JWT access tokens.
 * - Blocks accidental sb_secret_ keys immediately.
 * - Never logs passwords, API keys, or session tokens.
 */
class SupabaseAuthAndSyncService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotEmpty() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY") &&
            !anonKey.startsWith("sb_secret_")

    /**
     * Maps a phone number (+dialCode + digits) to a deterministic internal identifier
     * email so Supabase Email/Password Auth works without a paid SMS OTP gateway.
     */
    private fun phoneToAuthEmail(dialCode: String, phoneDigits: String): String {
        val cleanDial = dialCode.filter { it.isDigit() }
        val cleanNum = phoneDigits.filter { it.isDigit() }
        return "u_${cleanDial}${cleanNum}@monbet.app"
    }

    private fun Request.Builder.applyAnonHeaders(): Request.Builder {
        addHeader("apikey", anonKey)
        addHeader("Accept", "application/json")
        if (anonKey.startsWith("eyJ")) {
            addHeader("Authorization", "Bearer $anonKey")
        }
        return this
    }

    private fun Request.Builder.applyUserHeaders(session: SupabaseSession): Request.Builder {
        addHeader("apikey", anonKey)
        addHeader("Accept", "application/json")
        addHeader("Authorization", "Bearer ${session.accessToken}")
        return this
    }

    suspend fun signUp(
        dialCode: String,
        phoneDigits: String,
        passwordChars: CharArray
    ): SupabaseAuthResult = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            Arrays.fill(passwordChars, '\u0000')
            return@withContext SupabaseAuthResult.Error("Supabase non configuré.")
        }

        val email = phoneToAuthEmail(dialCode, phoneDigits)
        val bodyJson = try {
            JSONObject()
                .put("email", email)
                .put("password", String(passwordChars))
                .put("data", JSONObject().put("phone_number", phoneDigits).put("dial_code", dialCode))
                .toString()
        } finally {
            Arrays.fill(passwordChars, '\u0000')
        }

        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/signup")
                .applyAnonHeaders()
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SupabaseAuthResult.Error(parseAuthError(response.code, raw))
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext SupabaseAuthResult.Error("Réponse invalide du serveur.")

                val accessToken = json.optString("access_token")
                val refreshToken = json.optString("refresh_token")
                val userId = json.optJSONObject("user")?.optString("id").orEmpty()

                if (accessToken.isBlank() || userId.isBlank()) {
                    return@withContext SupabaseAuthResult.EmailConfirmationNeeded(
                        "Désactivez « Confirm email » dans Supabase Auth → Providers → Email pour activer la connexion immédiate."
                    )
                }
                SupabaseAuthResult.Success(
                    SupabaseSession(accessToken = accessToken, refreshToken = refreshToken, userId = userId)
                )
            }
        }.getOrElse {
            SupabaseAuthResult.Error("Impossible de joindre Supabase. Vérifiez votre connexion Internet.")
        }
    }

    suspend fun signIn(
        dialCode: String,
        phoneDigits: String,
        passwordChars: CharArray
    ): SupabaseAuthResult = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            Arrays.fill(passwordChars, '\u0000')
            return@withContext SupabaseAuthResult.Error("Supabase non configuré.")
        }

        val email = phoneToAuthEmail(dialCode, phoneDigits)
        val bodyJson = try {
            JSONObject()
                .put("email", email)
                .put("password", String(passwordChars))
                .toString()
        } finally {
            Arrays.fill(passwordChars, '\u0000')
        }

        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .applyAnonHeaders()
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SupabaseAuthResult.Error(parseAuthError(response.code, raw))
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext SupabaseAuthResult.Error("Réponse invalide du serveur.")

                val accessToken = json.optString("access_token")
                val refreshToken = json.optString("refresh_token")
                val userId = json.optJSONObject("user")?.optString("id").orEmpty()
                if (accessToken.isBlank() || userId.isBlank()) {
                    return@withContext SupabaseAuthResult.Error("Session introuvable.")
                }
                SupabaseAuthResult.Success(
                    SupabaseSession(accessToken = accessToken, refreshToken = refreshToken, userId = userId)
                )
            }
        }.getOrElse {
            SupabaseAuthResult.Error("Impossible de joindre Supabase. Vérifiez votre connexion Internet.")
        }
    }

    suspend fun refreshSession(refreshToken: String): SupabaseSession? = withContext(Dispatchers.IO) {
        if (!isConfigured || refreshToken.isBlank()) return@withContext null
        val bodyJson = JSONObject().put("refresh_token", refreshToken).toString()

        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                .applyAnonHeaders()
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val json = JSONObject(response.body?.string().orEmpty())
                val access = json.optString("access_token")
                val nextRefresh = json.optString("refresh_token", refreshToken)
                val userId = json.optJSONObject("user")?.optString("id").orEmpty()
                if (access.isBlank() || userId.isBlank()) null
                else SupabaseSession(accessToken = access, refreshToken = nextRefresh, userId = userId)
            }
        }.getOrNull()
    }

    suspend fun signOut(session: SupabaseSession) = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext
        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/logout")
                .applyUserHeaders(session)
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { }
        }
    }

    suspend fun upsertProfile(
        session: SupabaseSession,
        profile: DemoUserProfile,
        balanceCdf: Double,
        balanceUsd: Double,
        bonusCdf: Double,
        bonusUsd: Double
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext false
        val body = JSONObject()
            .put("user_id", session.userId)
            .put("country_iso", profile.countryIso)
            .put("phone_number", profile.phoneNumber)
            .put("age_verified_18_plus", true)
            .put("used_promo_code", profile.usedPromoCode.ifBlank { JSONObject.NULL })
            .put("personal_referral_code", profile.personalReferralCode)
            .put("invited_count", profile.invitedCount)
            .put("demo_balance_cdf", balanceCdf)
            .put("demo_balance_usd", balanceUsd)
            .put("bonus_balance_cdf", bonusCdf)
            .put("bonus_balance_usd", bonusUsd)
            .toString()

        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/profiles?on_conflict=user_id")
                .applyUserHeaders(session)
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(body.toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun upsertTicket(session: SupabaseSession, ticket: BetTicketRecord): Boolean =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext false
            val picksArray = JSONArray()
            ticket.picksSummary.forEach { picksArray.put(it) }

            val body = JSONObject()
                .put("ticket_id", ticket.ticketId)
                .put("user_id", session.userId)
                .put("status", ticket.status.name)
                .put("currency", ticket.currency.code)
                .put("stake_amount", ticket.stakeAmount)
                .put("combined_odds", ticket.combinedOdds)
                .put("potential_gain", ticket.potentialGain)
                .put("picks_summary", picksArray)
                .toString()

            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/rest/v1/bet_tickets?on_conflict=ticket_id")
                    .applyUserHeaders(session)
                    .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(body.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    suspend fun insertTransaction(session: SupabaseSession, tx: WalletTransaction): Boolean =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext false
            val safeUuid = runCatching { UUID.fromString(tx.id).toString() }
                .getOrDefault(UUID.randomUUID().toString())

            val body = JSONObject()
                .put("id", safeUuid)
                .put("user_id", session.userId)
                .put("tx_type", tx.type.name)
                .put("label", tx.label.take(180))
                .put("amount", tx.amount)
                .put("currency", tx.currency.code)
                .toString()

            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/rest/v1/wallet_transactions")
                    .applyUserHeaders(session)
                    .addHeader("Prefer", "return=minimal")
                    .post(body.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    suspend fun fetchUserSnapshot(session: SupabaseSession): SupabaseUserSnapshot? =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext null
            runCatching {
                val profileReq = Request.Builder()
                    .url("$baseUrl/rest/v1/profiles?user_id=eq.${session.userId}&limit=1")
                    .applyUserHeaders(session)
                    .get()
                    .build()

                var loadedProfile: DemoUserProfile? = null
                var balCdf: Double? = null
                var balUsd: Double? = null
                var bonCdf: Double? = null
                var bonUsd: Double? = null

                client.newCall(profileReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val arr = JSONArray(resp.body?.string().orEmpty().ifBlank { "[]" })
                        val obj = arr.optJSONObject(0)
                        if (obj != null) {
                            loadedProfile = DemoUserProfile(
                                isRegistered = true,
                                countryIso = obj.optString("country_iso", "CD"),
                                phoneNumber = obj.optString("phone_number", ""),
                                usedPromoCode = if (obj.isNull("used_promo_code")) "" else obj.optString("used_promo_code", ""),
                                personalReferralCode = obj.optString("personal_referral_code", "MB-RDC26"),
                                invitedCount = obj.optInt("invited_count", 0)
                            )
                            balCdf = obj.optDouble("demo_balance_cdf", Currency.CDF.defaultDemoBalance)
                            balUsd = obj.optDouble("demo_balance_usd", Currency.USD.defaultDemoBalance)
                            bonCdf = obj.optDouble("bonus_balance_cdf", 0.0)
                            bonUsd = obj.optDouble("bonus_balance_usd", 0.0)
                        }
                    }
                }

                val ticketsReq = Request.Builder()
                    .url("$baseUrl/rest/v1/bet_tickets?user_id=eq.${session.userId}&order=created_at.desc&limit=25")
                    .applyUserHeaders(session)
                    .get()
                    .build()

                val tickets = client.newCall(ticketsReq).execute().use { resp ->
                    if (!resp.isSuccessful) null else parseTickets(resp.body?.string().orEmpty())
                }

                val txReq = Request.Builder()
                    .url("$baseUrl/rest/v1/wallet_transactions?user_id=eq.${session.userId}&order=created_at.desc&limit=25")
                    .applyUserHeaders(session)
                    .get()
                    .build()

                val transactions = client.newCall(txReq).execute().use { resp ->
                    if (!resp.isSuccessful) null else parseTransactions(resp.body?.string().orEmpty())
                }

                SupabaseUserSnapshot(
                    profile = loadedProfile,
                    balanceCdf = balCdf,
                    balanceUsd = balUsd,
                    bonusBalanceCdf = bonCdf,
                    bonusBalanceUsd = bonUsd,
                    tickets = tickets,
                    transactions = transactions
                )
            }.getOrNull()
        }

    private fun parseTickets(raw: String): List<BetTicketRecord> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val list = mutableListOf<BetTicketRecord>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val status = runCatching { BetTicketStatus.valueOf(obj.optString("status")) }
                .getOrDefault(BetTicketStatus.PENDING)
            val currency = Currency.entries.firstOrNull { it.code == obj.optString("currency") }
                ?: Currency.CDF
            val picksArr = obj.optJSONArray("picks_summary") ?: JSONArray()
            val picks = (0 until picksArr.length()).map { idx -> picksArr.optString(idx) }
            val created = obj.optString("created_at").take(16).replace("T", " ")
            list.add(
                BetTicketRecord(
                    ticketId = obj.optString("ticket_id"),
                    createdAt = created,
                    status = status,
                    currency = currency,
                    stakeAmount = obj.optDouble("stake_amount", 0.0),
                    combinedOdds = obj.optDouble("combined_odds", 1.0),
                    potentialGain = obj.optDouble("potential_gain", 0.0),
                    picksSummary = picks
                )
            )
        }
        return list
    }

    private fun parseTransactions(raw: String): List<WalletTransaction> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val list = mutableListOf<WalletTransaction>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val type = runCatching { WalletOperationType.valueOf(obj.optString("tx_type")) }
                .getOrNull() ?: continue
            val currency = Currency.entries.firstOrNull { it.code == obj.optString("currency") }
                ?: Currency.CDF
            val time = obj.optString("created_at").drop(11).take(5).ifBlank { "--:--" }
            list.add(
                WalletTransaction(
                    id = obj.optString("id"),
                    type = type,
                    label = obj.optString("label"),
                    amount = obj.optDouble("amount", 0.0),
                    currency = currency,
                    timestampLabel = time
                )
            )
        }
        return list
    }

    private fun parseAuthError(httpCode: Int, rawBody: String): String {
        val msg = runCatching {
            val obj = JSONObject(rawBody)
            obj.optString("msg").ifBlank { obj.optString("error_description") }
        }.getOrDefault("")
        val lower = msg.lowercase()
        return when {
            lower.contains("already registered") || lower.contains("already exists") ->
                "Ce numéro est déjà inscrit sur le serveur. Utilisez Connexion."
            lower.contains("invalid login") || httpCode == 400 ->
                "Numéro ou mot de passe incorrect."
            lower.contains("email not confirmed") ->
                "Compte non activé : désactivez « Confirm email » dans Supabase Auth."
            httpCode == 429 ->
                "Trop de tentatives serveur. Patientez quelques instants."
            httpCode == 401 || httpCode == 403 ->
                "Clé SUPABASE_ANON_KEY refusée par le serveur (HTTP $httpCode)."
            else -> "Erreur Supabase Auth (HTTP $httpCode)."
        }
    }
}
