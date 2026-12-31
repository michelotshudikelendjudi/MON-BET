package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
import com.example.model.Currency
import com.example.model.DemoUserProfile
import com.example.model.ThemeMode
import com.example.model.WalletOperationType
import com.example.model.WalletTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.monBetDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "monbet_demo_prefs"
)

data class PersistedMonBetData(
    val isAgeVerified: Boolean = false,
    val selectedCountryIso: String = "CD",
    val selectedCurrency: Currency = Currency.CDF,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hideBalances: Boolean = false,
    val confirmWithdrawals: Boolean = true,
    val pinSalt: String = "",
    val pinHash: String = "",
    val accountPasswordHash: String = "",
    val sbAccessToken: String = "",
    val sbRefreshToken: String = "",
    val sbUserId: String = "",
    val favoriteMatchIds: Set<Int> = emptySet(),
    val dailyLimitCdf: Double = 0.0,
    val dailyLimitUsd: Double = 0.0,
    val dailyStakedCdf: Double = 0.0,
    val dailyStakedUsd: Double = 0.0,
    val profile: DemoUserProfile = DemoUserProfile(),
    val balanceCdf: Double = Currency.CDF.defaultDemoBalance,
    val balanceUsd: Double = Currency.USD.defaultDemoBalance,
    val bonusBalanceCdf: Double = 0.0,
    val bonusBalanceUsd: Double = 0.0,
    val transactions: List<WalletTransaction> = emptyList(),
    val betHistory: List<BetTicketRecord> = emptyList()
)

class MonBetPreferences(private val context: Context) {

    private object Keys {
        val AGE_VERIFIED = booleanPreferencesKey("age_verified_18_plus")
        val COUNTRY_ISO = stringPreferencesKey("selected_country_iso")
        val CURRENCY = stringPreferencesKey("selected_currency")
        val THEME_MODE = stringPreferencesKey("user_theme_mode")
        val HIDE_BALANCES = booleanPreferencesKey("user_hide_balances")
        val CONFIRM_WITHDRAWALS = booleanPreferencesKey("user_confirm_withdrawals")
        val PIN_SALT = stringPreferencesKey("security_pin_salt")
        val PIN_HASH = stringPreferencesKey("security_pin_hash")
        val ACCOUNT_PASSWORD_HASH = stringPreferencesKey("security_account_password_hash")
        val SB_ACCESS_TOKEN = stringPreferencesKey("sb_session_access_token")
        val SB_REFRESH_TOKEN = stringPreferencesKey("sb_session_refresh_token")
        val SB_USER_ID = stringPreferencesKey("sb_session_user_id")
        val FAVORITES = stringSetPreferencesKey("favorite_match_ids")
        val DAILY_LIMIT_CDF = doublePreferencesKey("daily_limit_cdf")
        val DAILY_LIMIT_USD = doublePreferencesKey("daily_limit_usd")
        val DAILY_STAKED_CDF = doublePreferencesKey("daily_staked_cdf")
        val DAILY_STAKED_USD = doublePreferencesKey("daily_staked_usd")
        val DAILY_DATE_KEY = stringPreferencesKey("daily_staked_date_key")
        val IS_REGISTERED = booleanPreferencesKey("demo_is_registered")
        val USER_COUNTRY_ISO = stringPreferencesKey("demo_user_country_iso")
        val USER_PHONE = stringPreferencesKey("demo_user_phone")
        val USED_PROMO = stringPreferencesKey("demo_used_promo")
        val OWN_REF_CODE = stringPreferencesKey("demo_own_ref_code")
        val INVITED_COUNT = intPreferencesKey("demo_invited_count")
        val BALANCE_CDF = doublePreferencesKey("demo_balance_cdf")
        val BALANCE_USD = doublePreferencesKey("demo_balance_usd")
        val BONUS_CDF = doublePreferencesKey("demo_bonus_cdf")
        val BONUS_USD = doublePreferencesKey("demo_bonus_usd")
        val TRANSACTIONS = stringPreferencesKey("demo_transactions_log")
        val BET_HISTORY = stringPreferencesKey("demo_bet_history_log")
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val dataFlow: Flow<PersistedMonBetData> = context.monBetDataStore.data.map { prefs ->
        val currencyCode = prefs[Keys.CURRENCY] ?: Currency.CDF.code
        val currency = Currency.entries.firstOrNull { it.code == currencyCode } ?: Currency.CDF
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        val favs = prefs[Keys.FAVORITES].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        val storedDay = prefs[Keys.DAILY_DATE_KEY].orEmpty()
        val isToday = storedDay == todayKey()

        PersistedMonBetData(
            isAgeVerified = prefs[Keys.AGE_VERIFIED] ?: false,
            selectedCountryIso = prefs[Keys.COUNTRY_ISO] ?: "CD",
            selectedCurrency = currency,
            themeMode = themeMode,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false,
            confirmWithdrawals = prefs[Keys.CONFIRM_WITHDRAWALS] ?: true,
            pinSalt = prefs[Keys.PIN_SALT].orEmpty(),
            pinHash = prefs[Keys.PIN_HASH].orEmpty(),
            accountPasswordHash = prefs[Keys.ACCOUNT_PASSWORD_HASH].orEmpty(),
            sbAccessToken = prefs[Keys.SB_ACCESS_TOKEN].orEmpty(),
            sbRefreshToken = prefs[Keys.SB_REFRESH_TOKEN].orEmpty(),
            sbUserId = prefs[Keys.SB_USER_ID].orEmpty(),
            favoriteMatchIds = favs,
            dailyLimitCdf = prefs[Keys.DAILY_LIMIT_CDF] ?: 0.0,
            dailyLimitUsd = prefs[Keys.DAILY_LIMIT_USD] ?: 0.0,
            dailyStakedCdf = if (isToday) (prefs[Keys.DAILY_STAKED_CDF] ?: 0.0) else 0.0,
            dailyStakedUsd = if (isToday) (prefs[Keys.DAILY_STAKED_USD] ?: 0.0) else 0.0,
            profile = DemoUserProfile(
                isRegistered = prefs[Keys.IS_REGISTERED] ?: false,
                countryIso = prefs[Keys.USER_COUNTRY_ISO] ?: (prefs[Keys.COUNTRY_ISO] ?: "CD"),
                phoneNumber = prefs[Keys.USER_PHONE].orEmpty(),
                usedPromoCode = prefs[Keys.USED_PROMO].orEmpty(),
                personalReferralCode = prefs[Keys.OWN_REF_CODE] ?: "MB-RDC26",
                invitedCount = prefs[Keys.INVITED_COUNT] ?: 0
            ),
            balanceCdf = prefs[Keys.BALANCE_CDF] ?: Currency.CDF.defaultDemoBalance,
            balanceUsd = prefs[Keys.BALANCE_USD] ?: Currency.USD.defaultDemoBalance,
            bonusBalanceCdf = prefs[Keys.BONUS_CDF] ?: 0.0,
            bonusBalanceUsd = prefs[Keys.BONUS_USD] ?: 0.0,
            transactions = decodeTransactions(prefs[Keys.TRANSACTIONS].orEmpty()),
            betHistory = decodeBetHistory(prefs[Keys.BET_HISTORY].orEmpty())
        )
    }

    suspend fun saveAgeVerified(verified: Boolean) {
        context.monBetDataStore.edit { it[Keys.AGE_VERIFIED] = verified }
    }

    suspend fun saveCountry(iso: String) {
        context.monBetDataStore.edit { it[Keys.COUNTRY_ISO] = iso }
    }

    suspend fun saveCurrency(currency: Currency) {
        context.monBetDataStore.edit { it[Keys.CURRENCY] = currency.code }
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.monBetDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun saveHideBalances(hidden: Boolean) {
        context.monBetDataStore.edit { it[Keys.HIDE_BALANCES] = hidden }
    }

    suspend fun saveConfirmWithdrawals(enabled: Boolean) {
        context.monBetDataStore.edit { it[Keys.CONFIRM_WITHDRAWALS] = enabled }
    }

    suspend fun savePinCredentials(salt: String, hash: String) {
        context.monBetDataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun saveAccountPasswordHash(encodedHash: String) {
        context.monBetDataStore.edit {
            it[Keys.ACCOUNT_PASSWORD_HASH] = encodedHash
        }
    }

    suspend fun saveSupabaseSession(accessToken: String, refreshToken: String, userId: String) {
        context.monBetDataStore.edit {
            it[Keys.SB_ACCESS_TOKEN] = accessToken
            it[Keys.SB_REFRESH_TOKEN] = refreshToken
            it[Keys.SB_USER_ID] = userId
        }
    }

    suspend fun clearSupabaseSession() {
        context.monBetDataStore.edit {
            it.remove(Keys.SB_ACCESS_TOKEN)
            it.remove(Keys.SB_REFRESH_TOKEN)
            it.remove(Keys.SB_USER_ID)
        }
    }

    suspend fun saveFavorites(ids: Set<Int>) {
        context.monBetDataStore.edit { it[Keys.FAVORITES] = ids.map { id -> id.toString() }.toSet() }
    }

    suspend fun saveDailyLimits(limitCdf: Double, limitUsd: Double) {
        context.monBetDataStore.edit {
            it[Keys.DAILY_LIMIT_CDF] = limitCdf
            it[Keys.DAILY_LIMIT_USD] = limitUsd
        }
    }

    suspend fun saveDailyStaked(stakedCdf: Double, stakedUsd: Double) {
        context.monBetDataStore.edit {
            it[Keys.DAILY_DATE_KEY] = todayKey()
            it[Keys.DAILY_STAKED_CDF] = stakedCdf
            it[Keys.DAILY_STAKED_USD] = stakedUsd
        }
    }

    suspend fun saveProfile(profile: DemoUserProfile) {
        context.monBetDataStore.edit { prefs ->
            prefs[Keys.IS_REGISTERED] = profile.isRegistered
            prefs[Keys.COUNTRY_ISO] = profile.countryIso
            prefs[Keys.USER_COUNTRY_ISO] = profile.countryIso
            prefs[Keys.USER_PHONE] = profile.phoneNumber
            prefs[Keys.USED_PROMO] = profile.usedPromoCode
            prefs[Keys.OWN_REF_CODE] = profile.personalReferralCode
            prefs[Keys.INVITED_COUNT] = profile.invitedCount
        }
    }

    suspend fun saveBalancesAndLogs(
        balanceCdf: Double,
        balanceUsd: Double,
        bonusCdf: Double,
        bonusUsd: Double,
        transactions: List<WalletTransaction>,
        betHistory: List<BetTicketRecord>
    ) {
        context.monBetDataStore.edit { prefs ->
            prefs[Keys.BALANCE_CDF] = balanceCdf
            prefs[Keys.BALANCE_USD] = balanceUsd
            prefs[Keys.BONUS_CDF] = bonusCdf
            prefs[Keys.BONUS_USD] = bonusUsd
            prefs[Keys.TRANSACTIONS] = encodeTransactions(transactions.take(25))
            prefs[Keys.BET_HISTORY] = encodeBetHistory(betHistory.take(25))
        }
    }

    private fun encodeTransactions(list: List<WalletTransaction>): String =
        list.joinToString("\n") { tx ->
            val safeLabel = tx.label.replace("|", "/").replace("\n", " ")
            listOf(tx.id, tx.type.name, safeLabel, tx.amount.toString(), tx.currency.code, tx.timestampLabel)
                .joinToString("|")
        }

    private fun decodeTransactions(raw: String): List<WalletTransaction> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 6) return@mapNotNull null
                val type = runCatching { WalletOperationType.valueOf(parts[1]) }.getOrNull()
                    ?: return@mapNotNull null
                val amount = parts[3].toDoubleOrNull() ?: return@mapNotNull null
                val currency = Currency.entries.firstOrNull { it.code == parts[4] } ?: Currency.CDF
                WalletTransaction(
                    id = parts[0],
                    type = type,
                    label = parts[2],
                    amount = amount,
                    currency = currency,
                    timestampLabel = parts[5]
                )
            }
            .toList()
    }

    private fun encodeBetHistory(list: List<BetTicketRecord>): String =
        list.joinToString("\n") { ticket ->
            val picksEncoded = ticket.picksSummary.joinToString(";;") {
                it.replace("|", "/").replace(";;", ",").replace("\n", " ")
            }
            listOf(
                ticket.ticketId,
                ticket.createdAt,
                ticket.status.name,
                ticket.currency.code,
                ticket.stakeAmount.toString(),
                ticket.combinedOdds.toString(),
                ticket.potentialGain.toString(),
                picksEncoded
            ).joinToString("|")
        }

    private fun decodeBetHistory(raw: String): List<BetTicketRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 8) return@mapNotNull null
                val status = runCatching { BetTicketStatus.valueOf(parts[2]) }.getOrNull()
                    ?: return@mapNotNull null
                val currency = Currency.entries.firstOrNull { it.code == parts[3] } ?: Currency.CDF
                val stake = parts[4].toDoubleOrNull() ?: return@mapNotNull null
                val odds = parts[5].toDoubleOrNull() ?: return@mapNotNull null
                val gain = parts[6].toDoubleOrNull() ?: return@mapNotNull null
                val picks = if (parts[7].isBlank()) emptyList() else parts[7].split(";;")
                BetTicketRecord(
                    ticketId = parts[0],
                    createdAt = parts[1],
                    status = status,
                    currency = currency,
                    stakeAmount = stake,
                    combinedOdds = odds,
                    potentialGain = gain,
                    picksSummary = picks
                )
            }
            .toList()
    }
}
