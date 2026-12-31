package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.MonBetPreferences
import com.example.data.PinSecurityHelper
import com.example.data.SupabaseConnectionState
import com.example.data.SupabaseService
import com.example.data.WorldOddsApiService
import com.example.data.WorldOddsStatus
import com.example.model.AppTab
import com.example.model.BetHistoryFilter
import com.example.model.BetSelection
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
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
    private val worldOddsService = WorldOddsApiService()

    // Kept strictly private inside ViewModel — never exposed in UI state
    private var storedPinSalt: String = ""
    private var storedPinHash: String = ""
    private var pinAttemptsUsed: Int = 0
    private var lockoutJob: Job? = null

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
            if (worldOddsService.isConfigured) {
                refreshWorldOdds(silent = true)
            } else if (supabaseService.isConfigured) {
                checkSupabaseConnection(silent = true)
            }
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
                pendingWithdrawal = if (mode == PinFlowMode.CONFIRM_WITHDRAW) null else it.pendingWithdrawal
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
                    executeWithdraw(pending.wallet, pending.parsedAmount)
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
        countryIso: String,
        rawPhone: String,
        rawPromoOrLink: String
    ) {
        val cleanDigits = rawPhone.filter { it.isDigit() }
        val extractedPromo = PromoCodeHelper.extractPromoCode(rawPromoOrLink)
        val personalCode = PromoCodeHelper.generatePersonalCode(countryIso, cleanDigits)
        val current = _uiState.value.userProfile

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
                authModalMode = null
            )
        }
        viewModelScope.launch { preferences.saveProfile(newProfile) }
    }

    fun applyPromoCodeToProfile(rawPromoOrLink: String): Boolean {
        val code = PromoCodeHelper.extractPromoCode(rawPromoOrLink)
        if (code.length < 3) return false
        val updated = _uiState.value.userProfile.copy(usedPromoCode = code)
        _uiState.update { it.copy(userProfile = updated) }
        viewModelScope.launch { preferences.saveProfile(updated) }
        return true
    }

    fun logoutDemoAccount() {
        val reset = DemoUserProfile(
            isRegistered = false,
            countryIso = _uiState.value.selectedCountryIso
        )
        _uiState.update { it.copy(userProfile = reset) }
        viewModelScope.launch { preferences.saveProfile(reset) }
    }

    // --- Wallet Deposit & Confirmed/PIN-protected Withdrawal (Defect 3 fix) ---

    fun simulateDeposit(wallet: WalletMethod, rawAmount: String): Boolean {
        val amount = parseDecimal(rawAmount)
        if (amount == null || amount <= 0.0) {
            showToastMessage(R.string.wallet_error_amount)
            return false
        }

        val state = _uiState.value
        val currency = state.selectedCurrency
        val promoCode = state.userProfile.usedPromoCode
        val bonusAmount = if (promoCode.isNotEmpty()) {
            amount * PromoCodeHelper.REFERRAL_BONUS_RATE
        } else {
            0.0
        }
        val now = currentTimestampLabel()
        val newTxs = mutableListOf<WalletTransaction>()

        newTxs.add(
            WalletTransaction(
                id = UUID.randomUUID().toString(),
                type = WalletOperationType.DEPOSIT,
                label = getApplication<Application>().getString(R.string.wallet_tx_deposit, wallet.name),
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
                feedbackMessageRes = R.string.wallet_success_deposit,
                feedbackArg = null
            )
        }
        persistLogs(nextBalCdf, nextBalUsd, nextBonusCdf, nextBonusUsd, allTxs, state.betHistory)
        return true
    }

    fun requestWithdraw(wallet: WalletMethod, rawAmount: String): Boolean {
        val amount = parseDecimal(rawAmount)
        if (amount == null || amount <= 0.0) {
            showToastMessage(R.string.wallet_error_amount)
            return false
        }
        val state = _uiState.value
        if (amount > state.activeBalance) {
            showToastMessage(R.string.wallet_error_withdraw_balance)
            return false
        }
        val pending = PendingWithdrawal(wallet = wallet, rawAmount = rawAmount, parsedAmount = amount)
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
                executeWithdraw(wallet, amount)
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
            executeWithdraw(pending.wallet, pending.parsedAmount)
        }
    }

    fun cancelPendingWithdrawal() {
        _uiState.update { it.copy(pendingWithdrawal = null) }
    }

    private fun executeWithdraw(wallet: WalletMethod, amount: Double) {
        val state = _uiState.value
        val currency = state.selectedCurrency
        if (amount > state.activeBalance) {
            showToastMessage(R.string.wallet_error_withdraw_balance)
            return
        }

        val tx = WalletTransaction(
            id = UUID.randomUUID().toString(),
            type = WalletOperationType.WITHDRAW,
            label = getApplication<Application>().getString(R.string.wallet_tx_withdraw, wallet.name),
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
        val state = _uiState.value
        val currency = state.selectedCurrency

        if (state.selections.isEmpty()) {
            _uiState.update { it.copy(feedbackMessageRes = R.string.error_no_selection, feedbackArg = null) }
            return
        }
        val stake = state.parsedStake
        if (stake == null || stake <= 0.0) {
            _uiState.update { it.copy(feedbackMessageRes = R.string.error_invalid_stake, feedbackArg = null) }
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
                it.copy(feedbackMessageRes = R.string.error_insufficient_balance, feedbackArg = null)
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
        if (stake <= 0.0 || stake > state.activeBalance) {
            showToastMessage(R.string.error_insufficient_balance)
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
        viewModelScope.launch {
            preferences.saveBalancesAndLogs(balCdf, balUsd, bonCdf, bonUsd, txs, history)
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
        private const val PIN_LOCKOUT_SECONDS = 30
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
