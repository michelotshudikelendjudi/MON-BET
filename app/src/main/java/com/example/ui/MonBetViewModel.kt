package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.MonBetPreferences
import com.example.data.PinSecurityHelper
import com.example.data.SupabaseAuthAndSyncService
import com.example.data.SupabaseAuthResult
import com.example.data.SupabaseConnectionState
import com.example.data.SupabaseService
import com.example.data.SupabaseSession
import com.example.data.WorldOddsApiService
import com.example.data.WorldOddsStatus
import com.example.model.AppTab
import com.example.model.BetHistoryFilter
import com.example.model.BetSelection
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
import com.example.model.CashOutPolicy
import com.example.model.CountryDirectory
import com.example.model.CountryInfo
import com.example.model.Currency
import com.example.model.DemoAuthMode
import com.example.model.DemoUserProfile
import com.example.model.MatchFixtures
import com.example.model.MatchItem
import com.example.model.MatchRegion
import com.example.model.MatchScope
import com.example.model.MonBetUiState
import com.example.model.OutcomeOption
import com.example.model.PendingCashOut
import com.example.model.PendingDeposit
import com.example.model.PendingWithdrawal
import com.example.model.PinFlowMode
import com.example.model.PromoCodeHelper
import com.example.model.SimulationResult
import com.example.model.SportCategory
import com.example.model.ThemeMode
import com.example.model.WalletMethod
import com.example.model.WalletOperationType
import com.example.model.WalletTransaction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

class MonBetViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = MonBetPreferences(application.applicationContext)
    private val supabaseService = SupabaseService()
    private val supabaseAuthService = SupabaseAuthAndSyncService()
    private val worldOddsService = WorldOddsApiService()

    // Kept strictly private inside ViewModel — never exposed in UI state
    private var storedPinSalt: String = ""
    private var storedPinHash: String = ""
    private var storedPasswordHash: String = ""
    private var activeSupabaseSession: SupabaseSession? = null
    private val syncedTxIds = mutableSetOf<String>()
    private val syncedTicketStates = mutableMapOf<String, String>()
    private var pinAttemptsUsed: Int = 0
    private var authAttemptsUsed: Int = 0
    private var lockoutJob: Job? = null
    private var authLockoutJob: Job? = null
    private var lastTxTimestampMs: Long = 0L

    private val _uiState = MutableStateFlow(
        MonBetUiState(
            lastUpdatedLabel = currentClockWithSeconds(),
            supabaseStatus = if (supabaseService.isConfigured) {
                SupabaseConnectionState.Checking
            } else {
                SupabaseConnectionState.NotConfigured
            },
            worldOddsStatus = if (worldOddsService.isConfigured) {
                WorldOddsStatus.Loading
            } else {
                WorldOddsStatus.NotConfigured
            }
        )
    )
    val uiState: StateFlow<MonBetUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = preferences.dataFlow.first()
            storedPinSalt = saved.pinSalt
            storedPinHash = saved.pinHash
            storedPasswordHash = saved.accountPasswordHash
            val hasPin = storedPinSalt.isNotBlank() && storedPinHash.isNotBlank()

            _uiState.update { state ->
                state.copy(
                    isLoaded = true,
                    isAgeVerified = saved.isAgeVerified,
                    selectedCountryIso = saved.selectedCountryIso,
                    selectedCurrency = saved.selectedCurrency,
                    themeMode = saved.themeMode,
                    hideBalances = saved.hideBalances,
                    confirmWithdrawals = saved.confirmWithdrawals,
                    hasPinEnabled = hasPin,
                    hasLocalAccountPassword = storedPasswordHash.isNotBlank(),
                    isAppLocked = hasPin && saved.isAgeVerified,
                    pinFlowMode = if (hasPin && saved.isAgeVerified) PinFlowMode.UNLOCK_APP else null,
                    favoriteMatchIds = saved.favoriteMatchIds,
                    dailyLimitCdf = saved.dailyLimitCdf,
                    dailyLimitUsd = saved.dailyLimitUsd,
                    dailyStakedCdf = saved.dailyStakedCdf,
                    dailyStakedUsd = saved.dailyStakedUsd,
                    userProfile = saved.profile,
                    balanceCdf = saved.balanceCdf,
                    balanceUsd = saved.balanceUsd,
                    bonusBalanceCdf = saved.bonusBalanceCdf,
                    bonusBalanceUsd = saved.bonusBalanceUsd,
                    transactions = saved.transactions,
                    betHistory = saved.betHistory
                )
            }
            if (saved.sbRefreshToken.isNotBlank() && supabaseAuthService.isConfigured) {
                val restored = supabaseAuthService.refreshSession(saved.sbRefreshToken)
                if (restored != null) {
                    activeSupabaseSession = restored
                    preferences.saveSupabaseSession(
                        restored.accessToken,
                        restored.refreshToken,
                        restored.userId
                    )
                    applyCloudSnapshot(restored)
                } else {
                    preferences.clearSupabaseSession()
                }
            }
            if (worldOddsService.isConfigured) {
                refreshWorldOdds(silent = true)
            } else if (supabaseService.isConfigured) {
                checkSupabaseConnection(silent = true)
            }
        }
    }

    private suspend fun applyCloudSnapshot(session: SupabaseSession) {
        val snapshot = supabaseAuthService.fetchUserSnapshot(session) ?: return
        snapshot.transactions?.forEach { syncedTxIds.add(it.id) }
        snapshot.tickets?.forEach { syncedTicketStates[it.ticketId] = it.status.name }

        _uiState.update { state ->
            val nextProfile = snapshot.profile ?: state.userProfile
            val nextBalCdf = snapshot.balanceCdf ?: state.balanceCdf
            val nextBalUsd = snapshot.balanceUsd ?: state.balanceUsd
            val nextBonCdf = snapshot.bonusBalanceCdf ?: state.bonusBalanceCdf
            val nextBonUsd = snapshot.bonusBalanceUsd ?: state.bonusBalanceUsd
            val nextTxs = snapshot.transactions?.takeIf { it.isNotEmpty() } ?: state.transactions
            val nextTickets = snapshot.tickets?.takeIf { it.isNotEmpty() } ?: state.betHistory

            viewModelScope.launch {
                preferences.saveProfile(nextProfile)
                preferences.saveBalancesAndLogs(nextBalCdf, nextBalUsd, nextBonCdf, nextBonUsd, nextTxs, nextTickets)
            }

            state.copy(
                selectedCountryIso = nextProfile.countryIso,
                userProfile = nextProfile,
                isCloudAccountSynced = true,
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                bonusBalanceCdf = nextBonCdf,
                bonusBalanceUsd = nextBonUsd,
                transactions = nextTxs,
                betHistory = nextTickets
            )
        }
    }

    fun refreshWorldOdds(silent: Boolean = false) {
        if (!worldOddsService.isConfigured) {
            _uiState.update { it.copy(worldOddsStatus = WorldOddsStatus.NotConfigured) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(worldOddsStatus = WorldOddsStatus.Loading) }
            val (status, fetched) = worldOddsService.fetchUpcomingWorldOdds()
            _uiState.update { state ->
                if (fetched != null && fetched.isNotEmpty()) {
                    val prevById = state.matches.associateBy { it.id }
                    val updatedMatches = fetched.map { incoming ->
                        val prev = prevById[incoming.id]
                        incoming.copy(previousOdds = prev?.odds ?: incoming.odds)
                    }
                    val (syncedSelections, slipChanged) = syncSelectionsWithMatches(state.selections, updatedMatches)
                    state.copy(
                        worldOddsStatus = status,
                        matches = updatedMatches,
                        selections = syncedSelections,
                        lastUpdatedLabel = currentClockWithSeconds(),
                        feedbackMessageRes = when {
                            slipChanged -> R.string.odds_slip_updated_toast
                            !silent -> R.string.odds_api_synced_toast
                            else -> state.feedbackMessageRes
                        },
                        feedbackArg = when {
                            slipChanged -> null
                            !silent -> updatedMatches.size.toString()
                            else -> state.feedbackArg
                        }
                    )
                } else {
                    state.copy(worldOddsStatus = status)
                }
            }
        }
    }

    fun checkSupabaseConnection(silent: Boolean = false) {
        if (!supabaseService.isConfigured) {
            _uiState.update {
                it.copy(supabaseStatus = SupabaseConnectionState.NotConfigured)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(supabaseStatus = SupabaseConnectionState.Checking) }
            val (status, fetchedMatches) = supabaseService.testAndFetchMatches()
            _uiState.update { state ->
                if (fetchedMatches != null && fetchedMatches.isNotEmpty()) {
                    val prevById = state.matches.associateBy { it.id }
                    val updatedMatches = fetchedMatches.map { incoming ->
                        val prev = prevById[incoming.id]
                        incoming.copy(previousOdds = prev?.odds ?: incoming.odds)
                    }
                    val (syncedSelections, slipChanged) = syncSelectionsWithMatches(state.selections, updatedMatches)
                    state.copy(
                        supabaseStatus = status,
                        matches = updatedMatches,
                        selections = syncedSelections,
                        lastUpdatedLabel = currentClockWithSeconds(),
                        feedbackMessageRes = when {
                            slipChanged -> R.string.odds_slip_updated_toast
                            !silent -> R.string.supabase_synced_toast
                            else -> state.feedbackMessageRes
                        },
                        feedbackArg = if (slipChanged || !silent) null else state.feedbackArg
                    )
                } else {
                    state.copy(supabaseStatus = status)
                }
            }
        }
    }

    fun confirmAgeOver18() {
        val lockAfterAge = _uiState.value.hasPinEnabled
        _uiState.update {
            it.copy(
                isAgeVerified = true,
                isAgeDenied = false,
                isAppLocked = lockAfterAge,
                pinFlowMode = if (lockAfterAge) PinFlowMode.UNLOCK_APP else null
            )
        }
        viewModelScope.launch { preferences.saveAgeVerified(true) }
    }

    fun denyAgeUnder18() {
        _uiState.update { it.copy(isAgeVerified = false, isAgeDenied = true) }
    }

    fun retryAgeVerification() {
        _uiState.update { it.copy(isAgeDenied = false) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectSport(sport: SportCategory) {
        _uiState.update { it.copy(selectedSport = sport) }
    }

    fun selectScope(scope: MatchScope) {
        _uiState.update { it.copy(selectedScope = scope) }
    }

    fun selectRegion(region: MatchRegion) {
        _uiState.update { it.copy(selectedRegion = region) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query.take(60)) }
    }

    fun openOddsComparison(matchId: Int) {
        _uiState.update { it.copy(comparisonMatchId = matchId) }
    }

    fun closeOddsComparison() {
        _uiState.update { it.copy(comparisonMatchId = null) }
    }

    fun toggleLiveOnly() {
        _uiState.update { it.copy(liveOnly = !it.liveOnly) }
    }

    fun toggleFavoritesOnly() {
        _uiState.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun toggleFavoriteMatch(matchId: Int) {
        val current = _uiState.value.favoriteMatchIds
        val updated = if (matchId in current) current - matchId else current + matchId
        _uiState.update { it.copy(favoriteMatchIds = updated) }
        viewModelScope.launch { preferences.saveFavorites(updated) }
    }

    fun setHistoryFilter(filter: BetHistoryFilter) {
        _uiState.update { it.copy(historyFilter = filter) }
    }

    // --- Settings, Appearance & Security ---

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { preferences.saveThemeMode(mode) }
    }

    fun toggleHideBalances() {
        val next = !_uiState.value.hideBalances
        _uiState.update { it.copy(hideBalances = next) }
        viewModelScope.launch { preferences.saveHideBalances(next) }
    }

    fun setConfirmWithdrawals(enabled: Boolean) {
        _uiState.update { it.copy(confirmWithdrawals = enabled) }
        viewModelScope.launch { preferences.saveConfirmWithdrawals(enabled) }
    }

    fun setDailyLimit(currency: Currency, limit: Double) {
        val safeLimit = limit.coerceAtLeast(0.0)
        val nextCdf = if (currency == Currency.CDF) safeLimit else _uiState.value.dailyLimitCdf
        val nextUsd = if (currency == Currency.USD) safeLimit else _uiState.value.dailyLimitUsd
        _uiState.update { it.copy(dailyLimitCdf = nextCdf, dailyLimitUsd = nextUsd) }
        viewModelScope.launch { preferences.saveDailyLimits(nextCdf, nextUsd) }
    }

    fun startPinFlow(mode: PinFlowMode) {
        _uiState.update {
            it.copy(
                pinFlowMode = mode,
                isSettingsOpen = false
            )
        }
    }

    fun cancelPinFlow() {
        val mode = _uiState.value.pinFlowMode
        if (mode == PinFlowMode.UNLOCK_APP) return
        _uiState.update {
            it.copy(
                pinFlowMode = null,
                pendingWithdrawal = if (mode == PinFlowMode.CONFIRM_WITHDRAW) null else it.pendingWithdrawal,
                pendingDeposit = if (mode == PinFlowMode.CONFIRM_DEPOSIT) null else it.pendingDeposit
            )
        }
    }

    fun lockAppNow() {
        if (!_uiState.value.hasPinEnabled) return
        _uiState.update {
            it.copy(
                isSettingsOpen = false,
                isAppLocked = true,
                pinFlowMode = PinFlowMode.UNLOCK_APP
            )
        }
    }

    fun submitPin(pin: String): Boolean {
        val state = _uiState.value
        val mode = state.pinFlowMode ?: return false
        if (state.pinLockedOutSeconds > 0 && mode != PinFlowMode.SETUP_NEW) return false

        if (mode == PinFlowMode.SETUP_NEW) {
            val (salt, hash) = PinSecurityHelper.hashPin(pin)
            storedPinSalt = salt
            storedPinHash = hash
            pinAttemptsUsed = 0
            lockoutJob?.cancel()
            _uiState.update {
                it.copy(
                    hasPinEnabled = true,
                    isAppLocked = false,
                    pinFlowMode = null,
                    pinRemainingAttempts = MAX_PIN_ATTEMPTS,
                    pinLockedOutSeconds = 0,
                    feedbackMessageRes = R.string.pin_saved_toast,
                    feedbackArg = null
                )
            }
            viewModelScope.launch { preferences.savePinCredentials(salt, hash) }
            return true
        }

        val isValid = PinSecurityHelper.verifyPin(pin, storedPinSalt, storedPinHash)
        if (!isValid) {
            pinAttemptsUsed += 1
            if (pinAttemptsUsed >= MAX_PIN_ATTEMPTS) {
                startPinLockout()
            } else {
                val remaining = (MAX_PIN_ATTEMPTS - pinAttemptsUsed).coerceAtLeast(0)
                _uiState.update { it.copy(pinRemainingAttempts = remaining) }
            }
            return false
        }

        pinAttemptsUsed = 0
        lockoutJob?.cancel()
        when (mode) {
            PinFlowMode.UNLOCK_APP -> {
                _uiState.update {
                    it.copy(
                        isAppLocked = false,
                        pinFlowMode = null,
                        pinRemainingAttempts = MAX_PIN_ATTEMPTS,
                        pinLockedOutSeconds = 0
                    )
                }
            }
            PinFlowMode.DISABLE_EXISTING -> {
                storedPinSalt = ""
                storedPinHash = ""
                _uiState.update {
                    it.copy(
                        hasPinEnabled = false,
                        isAppLocked = false,
                        pinFlowMode = null,
                        pinRemainingAttempts = MAX_PIN_ATTEMPTS,
                        pinLockedOutSeconds = 0,
                        feedbackMessageRes = R.string.pin_disabled_toast,
                        feedbackArg = null
                    )
                }
                viewModelScope.launch { preferences.savePinCredentials("", "") }
            }
            PinFlowMode.CONFIRM_WITHDRAW -> {
                val pending = state.pendingWithdrawal
                _uiState.update {
                    it.copy(
                        pinFlowMode = null,
                        pendingWithdrawal = null,
                        pinRemainingAttempts = MAX_PIN_ATTEMPTS,
                        pinLockedOutSeconds = 0
                    )
                }
                if (pending != null) {
                    executeWithdraw(pending.wallet, pending.parsedAmount, pending.maskedPhone)
                }
            }
            PinFlowMode.CONFIRM_DEPOSIT -> {
                val pending = state.pendingDeposit
                _uiState.update {
                    it.copy(
                        pinFlowMode = null,
                        pendingDeposit = null,
                        pinRemainingAttempts = MAX_PIN_ATTEMPTS,
                        pinLockedOutSeconds = 0
                    )
                }
                if (pending != null) {
                    executeDeposit(pending)
                }
            }
            PinFlowMode.SETUP_NEW -> Unit
        }
        return true
    }

    private fun startPinLockout() {
        lockoutJob?.cancel()
        _uiState.update {
            it.copy(
                pinRemainingAttempts = 0,
                pinLockedOutSeconds = PIN_LOCKOUT_SECONDS
            )
        }
        lockoutJob = viewModelScope.launch {
            var remaining = PIN_LOCKOUT_SECONDS
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _uiState.update { it.copy(pinLockedOutSeconds = remaining) }
            }
            pinAttemptsUsed = 0
            _uiState.update { it.copy(pinRemainingAttempts = MAX_PIN_ATTEMPTS) }
        }
    }

    fun resetDemoSimulation() {
        val cdfDefault = Currency.CDF.defaultDemoBalance
        val usdDefault = Currency.USD.defaultDemoBalance
        _uiState.update {
            it.copy(
                balanceCdf = cdfDefault,
                balanceUsd = usdDefault,
                bonusBalanceCdf = 0.0,
                bonusBalanceUsd = 0.0,
                dailyStakedCdf = 0.0,
                dailyStakedUsd = 0.0,
                transactions = emptyList(),
                betHistory = emptyList(),
                selections = emptyList(),
                stakeInput = "",
                isSettingsOpen = false,
                feedbackMessageRes = R.string.settings_reset_done_toast,
                feedbackArg = null
            )
        }
        viewModelScope.launch {
            preferences.saveBalancesAndLogs(cdfDefault, usdDefault, 0.0, 0.0, emptyList(), emptyList())
            preferences.saveDailyStaked(0.0, 0.0)
        }
    }

    // --- Odds Refresh & Slip Sync (Defect 1 fix) ---

    fun refreshMatchesAndOdds() {
        if (worldOddsService.isConfigured) {
            refreshWorldOdds(silent = false)
            return
        }
        if (supabaseService.isConfigured) {
            checkSupabaseConnection(silent = false)
            return
        }
        val refreshed = _uiState.value.matches.map { match ->
            val adjustedOdds = match.odds.mapIndexed { idx, odd ->
                if (idx == 1 && (!match.hasDrawMarket || odd < 1.01)) {
                    0.0
                } else {
                    val delta = if (match.isLive) {
                        Random.nextDouble(-0.08, 0.08)
                    } else {
                        Random.nextDouble(-0.04, 0.04)
                    }
                    val clamped = (odd + delta).coerceIn(1.20, 19.50)
                    (clamped * 100.0).roundToInt() / 100.0
                }
            }
            val nextMinute = match.liveMinute?.let { (it + 1).coerceAtMost(90) }
            match.copy(
                previousOdds = match.odds,
                odds = adjustedOdds,
                liveMinute = nextMinute
            )
        }
        _uiState.update { state ->
            val (syncedSelections, slipChanged) = syncSelectionsWithMatches(state.selections, refreshed)
            state.copy(
                matches = refreshed,
                selections = syncedSelections,
                lastUpdatedLabel = currentClockWithSeconds(),
                feedbackMessageRes = if (slipChanged) {
                    R.string.odds_slip_updated_toast
                } else {
                    R.string.odds_refreshed_toast
                },
                feedbackArg = null
            )
        }
    }

    private fun syncSelectionsWithMatches(
        selections: List<BetSelection>,
        matches: List<MatchItem>
    ): Pair<List<BetSelection>, Boolean> {
        if (selections.isEmpty()) return selections to false
        val byId = matches.associateBy { it.id }
        var changed = false
        val synced = selections.map { sel ->
            val updatedMatch = byId[sel.matchId] ?: return@map sel
            val newOdd = updatedMatch.odds.getOrNull(sel.outcomeIndex) ?: return@map sel
            if (newOdd != sel.odd) {
                changed = true
                sel.copy(odd = newOdd, matchMarginPercent = updatedMatch.impliedMarginPercent)
            } else {
                sel
            }
        }
        return synced to changed
    }

    fun selectCurrency(currency: Currency) {
        _uiState.update { it.copy(selectedCurrency = currency, feedbackMessageRes = null, feedbackArg = null) }
        viewModelScope.launch { preferences.saveCurrency(currency) }
    }

    fun openCountryPicker(forAuth: Boolean) {
        _uiState.update { it.copy(isCountryPickerOpen = true, countryPickerForAuth = forAuth) }
    }

    fun closeCountryPicker() {
        _uiState.update { it.copy(isCountryPickerOpen = false) }
    }

    fun selectCountry(country: CountryInfo) {
        _uiState.update { state ->
            val updatedProfile = if (state.userProfile.isRegistered) {
                state.userProfile.copy(countryIso = country.iso)
            } else {
                state.userProfile
            }
            state.copy(
                selectedCountryIso = country.iso,
                userProfile = updatedProfile,
                isCountryPickerOpen = false
            )
        }
        viewModelScope.launch {
            preferences.saveCountry(country.iso)
            val profile = _uiState.value.userProfile
            if (profile.isRegistered) {
                preferences.saveProfile(profile)
            }
        }
    }

    fun toggleOdd(match: MatchItem, outcomeIndex: Int) {
        val oddValue = match.odds.getOrNull(outcomeIndex) ?: return
        if (oddValue < 1.01) return
        selectOddWithCustomPrice(match, outcomeIndex, oddValue)
    }

    fun selectOddWithCustomPrice(match: MatchItem, outcomeIndex: Int, oddValue: Double) {
        if (oddValue < 1.01) return
        val option = OutcomeOption.fromIndex(outcomeIndex)

        _uiState.update { state ->
            val current = state.selections.toMutableList()
            val existingIndex = current.indexOfFirst { it.matchId == match.id }

            if (existingIndex >= 0) {
                if (current[existingIndex].outcomeIndex == outcomeIndex && current[existingIndex].odd == oddValue) {
                    current.removeAt(existingIndex)
                } else {
                    current[existingIndex] = BetSelection(
                        matchId = match.id,
                        sport = match.sport,
                        outcomeIndex = outcomeIndex,
                        matchLabel = "${match.homeTeam} - ${match.awayTeam}",
                        pickCode = option.code,
                        odd = oddValue,
                        matchMarginPercent = match.impliedMarginPercent
                    )
                }
            } else {
                current.add(
                    BetSelection(
                        matchId = match.id,
                        sport = match.sport,
                        outcomeIndex = outcomeIndex,
                        matchLabel = "${match.homeTeam} - ${match.awayTeam}",
                        pickCode = option.code,
                        odd = oddValue,
                        matchMarginPercent = match.impliedMarginPercent
                    )
                )
            }
            state.copy(selections = current, feedbackMessageRes = null, feedbackArg = null)
        }
    }

    fun removeSelection(matchId: Int) {
        _uiState.update { state ->
            state.copy(
                selections = state.selections.filterNot { it.matchId == matchId },
                feedbackMessageRes = null,
                feedbackArg = null
            )
        }
    }

    fun clearSelections() {
        _uiState.update {
            it.copy(selections = emptyList(), stakeInput = "", feedbackMessageRes = null, feedbackArg = null)
        }
    }

    fun updateStakeInput(raw: String) {
        val sanitized = sanitizeDecimal(raw)
        _uiState.update { it.copy(stakeInput = sanitized, feedbackMessageRes = null, feedbackArg = null) }
    }

    fun applyQuickStake(amount: Long) {
        _uiState.update { it.copy(stakeInput = amount.toString(), feedbackMessageRes = null, feedbackArg = null) }
    }

    fun setSlipSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isSlipSheetOpen = open, feedbackMessageRes = null, feedbackArg = null) }
    }

    fun openAuthModal(mode: DemoAuthMode) {
        _uiState.update { it.copy(authModalMode = mode) }
    }

    fun closeAuthModal() {
        _uiState.update { it.copy(authModalMode = null) }
    }

    fun completeDemoAuth(
        mode: DemoAuthMode,
        countryIso: String,
        rawPhone: String,
        passwordChars: CharArray,
        rawPromoOrLink: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        val cleanDigits = rawPhone.filter { it.isDigit() }
        val state = _uiState.value
        val dialCode = CountryDirectory.findByIso(countryIso).dialCode

        if (mode == DemoAuthMode.LOGIN && state.authLockedOutSeconds > 0) {
            passwordChars.fill('\u0000')
            onError(getApplication<Application>().getString(R.string.auth_error_login_locked, state.authLockedOutSeconds.toString()))
            return
        }

        // Real Supabase Auth path when SUPABASE_ANON_KEY is configured in Secrets
        if (supabaseAuthService.isConfigured) {
            viewModelScope.launch {
                _uiState.update { it.copy(isAuthSubmitting = true) }
                val authResult = if (mode == DemoAuthMode.REGISTER) {
                    supabaseAuthService.signUp(dialCode, cleanDigits, passwordChars)
                } else {
                    supabaseAuthService.signIn(dialCode, cleanDigits, passwordChars)
                }

                when (authResult) {
                    is SupabaseAuthResult.Success -> {
                        val session = authResult.session
                        activeSupabaseSession = session
                        authAttemptsUsed = 0
                        authLockoutJob?.cancel()
                        preferences.saveSupabaseSession(
                            session.accessToken,
                            session.refreshToken,
                            session.userId
                        )

                        if (mode == DemoAuthMode.REGISTER) {
                            val extractedPromo = PromoCodeHelper.extractPromoCode(rawPromoOrLink)
                            val personalCode = PromoCodeHelper.generatePersonalCode(countryIso, cleanDigits)
                            val current = _uiState.value
                            val newProfile = DemoUserProfile(
                                isRegistered = true,
                                countryIso = countryIso,
                                phoneNumber = cleanDigits,
                                usedPromoCode = extractedPromo.ifEmpty { current.userProfile.usedPromoCode },
                                personalReferralCode = personalCode,
                                invitedCount = current.userProfile.invitedCount
                            )
                            supabaseAuthService.upsertProfile(
                                session, newProfile,
                                current.balanceCdf, current.balanceUsd,
                                current.bonusBalanceCdf, current.bonusBalanceUsd
                            )
                            preferences.saveProfile(newProfile)
                            _uiState.update {
                                it.copy(
                                    selectedCountryIso = countryIso,
                                    userProfile = newProfile,
                                    isCloudAccountSynced = true,
                                    isAuthSubmitting = false,
                                    authModalMode = null,
                                    authRemainingAttempts = MAX_AUTH_ATTEMPTS,
                                    authLockedOutSeconds = 0,
                                    feedbackMessageRes = R.string.supabase_auth_register_ok,
                                    feedbackArg = null
                                )
                            }
                        } else {
                            applyCloudSnapshot(session)
                            _uiState.update {
                                it.copy(
                                    selectedCountryIso = countryIso,
                                    userProfile = it.userProfile.copy(
                                        isRegistered = true,
                                        countryIso = countryIso,
                                        phoneNumber = cleanDigits.ifBlank { it.userProfile.phoneNumber }
                                    ),
                                    isCloudAccountSynced = true,
                                    isAuthSubmitting = false,
                                    authModalMode = null,
                                    authRemainingAttempts = MAX_AUTH_ATTEMPTS,
                                    authLockedOutSeconds = 0,
                                    feedbackMessageRes = R.string.supabase_auth_login_ok,
                                    feedbackArg = null
                                )
                            }
                        }
                        onSuccess()
                    }
                    is SupabaseAuthResult.EmailConfirmationNeeded -> {
                        _uiState.update { it.copy(isAuthSubmitting = false) }
                        onError(authResult.message)
                    }
                    is SupabaseAuthResult.Error -> {
                        if (mode == DemoAuthMode.LOGIN) {
                            authAttemptsUsed += 1
                            if (authAttemptsUsed >= MAX_AUTH_ATTEMPTS) {
                                startAuthLockout()
                            } else {
                                val remaining = (MAX_AUTH_ATTEMPTS - authAttemptsUsed).coerceAtLeast(1)
                                _uiState.update { it.copy(authRemainingAttempts = remaining) }
                            }
                        }
                        _uiState.update { it.copy(isAuthSubmitting = false) }
                        onError(authResult.message)
                    }
                }
            }
            return
        }

        // Local salted-PBKDF2 fallback when SUPABASE_ANON_KEY is not configured yet
        if (mode == DemoAuthMode.LOGIN) {
            if (storedPasswordHash.isBlank() || state.userProfile.phoneNumber.isBlank()) {
                passwordChars.fill('\u0000')
                onError(getApplication<Application>().getString(R.string.auth_error_login_no_account))
                return
            }
            val phoneMatch = state.userProfile.phoneNumber == cleanDigits &&
                state.userProfile.countryIso == countryIso
            val passwordMatch = PinSecurityHelper.verifyPassword(passwordChars, storedPasswordHash)
            if (!phoneMatch || !passwordMatch) {
                authAttemptsUsed += 1
                if (authAttemptsUsed >= MAX_AUTH_ATTEMPTS) {
                    startAuthLockout()
                    onError(getApplication<Application>().getString(R.string.auth_error_login_locked, AUTH_LOCKOUT_SECONDS.toString()))
                } else {
                    val remaining = (MAX_AUTH_ATTEMPTS - authAttemptsUsed).coerceAtLeast(1)
                    _uiState.update { it.copy(authRemainingAttempts = remaining) }
                    onError(getApplication<Application>().getString(R.string.auth_error_login_invalid, remaining.toString()))
                }
                return
            }
            authAttemptsUsed = 0
            authLockoutJob?.cancel()
            val updatedProfile = state.userProfile.copy(isRegistered = true)
            _uiState.update {
                it.copy(
                    selectedCountryIso = countryIso,
                    userProfile = updatedProfile,
                    authModalMode = null,
                    authRemainingAttempts = MAX_AUTH_ATTEMPTS,
                    authLockedOutSeconds = 0,
                    feedbackMessageRes = R.string.auth_login_success,
                    feedbackArg = null
                )
            }
            viewModelScope.launch { preferences.saveProfile(updatedProfile) }
            onSuccess()
            return
        }

        val encodedHash = PinSecurityHelper.hashPassword(passwordChars)
        storedPasswordHash = encodedHash
        authAttemptsUsed = 0
        authLockoutJob?.cancel()

        val extractedPromo = PromoCodeHelper.extractPromoCode(rawPromoOrLink)
        val personalCode = PromoCodeHelper.generatePersonalCode(countryIso, cleanDigits)
        val current = state.userProfile

        val newProfile = DemoUserProfile(
            isRegistered = true,
            countryIso = countryIso,
            phoneNumber = cleanDigits,
            usedPromoCode = extractedPromo.ifEmpty { current.usedPromoCode },
            personalReferralCode = personalCode,
            invitedCount = current.invitedCount
        )

        _uiState.update {
            it.copy(
                selectedCountryIso = countryIso,
                userProfile = newProfile,
                hasLocalAccountPassword = true,
                authModalMode = null,
                authRemainingAttempts = MAX_AUTH_ATTEMPTS,
                authLockedOutSeconds = 0,
                feedbackMessageRes = R.string.auth_register_success,
                feedbackArg = null
            )
        }
        viewModelScope.launch {
            preferences.saveAccountPasswordHash(encodedHash)
            preferences.saveProfile(newProfile)
        }
        onSuccess()
    }

    private fun startAuthLockout() {
        authLockoutJob?.cancel()
        _uiState.update {
            it.copy(
                authRemainingAttempts = 0,
                authLockedOutSeconds = AUTH_LOCKOUT_SECONDS
            )
        }
        authLockoutJob = viewModelScope.launch {
            var remaining = AUTH_LOCKOUT_SECONDS
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _uiState.update { it.copy(authLockedOutSeconds = remaining) }
            }
            authAttemptsUsed = 0
            _uiState.update { it.copy(authRemainingAttempts = MAX_AUTH_ATTEMPTS) }
        }
    }

    fun applyPromoCodeToProfile(rawPromoOrLink: String): Boolean {
        val code = PromoCodeHelper.extractPromoCode(rawPromoOrLink)
        if (code.length < 3) return false
        val state = _uiState.value
        val updated = state.userProfile.copy(usedPromoCode = code)
        _uiState.update { it.copy(userProfile = updated) }
        viewModelScope.launch {
            preferences.saveProfile(updated)
            activeSupabaseSession?.let { session ->
                supabaseAuthService.upsertProfile(
                    session, updated,
                    state.balanceCdf, state.balanceUsd,
                    state.bonusBalanceCdf, state.bonusBalanceUsd
                )
            }
        }
        return true
    }

    fun logoutDemoAccount() {
        val sessionToRevoke = activeSupabaseSession
        activeSupabaseSession = null
        syncedTxIds.clear()
        syncedTicketStates.clear()

        val current = _uiState.value.userProfile
        val loggedOut = current.copy(isRegistered = false)
        _uiState.update {
            it.copy(
                userProfile = loggedOut,
                isCloudAccountSynced = false
            )
        }
        viewModelScope.launch {
            if (sessionToRevoke != null) {
                supabaseAuthService.signOut(sessionToRevoke)
            }
            preferences.clearSupabaseSession()
            preferences.saveProfile(loggedOut)
        }
    }

    private fun passTxCooldown(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastTxTimestampMs < TX_COOLDOWN_MS) {
            showToastMessage(R.string.wallet_error_too_fast)
            return false
        }
        lastTxTimestampMs = now
        return true
    }

    // --- Wallet Deposit (min 1 000 CDF) & Confirmed/PIN-protected Withdrawal ---

    fun requestDeposit(wallet: WalletMethod, rawPhone: String, rawAmount: String): Boolean {
        if (!passTxCooldown()) return false
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 6) {
            showToastMessage(R.string.wallet_error_phone)
            return false
        }
        val state = _uiState.value
        val currency = state.selectedCurrency
        val amount = parseDecimal(rawAmount)
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            showToastMessage(R.string.wallet_error_amount)
            return false
        }
        if (amount < currency.minDeposit) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.wallet_error_min_deposit,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.minDeposit, currency)
                )
            }
            return false
        }
        if (amount > currency.maxDeposit) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.wallet_error_max_deposit,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.maxDeposit, currency)
                )
            }
            return false
        }

        val bonusAmount = if (state.userProfile.usedPromoCode.isNotEmpty()) {
            amount * PromoCodeHelper.REFERRAL_BONUS_RATE
        } else {
            0.0
        }
        val pending = PendingDeposit(
            wallet = wallet,
            rawAmount = rawAmount,
            parsedAmount = amount,
            bonusAmount = bonusAmount,
            maskedPhone = PinSecurityHelper.maskPhoneNumber(digits)
        )
        _uiState.update { it.copy(pendingDeposit = pending) }
        return true
    }

    fun confirmPendingDeposit() {
        val state = _uiState.value
        val pending = state.pendingDeposit ?: return
        if (state.hasPinEnabled) {
            _uiState.update { it.copy(pinFlowMode = PinFlowMode.CONFIRM_DEPOSIT) }
        } else {
            _uiState.update { it.copy(pendingDeposit = null) }
            executeDeposit(pending)
        }
    }

    fun cancelPendingDeposit() {
        _uiState.update { it.copy(pendingDeposit = null) }
    }

    private fun executeDeposit(pending: PendingDeposit) {
        val state = _uiState.value
        val currency = state.selectedCurrency
        val amount = pending.parsedAmount
        if (!amount.isFinite() || amount < currency.minDeposit || amount > currency.maxDeposit) {
            return
        }
        val promoCode = state.userProfile.usedPromoCode
        val bonusAmount = pending.bonusAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val now = currentTimestampLabel()
        val refCode = "DEP-${generateTicketId()}"
        val refSuffix = getApplication<Application>().getString(R.string.wallet_tx_ref_suffix, refCode)
        val newTxs = mutableListOf<WalletTransaction>()

        newTxs.add(
            WalletTransaction(
                id = UUID.randomUUID().toString(),
                type = WalletOperationType.DEPOSIT,
                label = getApplication<Application>().getString(
                    R.string.wallet_tx_deposit,
                    "${pending.wallet.name} (${pending.maskedPhone})"
                ) + refSuffix,
                amount = amount,
                currency = currency,
                timestampLabel = now
            )
        )
        if (bonusAmount > 0.0) {
            newTxs.add(
                WalletTransaction(
                    id = UUID.randomUUID().toString(),
                    type = WalletOperationType.BONUS,
                    label = getApplication<Application>().getString(R.string.wallet_tx_bonus, promoCode),
                    amount = bonusAmount,
                    currency = currency,
                    timestampLabel = now
                )
            )
        }

        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf + amount else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd + amount else state.balanceUsd
        val nextBonusCdf = if (currency == Currency.CDF) state.bonusBalanceCdf + bonusAmount else state.bonusBalanceCdf
        val nextBonusUsd = if (currency == Currency.USD) state.bonusBalanceUsd + bonusAmount else state.bonusBalanceUsd
        val allTxs = (newTxs + state.transactions).take(25)

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                bonusBalanceCdf = nextBonusCdf,
                bonusBalanceUsd = nextBonusUsd,
                transactions = allTxs,
                walletFormResetCount = it.walletFormResetCount + 1,
                feedbackMessageRes = R.string.wallet_success_deposit_auto,
                feedbackArg = null
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, nextBonusCdf, nextBonusUsd, allTxs, state.betHistory)
    }

    fun requestWithdraw(wallet: WalletMethod, rawPhone: String, rawAmount: String): Boolean {
        if (!passTxCooldown()) return false
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 6) {
            showToastMessage(R.string.wallet_error_phone)
            return false
        }
        val state = _uiState.value
        val currency = state.selectedCurrency
        val amount = parseDecimal(rawAmount)
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            showToastMessage(R.string.wallet_error_amount)
            return false
        }
        if (amount < currency.minStake) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.wallet_error_min_withdraw,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.minStake, currency)
                )
            }
            return false
        }
        if (amount > state.activeBalance) {
            showToastMessage(R.string.wallet_error_withdraw_balance)
            return false
        }
        val masked = PinSecurityHelper.maskPhoneNumber(digits)
        val pending = PendingWithdrawal(
            wallet = wallet,
            rawAmount = rawAmount,
            parsedAmount = amount,
            maskedPhone = masked
        )
        when {
            state.confirmWithdrawals -> {
                _uiState.update { it.copy(pendingWithdrawal = pending) }
            }
            state.hasPinEnabled -> {
                _uiState.update {
                    it.copy(pendingWithdrawal = pending, pinFlowMode = PinFlowMode.CONFIRM_WITHDRAW)
                }
            }
            else -> {
                executeWithdraw(wallet, amount, masked)
            }
        }
        return true
    }

    fun confirmPendingWithdrawal() {
        val state = _uiState.value
        val pending = state.pendingWithdrawal ?: return
        if (state.hasPinEnabled) {
            _uiState.update { it.copy(pinFlowMode = PinFlowMode.CONFIRM_WITHDRAW) }
        } else {
            _uiState.update { it.copy(pendingWithdrawal = null) }
            executeWithdraw(pending.wallet, pending.parsedAmount, pending.maskedPhone)
        }
    }

    fun cancelPendingWithdrawal() {
        _uiState.update { it.copy(pendingWithdrawal = null) }
    }

    private fun executeWithdraw(wallet: WalletMethod, amount: Double, maskedPhone: String) {
        val state = _uiState.value
        val currency = state.selectedCurrency
        if (!amount.isFinite() || amount <= 0.0 || amount > state.activeBalance) {
            showToastMessage(R.string.wallet_error_withdraw_balance)
            return
        }

        val refCode = "RET-${generateTicketId()}"
        val refSuffix = getApplication<Application>().getString(R.string.wallet_tx_ref_suffix, refCode)
        val providerLabel = if (maskedPhone.isNotBlank()) "${wallet.name} ($maskedPhone)" else wallet.name
        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.WITHDRAW,
            label = getApplication<Application>().getString(R.string.wallet_tx_withdraw, providerLabel) + refSuffix,
            amount = amount,
            currency = currency,
            timestampLabel = currentTimestampLabel()
        )

        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf - amount else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd - amount else state.balanceUsd
        val allTxs = (listOf(tx) + state.transactions).take(25)

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs,
                walletFormResetCount = it.walletFormResetCount + 1,
                feedbackMessageRes = R.string.wallet_success_withdraw,
                feedbackArg = null
            )
        }
        persistLogs(
            nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, state.betHistory
        )
    }

    // --- Responsible Gaming Daily Limit ---

    private fun checkAndRecordDailyStake(currency: Currency, amount: Double): Boolean {
        val state = _uiState.value
        val limit = if (currency == Currency.CDF) state.dailyLimitCdf else state.dailyLimitUsd
        val current = if (currency == Currency.CDF) state.dailyStakedCdf else state.dailyStakedUsd
        if (limit > 0.0 && current + amount > limit) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.error_daily_limit_exceeded,
                    feedbackArg = MonBetFormatter.formatCurrency(limit, currency)
                )
            }
            return false
        }
        val nextCdf = if (currency == Currency.CDF) current + amount else state.dailyStakedCdf
        val nextUsd = if (currency == Currency.USD) current + amount else state.dailyStakedUsd
        _uiState.update { it.copy(dailyStakedCdf = nextCdf, dailyStakedUsd = nextUsd) }
        viewModelScope.launch { preferences.saveDailyStaked(nextCdf, nextUsd) }
        return true
    }

    // --- Betting & Games ---

    fun testBet() {
        if (!passTxCooldown()) return
        val state = _uiState.value
        val currency = state.selectedCurrency

        if (state.selections.isEmpty()) {
            _uiState.update { it.copy(feedbackMessageRes = R.string.error_no_selection, feedbackArg = null) }
            return
        }
        val stake = state.parsedStake
        if (stake == null || !stake.isFinite() || stake <= 0.0) {
            _uiState.update { it.copy(feedbackMessageRes = R.string.error_invalid_stake, feedbackArg = null) }
            return
        }
        if (stake < currency.minStake) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.error_min_stake,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.minStake, currency)
                )
            }
            return
        }
        if (stake > currency.maxStake) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.error_max_stake_exceeded,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.maxStake, currency)
                )
            }
            return
        }
        val combined = state.combinedOdds
        val gain = stake * combined
        if (gain > currency.maxPayout) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.error_max_payout_exceeded,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.maxPayout, currency)
                )
            }
            return
        }
        if (stake > state.activeBalance) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.wallet_go_deposit_hint,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.minDeposit, currency)
                )
            }
            return
        }
        if (!checkAndRecordDailyStake(currency, stake)) return

        val nowFull = currentDateTimeLabel()
        val nowTime = currentTimestampLabel()
        val ticketCode = generateTicketId()

        val ticket = BetTicketRecord(
            ticketId = ticketCode,
            createdAt = nowFull,
            status = BetTicketStatus.PENDING,
            currency = currency,
            stakeAmount = stake,
            combinedOdds = combined,
            potentialGain = gain,
            picksSummary = state.selections.map {
                "${it.matchLabel} • ${it.pickCode} (${MonBetFormatter.formatOdd(it.odd)})"
            }
        )

        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.BET_SIMULATION,
            label = getApplication<Application>().getString(R.string.wallet_tx_bet) + " #$ticketCode",
            amount = stake,
            currency = currency,
            timestampLabel = nowTime
        )

        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf - stake else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd - stake else state.balanceUsd
        val allTxs = (listOf(tx) + state.transactions).take(25)
        val allTickets = (listOf(ticket) + state.betHistory).take(25)

        _uiState.update {
            it.copy(
                isSlipSheetOpen = false,
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs,
                betHistory = allTickets,
                simulationResult = SimulationResult(
                    selectionCount = state.selections.size,
                    combinedOdds = combined,
                    stakeAmount = stake,
                    potentialGain = gain,
                    currency = currency
                ),
                feedbackMessageRes = null,
                feedbackArg = null
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, allTickets)
    }

    fun requestCashOut(ticketId: String) {
        if (!passTxCooldown()) return
        val state = _uiState.value
        val target = state.betHistory.firstOrNull {
            it.ticketId == ticketId && it.status == BetTicketStatus.PENDING
        } ?: return

        if (!CashOutPolicy.isEligible(target)) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.cashout_error_min_stake,
                    feedbackArg = MonBetFormatter.formatCurrency(target.currency.minCashOutStake, target.currency)
                )
            }
            return
        }

        val recovery = CashOutPolicy.userRecoveryAmount(target.stakeAmount)
        val retention = CashOutPolicy.appRetentionAmount(target.stakeAmount)
        _uiState.update {
            it.copy(
                pendingCashOut = PendingCashOut(
                    ticketId = target.ticketId,
                    stakeAmount = target.stakeAmount,
                    currency = target.currency,
                    userRecoveryAmount = recovery,
                    appRetentionAmount = retention
                )
            )
        }
    }

    fun confirmPendingCashOut() {
        val state = _uiState.value
        val pending = state.pendingCashOut ?: return
        val target = state.betHistory.firstOrNull {
            it.ticketId == pending.ticketId && it.status == BetTicketStatus.PENDING
        } ?: run {
            _uiState.update { it.copy(pendingCashOut = null) }
            return
        }
        if (!CashOutPolicy.isEligible(target)) {
            _uiState.update {
                it.copy(
                    pendingCashOut = null,
                    feedbackMessageRes = R.string.cashout_error_min_stake,
                    feedbackArg = MonBetFormatter.formatCurrency(target.currency.minCashOutStake, target.currency)
                )
            }
            return
        }

        val recovery = CashOutPolicy.userRecoveryAmount(target.stakeAmount)
        val updatedHistory = state.betHistory.map { ticket ->
            if (ticket.ticketId == target.ticketId) ticket.copy(status = BetTicketStatus.CASHED_OUT)
            else ticket
        }
        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.CASH_OUT,
            label = getApplication<Application>().getString(R.string.wallet_tx_cashout, target.ticketId),
            amount = recovery,
            currency = target.currency,
            timestampLabel = currentTimestampLabel()
        )
        val nextBalCdf = if (target.currency == Currency.CDF) state.balanceCdf + recovery else state.balanceCdf
        val nextBalUsd = if (target.currency == Currency.USD) state.balanceUsd + recovery else state.balanceUsd
        val allTxs = (listOf(tx) + state.transactions).take(25)

        _uiState.update {
            it.copy(
                pendingCashOut = null,
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs,
                betHistory = updatedHistory,
                feedbackMessageRes = R.string.cashout_success_toast,
                feedbackArg = MonBetFormatter.formatCurrency(recovery, target.currency)
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, updatedHistory)
    }

    fun cancelPendingCashOut() {
        _uiState.update { it.copy(pendingCashOut = null) }
    }

    fun settlePendingTicket(ticketId: String) {
        val state = _uiState.value
        val target = state.betHistory.firstOrNull { it.ticketId == ticketId && it.status == BetTicketStatus.PENDING }
            ?: return

        val winProbability = (0.88 / target.combinedOdds.coerceAtLeast(1.0)).coerceIn(0.15, 0.72)
        val didWin = Random.nextDouble() < winProbability
        val newStatus = if (didWin) BetTicketStatus.WON else BetTicketStatus.LOST

        val updatedHistory = state.betHistory.map { ticket ->
            if (ticket.ticketId == ticketId) ticket.copy(status = newStatus) else ticket
        }

        val payout = if (didWin) target.potentialGain else 0.0
        val nextBalCdf = if (didWin && target.currency == Currency.CDF) state.balanceCdf + payout else state.balanceCdf
        val nextBalUsd = if (didWin && target.currency == Currency.USD) state.balanceUsd + payout else state.balanceUsd
        val allTxs = if (didWin) {
            val winTx = WalletTransaction(
                id = UUID.randomUUID().toString(),
                type = WalletOperationType.WIN_SIMULATION,
                label = getApplication<Application>().getString(R.string.wallet_tx_win, ticketId),
                amount = payout,
                currency = target.currency,
                timestampLabel = currentTimestampLabel()
            )
            (listOf(winTx) + state.transactions).take(25)
        } else {
            state.transactions
        }

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs,
                betHistory = updatedHistory,
                feedbackMessageRes = if (didWin) R.string.history_won_toast else R.string.history_lost_toast,
                feedbackArg = null
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, updatedHistory)
    }

    fun submitJackpotTicket(picks: Map<Int, Int>): Boolean {
        val fixtures = MatchFixtures.jackpotFixtures
        if (picks.size < fixtures.size) {
            showToastMessage(R.string.jackpot_error_incomplete)
            return false
        }
        val state = _uiState.value
        val currency = state.selectedCurrency
        val cost = currency.jackpotCost
        if (cost > state.activeBalance) {
            showToastMessage(R.string.error_insufficient_balance)
            return false
        }
        if (!checkAndRecordDailyStake(currency, cost)) return false

        val ticketCode = generateTicketId()
        val picksList = fixtures.map { match ->
            val idx = picks[match.id] ?: 0
            val code = OutcomeOption.fromIndex(idx).code
            "${match.homeTeam} - ${match.awayTeam} • $code"
        }
        val combinedOdds = fixtures.fold(1.0) { acc, match ->
            val idx = picks[match.id] ?: 0
            acc * (match.odds.getOrNull(idx) ?: 1.0)
        }

        val ticket = BetTicketRecord(
            ticketId = ticketCode,
            createdAt = currentDateTimeLabel(),
            status = BetTicketStatus.PENDING,
            currency = currency,
            stakeAmount = cost,
            combinedOdds = combinedOdds,
            potentialGain = currency.jackpotPool,
            picksSummary = picksList
        )
        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.BET_SIMULATION,
            label = getApplication<Application>().getString(R.string.wallet_tx_game_bet, "Jackpot"),
            amount = cost,
            currency = currency,
            timestampLabel = currentTimestampLabel()
        )
        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf - cost else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd - cost else state.balanceUsd
        val allTxs = (listOf(tx) + state.transactions).take(25)
        val allTickets = (listOf(ticket) + state.betHistory).take(25)

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs,
                betHistory = allTickets,
                feedbackMessageRes = R.string.jackpot_success_toast,
                feedbackArg = null
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, allTickets)
        return true
    }

    fun debitGameStake(gameName: String, stake: Double): Boolean {
        val state = _uiState.value
        val currency = state.selectedCurrency
        if (!stake.isFinite() || stake < currency.minStake) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.error_min_stake,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.minStake, currency)
                )
            }
            return false
        }
        if (stake > state.activeBalance) {
            _uiState.update {
                it.copy(
                    feedbackMessageRes = R.string.wallet_go_deposit_hint,
                    feedbackArg = MonBetFormatter.formatCurrency(currency.minDeposit, currency)
                )
            }
            return false
        }
        if (!checkAndRecordDailyStake(currency, stake)) return false

        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.BET_SIMULATION,
            label = getApplication<Application>().getString(R.string.wallet_tx_game_bet, gameName),
            amount = stake,
            currency = currency,
            timestampLabel = currentTimestampLabel()
        )
        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf - stake else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd - stake else state.balanceUsd
        val allTxs = (listOf(tx) + state.transactions).take(25)

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs
            )
        }
        persistLogs(
            nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, state.betHistory
        )
        return true
    }

    fun refundInterruptedGameStake(gameName: String, stake: Double) {
        if (stake <= 0.0) return
        val state = _uiState.value
        val currency = state.selectedCurrency
        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf + stake else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd + stake else state.balanceUsd
        val nextStakedCdf = if (currency == Currency.CDF) (state.dailyStakedCdf - stake).coerceAtLeast(0.0) else state.dailyStakedCdf
        val nextStakedUsd = if (currency == Currency.USD) (state.dailyStakedUsd - stake).coerceAtLeast(0.0) else state.dailyStakedUsd
        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.WIN_SIMULATION,
            label = getApplication<Application>().getString(R.string.wallet_tx_game_win, "$gameName (remb.)"),
            amount = stake,
            currency = currency,
            timestampLabel = currentTimestampLabel()
        )
        val allTxs = (listOf(tx) + state.transactions).take(25)

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                dailyStakedCdf = nextStakedCdf,
                dailyStakedUsd = nextStakedUsd,
                transactions = allTxs,
                feedbackMessageRes = R.string.crash_refund_toast,
                feedbackArg = null
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, state.betHistory)
        viewModelScope.launch { preferences.saveDailyStaked(nextStakedCdf, nextStakedUsd) }
    }

    fun creditGameWin(gameName: String, amount: Double) {
        if (amount <= 0.0) return
        val state = _uiState.value
        val currency = state.selectedCurrency
        val cappedAmount = amount.coerceAtMost(currency.maxPayout)
        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.WIN_SIMULATION,
            label = getApplication<Application>().getString(R.string.wallet_tx_game_win, gameName),
            amount = cappedAmount,
            currency = currency,
            timestampLabel = currentTimestampLabel()
        )
        val nextBalCdf = if (currency == Currency.CDF) state.balanceCdf + cappedAmount else state.balanceCdf
        val nextBalUsd = if (currency == Currency.USD) state.balanceUsd + cappedAmount else state.balanceUsd
        val allTxs = (listOf(tx) + state.transactions).take(25)

        _uiState.update {
            it.copy(
                balanceCdf = nextBalCdf,
                balanceUsd = nextBalUsd,
                transactions = allTxs
            )
        }
        persistLogs(
            nextBalCdf, nextBalUsd, state.bonusBalanceCdf, state.bonusBalanceUsd, allTxs, state.betHistory
        )
    }

    fun dismissSimulation(clearSlip: Boolean) {
        _uiState.update {
            if (clearSlip) {
                it.copy(
                    simulationResult = null,
                    selections = emptyList(),
                    stakeInput = ""
                )
            } else {
                it.copy(simulationResult = null)
            }
        }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessageRes = null, feedbackArg = null) }
    }

    fun showToastMessage(resId: Int) {
        _uiState.update { it.copy(feedbackMessageRes = resId, feedbackArg = null) }
    }

    fun sanitizeDecimal(raw: String): String = buildString {
        var hasSeparator = false
        for (ch in raw) {
            when {
                ch.isDigit() -> append(ch)
                (ch == '.' || ch == ',') && !hasSeparator -> {
                    append(ch)
                    hasSeparator = true
                }
            }
        }
    }.take(12)

    private fun persistLogs(
        balCdf: Double,
        balUsd: Double,
        bonCdf: Double,
        bonUsd: Double,
        txs: List<WalletTransaction>,
        history: List<BetTicketRecord>
    ) {
        val session = activeSupabaseSession
        val profileSnapshot = _uiState.value.userProfile
        viewModelScope.launch {
            preferences.saveBalancesAndLogs(balCdf, balUsd, bonCdf, bonUsd, txs, history)
            if (session != null && supabaseAuthService.isConfigured) {
                supabaseAuthService.upsertProfile(
                    session, profileSnapshot, balCdf, balUsd, bonCdf, bonUsd
                )
                txs.forEach { tx ->
                    if (syncedTxIds.add(tx.id)) {
                        val ok = supabaseAuthService.insertTransaction(session, tx)
                        if (!ok) syncedTxIds.remove(tx.id)
                    }
                }
                history.forEach { ticket ->
                    val sig = ticket.status.name
                    if (syncedTicketStates[ticket.ticketId] != sig) {
                        val ok = supabaseAuthService.upsertTicket(session, ticket)
                        if (ok) syncedTicketStates[ticket.ticketId] = sig
                    }
                }
            }
        }
    }

    private fun parseDecimal(raw: String): Double? =
        raw.trim().replace(" ", "").replace(',', '.').toDoubleOrNull()

    private fun generateTicketId(): String =
        (100000..999999).random().toString()

    private fun currentTimestampLabel(): String =
        SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())

    private fun currentClockWithSeconds(): String =
        SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())

    private fun currentDateTimeLabel(): String =
        SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date())

    companion object {
        const val MAX_PIN_ATTEMPTS = 5
        const val MAX_AUTH_ATTEMPTS = 5
        private const val PIN_LOCKOUT_SECONDS = 30
        private const val AUTH_LOCKOUT_SECONDS = 30
        private const val TX_COOLDOWN_MS = 600L
    }
}

object MonBetFormatter {
    private val frenchNumberFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(Locale.FRANCE).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }

    fun formatOdd(odd: Double): String = String.format(Locale.US, "%.2f", odd)

    fun formatMargin(marginPercent: Double): String = String.format(Locale.FRANCE, "%.1f", marginPercent)

    fun formatCurrency(amount: Double, currency: Currency): String {
        val formatted = frenchNumberFormat.format(amount)
        return "$formatted ${currency.code}"
    }

    fun formatMoney(amount: Double, currency: Currency, hidden: Boolean): String =
        if (hidden) "••••••" else formatCurrency(amount, currency)

    fun formatQuickStake(amount: Long): String =
        NumberFormat.getIntegerInstance(Locale.FRANCE).format(amount)
}
