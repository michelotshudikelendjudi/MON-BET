package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

enum class AppTab(@StringRes val labelRes: Int) {
    MATCHES(R.string.nav_matches),
    GAMES(R.string.nav_games),
    HISTORY(R.string.nav_history),
    WALLET(R.string.nav_wallet),
    REFERRAL(R.string.nav_referral)
}

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

enum class PinFlowMode {
    UNLOCK_APP,
    SETUP_NEW,
    DISABLE_EXISTING,
    CONFIRM_WITHDRAW,
    CONFIRM_DEPOSIT
}

@Immutable
data class PendingWithdrawal(
    val wallet: WalletMethod,
    val rawAmount: String,
    val parsedAmount: Double,
    val maskedPhone: String = ""
)

@Immutable
data class PendingDeposit(
    val wallet: WalletMethod,
    val rawAmount: String,
    val parsedAmount: Double,
    val bonusAmount: Double,
    val maskedPhone: String = ""
)

enum class SportCategory(@StringRes val labelRes: Int) {
    ALL(R.string.sport_all),
    FOOTBALL(R.string.sport_football),
    BASKETBALL(R.string.sport_basketball),
    TENNIS(R.string.sport_tennis),
    VOLLEYBALL(R.string.sport_volleyball),
    HANDBALL(R.string.sport_handball),
    RUGBY(R.string.sport_rugby),
    HOCKEY(R.string.sport_hockey),
    ESPORTS(R.string.sport_esports)
}

enum class MatchScope(@StringRes val labelRes: Int) {
    ALL(R.string.scope_all),
    NATIONAL(R.string.scope_national),
    INTERNATIONAL(R.string.scope_international)
}

enum class MatchRegion(@StringRes val labelRes: Int) {
    ALL(R.string.region_all),
    EUROPE(R.string.region_europe),
    AMERICAS(R.string.region_americas),
    ASIA_OCEANIA(R.string.region_asia_oceania),
    AFRICA(R.string.region_africa)
}

@Immutable
data class BookmakerOdds(
    val bookmakerKey: String,
    val bookmakerName: String,
    val regionTag: String,
    val odds: List<Double>,
    val isBest1: Boolean = false,
    val isBestN: Boolean = false,
    val isBest2: Boolean = false,
    val isLiveFeed: Boolean = false,
    val lastUpdateLabel: String = ""
) {
    val impliedMarginPercent: Double
        get() {
            val valid = odds.filter { it >= 1.01 }
            if (valid.isEmpty()) return 0.0
            val inverseSum = valid.sumOf { 1.0 / it }
            return ((inverseSum - 1.0) * 100.0).coerceAtLeast(0.0)
        }
}

enum class BetTicketStatus {
    PENDING,
    WON,
    LOST,
    CASHED_OUT
}

enum class BetHistoryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.history_filter_all),
    PENDING(R.string.history_filter_pending),
    WON(R.string.history_filter_won),
    LOST(R.string.history_filter_lost),
    CASHED_OUT(R.string.history_filter_cashed_out)
}

enum class GameSection(@StringRes val labelRes: Int) {
    CRASH(R.string.games_tab_crash),
    JACKPOT(R.string.games_tab_jackpot),
    VIRTUAL(R.string.games_tab_virtual)
}

enum class Currency(
    val code: String,
    @StringRes val labelRes: Int,
    val quickStakes: List<Long>,
    val quickDeposits: List<Long>,
    val minStake: Double,
    val minCashOutStake: Double,
    val minDeposit: Double,
    val maxDeposit: Double,
    val maxStake: Double,
    val maxPayout: Double,
    val defaultDemoBalance: Double,
    val jackpotCost: Double,
    val jackpotPool: Double
) {
    CDF(
        code = "CDF",
        labelRes = R.string.currency_cdf,
        quickStakes = listOf(500L, 1_000L, 5_000L, 10_000L),
        quickDeposits = listOf(1_000L, 5_000L, 10_000L, 25_000L),
        minStake = 500.0,
        minCashOutStake = 5_000.0,
        minDeposit = 1_000.0,
        maxDeposit = 5_000_000.0,
        maxStake = 500_000.0,
        maxPayout = 10_000_000.0,
        defaultDemoBalance = 50_000.0,
        jackpotCost = 500.0,
        jackpotPool = 5_000_000.0
    ),
    USD(
        code = "USD",
        labelRes = R.string.currency_usd,
        quickStakes = listOf(1L, 5L, 10L, 25L),
        quickDeposits = listOf(1L, 5L, 10L, 25L),
        minStake = 0.50,
        minCashOutStake = 2.0,
        minDeposit = 1.0,
        maxDeposit = 2_000.0,
        maxStake = 200.0,
        maxPayout = 5_000.0,
        defaultDemoBalance = 20.0,
        jackpotCost = 1.0,
        jackpotPool = 2_000.0
    )
}

enum class OutcomeOption(val index: Int, val code: String) {
    HOME(0, "1"),
    DRAW(1, "N"),
    AWAY(2, "2");

    companion object {
        fun fromIndex(index: Int): OutcomeOption =
            entries.first { it.index == index }
    }
}

@Immutable
data class MatchItem(
    val id: Int,
    val sport: SportCategory,
    val scope: MatchScope,
    @StringRes val leagueRes: Int,
    val homeTeam: String,
    val awayTeam: String,
    val homeInitials: String,
    val awayInitials: String,
    val kickoffLabel: String,
    val odds: List<Double>,
    val isMatchOfTheDay: Boolean = false,
    val isLive: Boolean = false,
    val liveScore: String? = null,
    val liveMinute: Int? = null,
    val leagueLabelOverride: String? = null,
    val previousOdds: List<Double> = odds,
    val region: MatchRegion = if (scope == MatchScope.NATIONAL) MatchRegion.AFRICA else MatchRegion.EUROPE,
    val countryLabel: String = "",
    val bookmakerOdds: List<BookmakerOdds> = emptyList(),
    val isFromLiveApi: Boolean = false,
    val hasDrawMarket: Boolean = true
) {
    // Implied bookmaker overround margin %: ((sum(1/odd)) - 1) * 100
    val impliedMarginPercent: Double
        get() {
            val inverseSum = odds.filter { it >= 1.01 }.sumOf { 1.0 / it }
            return ((inverseSum - 1.0) * 100.0).coerceAtLeast(0.0)
        }

    val resolvedBookmakerOdds: List<BookmakerOdds>
        get() = bookmakerOdds.ifEmpty { SimulatedBookmakerOddsFactory.buildFor(this) }
}

@Immutable
data class BetSelection(
    val matchId: Int,
    val sport: SportCategory,
    val outcomeIndex: Int,
    val matchLabel: String,
    val pickCode: String,
    val odd: Double,
    val matchMarginPercent: Double
)

@Immutable
data class BetTicketRecord(
    val ticketId: String,
    val createdAt: String,
    val status: BetTicketStatus,
    val currency: Currency,
    val stakeAmount: Double,
    val combinedOdds: Double,
    val potentialGain: Double,
    val picksSummary: List<String>
)

object CashOutPolicy {
    const val APP_RETENTION_RATE = 0.80
    const val USER_RECOVERY_RATE = 0.20

    fun isEligible(ticket: BetTicketRecord): Boolean =
        ticket.status == BetTicketStatus.PENDING &&
            ticket.stakeAmount >= ticket.currency.minCashOutStake

    fun userRecoveryAmount(stake: Double): Double = stake * USER_RECOVERY_RATE
    fun appRetentionAmount(stake: Double): Double = stake * APP_RETENTION_RATE
}

@Immutable
data class PendingCashOut(
    val ticketId: String,
    val stakeAmount: Double,
    val currency: Currency,
    val userRecoveryAmount: Double,
    val appRetentionAmount: Double
)

enum class DemoAuthMode(@StringRes val titleRes: Int) {
    LOGIN(R.string.modal_login_title),
    REGISTER(R.string.modal_register_title)
}

enum class WalletOperationType {
    DEPOSIT,
    WITHDRAW,
    BONUS,
    BET_SIMULATION,
    WIN_SIMULATION,
    CASH_OUT
}

@Immutable
data class WalletTransaction(
    val id: String,
    val type: WalletOperationType,
    val label: String,
    val amount: Double,
    val currency: Currency,
    val timestampLabel: String
)

@Immutable
data class DemoUserProfile(
    val isRegistered: Boolean = false,
    val countryIso: String = "CD",
    val phoneNumber: String = "",
    val usedPromoCode: String = "",
    val personalReferralCode: String = "MB-RDC26",
    val invitedCount: Int = 0
) {
    val country: CountryInfo
        get() = CountryDirectory.findByIso(countryIso)

    val formattedFullPhone: String
        get() = if (phoneNumber.isBlank()) "" else "${country.dialCode} $phoneNumber"

    val referralLink: String
        get() = "https://monbet-demo.github.io/?ref=$personalReferralCode"
}

@Immutable
data class SimulationResult(
    val selectionCount: Int,
    val combinedOdds: Double,
    val stakeAmount: Double,
    val potentialGain: Double,
    val currency: Currency
)

@Immutable
data class MonBetUiState(
    val isLoaded: Boolean = false,
    val isAgeVerified: Boolean = false,
    val isAgeDenied: Boolean = false,
    val currentTab: AppTab = AppTab.MATCHES,
    val selectedSport: SportCategory = SportCategory.ALL,
    val selectedScope: MatchScope = MatchScope.ALL,
    val selectedRegion: MatchRegion = MatchRegion.ALL,
    val searchQuery: String = "",
    val comparisonMatchId: Int? = null,
    val liveOnly: Boolean = false,
    val favoritesOnly: Boolean = false,
    val favoriteMatchIds: Set<Int> = emptySet(),
    val selectedCurrency: Currency = Currency.CDF,
    val selectedCountryIso: String = "CD",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hideBalances: Boolean = false,
    val confirmWithdrawals: Boolean = true,
    val hasPinEnabled: Boolean = false,
    val isAppLocked: Boolean = false,
    val pinFlowMode: PinFlowMode? = null,
    val pinLockedOutSeconds: Int = 0,
    val pinRemainingAttempts: Int = 5,
    val isSettingsOpen: Boolean = false,
    val pendingWithdrawal: PendingWithdrawal? = null,
    val pendingDeposit: PendingDeposit? = null,
    val pendingCashOut: PendingCashOut? = null,
    val walletFormResetCount: Int = 0,
    val hasLocalAccountPassword: Boolean = false,
    val isCloudAccountSynced: Boolean = false,
    val cloudUserEmail: String = "",
    val cloudUserDisplayName: String = "",
    val cloudSyncError: String? = null,
    val isAuthSubmitting: Boolean = false,
    val authLockedOutSeconds: Int = 0,
    val authRemainingAttempts: Int = 5,
    val dailyLimitCdf: Double = 0.0,
    val dailyLimitUsd: Double = 0.0,
    val dailyStakedCdf: Double = 0.0,
    val dailyStakedUsd: Double = 0.0,
    val matches: List<MatchItem> = MatchFixtures.allMatches,
    val lastUpdatedLabel: String = "--:--",
    val selections: List<BetSelection> = emptyList(),
    val stakeInput: String = "",
    val isSlipSheetOpen: Boolean = false,
    val authModalMode: DemoAuthMode? = null,
    val isCountryPickerOpen: Boolean = false,
    val countryPickerForAuth: Boolean = false,
    val userProfile: DemoUserProfile = DemoUserProfile(),
    val balanceCdf: Double = Currency.CDF.defaultDemoBalance,
    val balanceUsd: Double = Currency.USD.defaultDemoBalance,
    val bonusBalanceCdf: Double = 0.0,
    val bonusBalanceUsd: Double = 0.0,
    val transactions: List<WalletTransaction> = emptyList(),
    val betHistory: List<BetTicketRecord> = emptyList(),
    val historyFilter: BetHistoryFilter = BetHistoryFilter.ALL,
    val simulationResult: SimulationResult? = null,
    val worldOddsStatus: com.example.data.WorldOddsStatus = com.example.data.WorldOddsStatus.NotConfigured,
    @StringRes val feedbackMessageRes: Int? = null,
    val feedbackArg: String? = null,
    val feedbackMessageText: String? = null
) {
    val selectedCountry: CountryInfo
        get() = CountryDirectory.findByIso(selectedCountryIso)

    val activeBalance: Double
        get() = if (selectedCurrency == Currency.CDF) balanceCdf else balanceUsd

    val activeBonusBalance: Double
        get() = if (selectedCurrency == Currency.CDF) bonusBalanceCdf else bonusBalanceUsd

    val activeDailyLimit: Double
        get() = if (selectedCurrency == Currency.CDF) dailyLimitCdf else dailyLimitUsd

    val activeDailyStaked: Double
        get() = if (selectedCurrency == Currency.CDF) dailyStakedCdf else dailyStakedUsd

    val matchesOfTheDay: List<MatchItem>
        get() = matches.filter { it.isMatchOfTheDay }

    val comparisonMatch: MatchItem?
        get() = comparisonMatchId?.let { id -> matches.firstOrNull { it.id == id } }

    val filteredMatches: List<MatchItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return matches.filter { match ->
                val sportOk = selectedSport == SportCategory.ALL || match.sport == selectedSport
                val scopeOk = selectedScope == MatchScope.ALL || match.scope == selectedScope
                val regionOk = selectedRegion == MatchRegion.ALL || match.region == selectedRegion
                val liveOk = !liveOnly || match.isLive
                val favOk = !favoritesOnly || match.id in favoriteMatchIds
                val searchOk = q.isEmpty() ||
                    match.homeTeam.lowercase().contains(q) ||
                    match.awayTeam.lowercase().contains(q) ||
                    match.countryLabel.lowercase().contains(q) ||
                    (match.leagueLabelOverride?.lowercase()?.contains(q) == true)
                sportOk && scopeOk && regionOk && liveOk && favOk && searchOk
            }
        }

    val filteredHistory: List<BetTicketRecord>
        get() = when (historyFilter) {
            BetHistoryFilter.ALL -> betHistory
            BetHistoryFilter.PENDING -> betHistory.filter { it.status == BetTicketStatus.PENDING }
            BetHistoryFilter.WON -> betHistory.filter { it.status == BetTicketStatus.WON }
            BetHistoryFilter.LOST -> betHistory.filter { it.status == BetTicketStatus.LOST }
            BetHistoryFilter.CASHED_OUT -> betHistory.filter { it.status == BetTicketStatus.CASHED_OUT }
        }

    val combinedOdds: Double
        get() = if (selections.isEmpty()) 0.0 else selections.fold(1.0) { acc, item -> acc * item.odd }

    val averageMarginPercent: Double
        get() = if (selections.isEmpty()) 0.0 else selections.map { it.matchMarginPercent }.average()

    val parsedStake: Double?
        get() {
            val normalized = stakeInput
                .trim()
                .replace(" ", "")
                .replace(',', '.')
            return normalized.toDoubleOrNull()
        }

    val potentialGain: Double?
        get() {
            val stake = parsedStake ?: return null
            if (selections.isEmpty() || stake <= 0.0) return null
            return stake * combinedOdds
        }

    val isPayoutOverCap: Boolean
        get() = (potentialGain ?: 0.0) > selectedCurrency.maxPayout

    val isStakeOverCap: Boolean
        get() = (parsedStake ?: 0.0) > selectedCurrency.maxStake

    val isStakeBelowMin: Boolean
        get() {
            val stake = parsedStake ?: return false
            return stake > 0.0 && stake < selectedCurrency.minStake
        }
}

object PromoCodeHelper {
    const val REFERRAL_BONUS_RATE = 0.10

    fun extractPromoCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        val refMatch = Regex("[?&](?:ref|code|promo)=([A-Za-z0-9_-]{3,20})", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (refMatch != null) {
            return refMatch.groupValues[1].uppercase()
        }
        return trimmed
            .uppercase()
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .take(18)
    }

    fun generatePersonalCode(countryIso: String, phoneDigits: String): String {
        val suffix = phoneDigits.filter { it.isDigit() }.takeLast(4).ifEmpty { "2026" }
        return "MB-${countryIso.uppercase()}$suffix"
    }
}

object MatchFixtures {
    val allMatches: List<MatchItem>
        get() = WorldMatchFixtures.allMatches

    val jackpotFixtures: List<MatchItem>
        get() = listOf(
            allMatches[0],
            allMatches[1],
            allMatches[11],
            allMatches[12],
            allMatches[19],
            allMatches[27]
        )
}
