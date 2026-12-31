package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.WorldOddsStatus
import com.example.model.AppTab
import com.example.model.BetTicketStatus
import com.example.model.MatchRegion
import com.example.model.MatchScope
import com.example.model.MonBetUiState
import com.example.ui.components.AgeGateScreen
import com.example.ui.components.BetHistoryScreen
import com.example.ui.components.BetSlipPanel
import com.example.ui.components.CountryPickerDialog
import com.example.ui.components.DemoAuthDialog
import com.example.ui.components.GamesScreen
import com.example.ui.components.HeroBanner
import com.example.ui.components.MatchCard
import com.example.ui.components.MatchOfTheDaySection
import com.example.ui.components.OddsComparisonSheet
import com.example.ui.components.PinLockScreen
import com.example.ui.components.ReferralScreen
import com.example.ui.components.SimulationResultDialog
import com.example.ui.components.SportFilterRow
import com.example.ui.components.TestModeNoticeCard
import com.example.ui.components.TopBrandBar
import com.example.ui.components.UserSettingsSheet
import com.example.ui.components.WalletScreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonBetScreen(
    viewModel: MonBetViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    if (!uiState.isLoaded) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ForestGreen)
        )
        return
    }

    if (!uiState.isAgeVerified) {
        AgeGateScreen(
            isDenied = uiState.isAgeDenied,
            onConfirmOver18 = viewModel::confirmAgeOver18,
            onDenyUnder18 = viewModel::denyAgeUnder18,
            onRetry = viewModel::retryAgeVerification,
            modifier = modifier
        )
        return
    }

    val activePinMode = uiState.pinFlowMode
    if (uiState.isAppLocked || activePinMode != null) {
        PinLockScreen(
            mode = activePinMode ?: com.example.model.PinFlowMode.UNLOCK_APP,
            remainingAttempts = uiState.pinRemainingAttempts,
            lockedOutSeconds = uiState.pinLockedOutSeconds,
            onSubmitPin = viewModel::submitPin,
            onCancel = viewModel::cancelPinFlow
        )
        return
    }

    val feedbackText = uiState.feedbackMessageRes?.let { resId ->
        val arg = uiState.feedbackArg
        if (arg != null) stringResource(resId, arg) else stringResource(resId)
    }

    LaunchedEffect(uiState.feedbackMessageRes, uiState.feedbackArg, uiState.isSlipSheetOpen) {
        if (!uiState.isSlipSheetOpen && feedbackText != null) {
            snackbarHostState.showSnackbar(feedbackText)
            viewModel.clearFeedbackMessage()
        }
    }

    val pendingTicketsCount = remember(uiState.betHistory) {
        uiState.betHistory.count { it.status == BetTicketStatus.PENDING }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = if (uiState.currentTab == AppTab.MATCHES && !isWide) 80.dp else 12.dp)
                )
            },
            bottomBar = {
                if (!isWide) {
                    MonBetBottomNavigationBar(
                        currentTab = uiState.currentTab,
                        pendingTicketsCount = pendingTicketsCount,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                TopBrandBar(
                    selectedCurrency = uiState.selectedCurrency,
                    userProfile = uiState.userProfile,
                    onCurrencySelected = viewModel::selectCurrency,
                    onOpenAuth = viewModel::openAuthModal,
                    onOpenProfile = { viewModel.selectTab(AppTab.REFERRAL) },
                    onOpenSettings = viewModel::openSettings
                )

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isWide) {
                        MonBetNavigationRail(
                            currentTab = uiState.currentTab,
                            pendingTicketsCount = pendingTicketsCount,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (uiState.currentTab) {
                            AppTab.MATCHES -> MatchesTabContent(
                                uiState = uiState,
                                isWide = isWide,
                                viewModel = viewModel
                            )

                            AppTab.GAMES -> GamesScreen(
                                uiState = uiState,
                                onDebitStake = viewModel::debitGameStake,
                                onCreditWin = viewModel::creditGameWin,
                                onRefundStake = viewModel::refundInterruptedGameStake,
                                onSubmitJackpot = viewModel::submitJackpotTicket
                            )

                            AppTab.HISTORY -> BetHistoryScreen(
                                uiState = uiState,
                                onSelectFilter = viewModel::setHistoryFilter,
                                onSettleTicket = viewModel::settlePendingTicket,
                                onRequestCashOut = viewModel::requestCashOut,
                                onGoToMatches = { viewModel.selectTab(AppTab.MATCHES) }
                            )

                            AppTab.WALLET -> WalletScreen(
                                uiState = uiState,
                                onOpenCountryPicker = { viewModel.openCountryPicker(forAuth = false) },
                                onToggleHideBalances = viewModel::toggleHideBalances,
                                onDeposit = viewModel::requestDeposit,
                                onWithdraw = viewModel::requestWithdraw,
                                sanitizeAmount = viewModel::sanitizeDecimal
                            )

                            AppTab.REFERRAL -> ReferralScreen(
                                uiState = uiState,
                                onOpenAuth = viewModel::openAuthModal,
                                onLogout = viewModel::logoutDemoAccount,
                                onApplyPromo = { raw ->
                                    val applied = viewModel.applyPromoCodeToProfile(raw)
                                    viewModel.showToastMessage(
                                        if (applied) R.string.referral_applied_toast
                                        else R.string.referral_error_invalid_code
                                    )
                                    applied
                                },
                                onCheckSupabase = { viewModel.checkSupabaseConnection(silent = false) },
                                onRefreshWorldOdds = { viewModel.refreshWorldOdds(silent = false) },
                                onOpenSettings = viewModel::openSettings,
                                onCopiedFeedback = { msgRes ->
                                    viewModel.showToastMessage(msgRes)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isSlipSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.setSlipSheetOpen(false) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
            ) {
                BetSlipPanel(
                    uiState = uiState,
                    onRemoveSelection = viewModel::removeSelection,
                    onClearSelections = viewModel::clearSelections,
                    onStakeChange = viewModel::updateStakeInput,
                    onQuickStakeClick = viewModel::applyQuickStake,
                    onTestBet = viewModel::testBet,
                    inlineErrorText = feedbackText,
                    asCardContainer = false
                )
            }
        }
    }

    uiState.authModalMode?.let { mode ->
        DemoAuthDialog(
            mode = mode,
            selectedCountryIso = uiState.selectedCountryIso,
            initialPromoCode = uiState.userProfile.usedPromoCode,
            lockedOutSeconds = uiState.authLockedOutSeconds,
            isSubmitting = uiState.isAuthSubmitting,
            onOpenCountryPicker = { viewModel.openCountryPicker(forAuth = true) },
            onSubmitAuth = viewModel::completeDemoAuth,
            onDismiss = viewModel::closeAuthModal
        )
    }

    if (uiState.isCountryPickerOpen) {
        CountryPickerDialog(
            selectedCountryIso = uiState.selectedCountryIso,
            onSelectCountry = viewModel::selectCountry,
            onDismiss = viewModel::closeCountryPicker
        )
    }

    uiState.simulationResult?.let { result ->
        SimulationResultDialog(
            result = result,
            onKeepEditing = { viewModel.dismissSimulation(clearSlip = false) },
            onNewSimulation = { viewModel.dismissSimulation(clearSlip = true) }
        )
    }

    if (uiState.isSettingsOpen) {
        UserSettingsSheet(
            uiState = uiState,
            onDismiss = viewModel::closeSettings,
            onSelectTheme = viewModel::setThemeMode,
            onSelectCurrency = viewModel::selectCurrency,
            onOpenCountryPicker = { viewModel.openCountryPicker(forAuth = false) },
            onToggleHideBalances = viewModel::toggleHideBalances,
            onSetConfirmWithdrawals = viewModel::setConfirmWithdrawals,
            onStartPinFlow = viewModel::startPinFlow,
            onLockAppNow = viewModel::lockAppNow,
            onSetDailyLimit = viewModel::setDailyLimit,
            onResetSimulation = viewModel::resetDemoSimulation
        )
    }

    uiState.pendingDeposit?.let { pending ->
        if (uiState.pinFlowMode == null) {
            val freeAutoLine = stringResource(
                R.string.deposit_confirm_free_auto_line,
                uiState.selectedCurrency.code
            )
            val bonusLine = if (pending.bonusAmount > 0.0) {
                stringResource(
                    R.string.deposit_confirm_bonus_line,
                    MonBetFormatter.formatCurrency(pending.bonusAmount, uiState.selectedCurrency)
                )
            } else ""
            val pinLine = if (uiState.hasPinEnabled) {
                stringResource(R.string.deposit_confirm_pin_note)
            } else ""
            val projected = MonBetFormatter.formatCurrency(
                uiState.activeBalance + pending.parsedAmount,
                uiState.selectedCurrency
            )
            AlertDialog(
                onDismissRequest = viewModel::cancelPendingDeposit,
                title = { Text(stringResource(R.string.deposit_confirm_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.deposit_confirm_body,
                            MonBetFormatter.formatCurrency(pending.parsedAmount, uiState.selectedCurrency),
                            pending.wallet.name,
                            pending.maskedPhone,
                            projected,
                            freeAutoLine + bonusLine + pinLine
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmPendingDeposit,
                        modifier = Modifier.testTag("confirm_deposit_dialog_btn")
                    ) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::cancelPendingDeposit) {
                        Text(stringResource(R.string.pin_cancel))
                    }
                }
            )
        }
    }

    uiState.pendingWithdrawal?.let { pending ->
        if (uiState.pinFlowMode == null) {
            val providerLabel = if (pending.maskedPhone.isNotBlank()) {
                "${pending.wallet.name} (${pending.maskedPhone})"
            } else pending.wallet.name
            AlertDialog(
                onDismissRequest = viewModel::cancelPendingWithdrawal,
                title = { Text(stringResource(R.string.withdraw_confirm_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.withdraw_confirm_body,
                            MonBetFormatter.formatCurrency(pending.parsedAmount, uiState.selectedCurrency),
                            providerLabel
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmPendingWithdrawal,
                        modifier = Modifier.testTag("confirm_withdraw_dialog_btn")
                    ) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::cancelPendingWithdrawal) {
                        Text(stringResource(R.string.pin_cancel))
                    }
                }
            )
        }
    }

    uiState.pendingCashOut?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::cancelPendingCashOut,
            title = { Text(stringResource(R.string.cashout_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.cashout_confirm_body,
                        pending.ticketId,
                        MonBetFormatter.formatCurrency(pending.stakeAmount, pending.currency),
                        MonBetFormatter.formatCurrency(pending.appRetentionAmount, pending.currency),
                        MonBetFormatter.formatCurrency(pending.userRecoveryAmount, pending.currency)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmPendingCashOut,
                    modifier = Modifier.testTag("confirm_cashout_dialog_btn")
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelPendingCashOut) {
                    Text(stringResource(R.string.pin_cancel))
                }
            }
        )
    }

    uiState.comparisonMatch?.let { matchToCompare ->
        val currentSelection = uiState.selections.firstOrNull { it.matchId == matchToCompare.id }?.outcomeIndex
        OddsComparisonSheet(
            match = matchToCompare,
            selectedOutcomeIndex = currentSelection,
            onSelectOddFromBookmaker = viewModel::selectOddWithCustomPrice,
            onDismiss = viewModel::closeOddsComparison
        )
    }
}

@Composable
private fun MatchesTabContent(
    uiState: MonBetUiState,
    isWide: Boolean,
    viewModel: MonBetViewModel
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SportFilterRow(
            selectedSport = uiState.selectedSport,
            onSelectSport = viewModel::selectSport
        )

        if (isWide) {
            WideTwoColumnMatches(uiState = uiState, viewModel = viewModel)
        } else {
            CompactSingleColumnMatches(uiState = uiState, viewModel = viewModel)
        }
    }
}

@Composable
private fun ScopeAndLiveFilterRow(
    selectedScope: MatchScope,
    selectedRegion: MatchRegion,
    searchQuery: String,
    worldOddsStatus: WorldOddsStatus,
    totalMatches: Int,
    liveOnly: Boolean,
    favoritesOnly: Boolean,
    favoriteCount: Int,
    onSelectScope: (MatchScope) -> Unit,
    onSelectRegion: (MatchRegion) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleLiveOnly: () -> Unit,
    onToggleFavoritesOnly: () -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Worldwide source badge
        val isLiveApi = worldOddsStatus is WorldOddsStatus.Connected
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isLiveApi) colors.chipUnselectedBg else colors.headerContainer.copy(alpha = 0.08f),
            border = BorderStroke(
                1.dp,
                if (isLiveApi) MaterialTheme.colorScheme.secondary else colors.cardBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isLiveApi) {
                        stringResource(R.string.odds_api_banner_live, totalMatches)
                    } else {
                        stringResource(R.string.odds_api_banner_sim, totalMatches, 4)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Global team / league / country search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_matches_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("clear_match_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("match_search_input")
        )

        // Scrollable continent / region filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatchRegion.entries.forEach { region ->
                val selected = region == selectedRegion
                Surface(
                    onClick = { onSelectRegion(region) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) colors.accentLime else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) colors.accentLime else colors.cardBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("region_filter_${region.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(region.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) colors.onAccentLime else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatchScope.entries.forEach { scope ->
                val selected = scope == selectedScope
                Surface(
                    onClick = { onSelectScope(scope) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) colors.headerContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) colors.headerContainer else colors.cardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("scope_filter_${scope.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(scope.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) colors.accentLime else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Toggle pills for live matches and favorites
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggleLiveOnly,
                shape = RoundedCornerShape(10.dp),
                color = if (liveOnly) ErrorRed else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (liveOnly) ErrorRed else colors.cardBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("filter_live_only_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (liveOnly) Color.White else ErrorRed)
                    )
                    Text(
                        text = stringResource(R.string.filter_live_only),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (liveOnly) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = onToggleFavoritesOnly,
                shape = RoundedCornerShape(10.dp),
                color = if (favoritesOnly) colors.headerContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (favoritesOnly) colors.headerContainer else colors.cardBorder
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("filter_favorites_only_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (favoritesOnly) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (favoritesOnly) Color(0xFFF5B700) else Color(0xFFD19B00),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (favoriteCount > 0) {
                            "${stringResource(R.string.filter_favorites_only)} ($favoriteCount)"
                        } else {
                            stringResource(R.string.filter_favorites_only)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (favoritesOnly) colors.accentLime else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RiskSafeguardCard(uiState: MonBetUiState) {
    val colors = MonBetThemeDefaults.colors
    val currency = uiState.selectedCurrency
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_safeguard_card"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.risk_banner_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.risk_banner_body,
                        MonBetFormatter.formatCurrency(currency.maxStake, currency),
                        MonBetFormatter.formatCurrency(currency.maxPayout, currency)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactSingleColumnMatches(
    uiState: MonBetUiState,
    viewModel: MonBetViewModel
) {
    val selectionMap = remember(uiState.selections) {
        uiState.selections.associate { it.matchId to it.outcomeIndex }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("matches_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") { HeroBanner() }
            item(key = "notice") { TestModeNoticeCard() }
            item(key = "motd") {
                MatchOfTheDaySection(
                    matches = uiState.matchesOfTheDay,
                    selectionMap = selectionMap,
                    lastUpdatedLabel = uiState.lastUpdatedLabel,
                    onSelectOdd = viewModel::toggleOdd,
                    onRefresh = viewModel::refreshMatchesAndOdds
                )
            }
            item(key = "scope_filter") {
                ScopeAndLiveFilterRow(
                    selectedScope = uiState.selectedScope,
                    selectedRegion = uiState.selectedRegion,
                    searchQuery = uiState.searchQuery,
                    worldOddsStatus = uiState.worldOddsStatus,
                    totalMatches = uiState.matches.size,
                    liveOnly = uiState.liveOnly,
                    favoritesOnly = uiState.favoritesOnly,
                    favoriteCount = uiState.favoriteMatchIds.size,
                    onSelectScope = viewModel::selectScope,
                    onSelectRegion = viewModel::selectRegion,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onToggleLiveOnly = viewModel::toggleLiveOnly,
                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnly
                )
            }
            item(key = "risk_card") { RiskSafeguardCard(uiState = uiState) }
            item(key = "section_header") {
                MatchesSectionHeader(count = uiState.filteredMatches.size)
            }

            if (uiState.filteredMatches.isEmpty()) {
                item(key = "empty_sport") { EmptySportCard() }
            } else {
                items(
                    items = uiState.filteredMatches,
                    key = { it.id }
                ) { match ->
                    MatchCard(
                        match = match,
                        selectedOutcomeIndex = selectionMap[match.id],
                        isFavorite = match.id in uiState.favoriteMatchIds,
                        onToggleFavorite = viewModel::toggleFavoriteMatch,
                        onCompareOdds = { viewModel.openOddsComparison(it.id) },
                        onSelectOdd = viewModel::toggleOdd
                    )
                }
            }

            item(key = "footer") { LegalFooter() }
        }

        StickyBetSlipBar(
            uiState = uiState,
            onOpenSlip = { viewModel.setSlipSheetOpen(true) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun WideTwoColumnMatches(
    uiState: MonBetUiState,
    viewModel: MonBetViewModel
) {
    val selectionMap = remember(uiState.selections) {
        uiState.selections.associate { it.matchId to it.outcomeIndex }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 1160.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1.75f)
                    .fillMaxHeight()
                    .testTag("matches_list"),
                contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "hero") { HeroBanner() }
                item(key = "notice") { TestModeNoticeCard() }
                item(key = "motd") {
                    MatchOfTheDaySection(
                        matches = uiState.matchesOfTheDay,
                        selectionMap = selectionMap,
                        lastUpdatedLabel = uiState.lastUpdatedLabel,
                        onSelectOdd = viewModel::toggleOdd,
                        onRefresh = viewModel::refreshMatchesAndOdds
                    )
                }
                item(key = "scope_filter") {
                    ScopeAndLiveFilterRow(
                        selectedScope = uiState.selectedScope,
                        selectedRegion = uiState.selectedRegion,
                        searchQuery = uiState.searchQuery,
                        worldOddsStatus = uiState.worldOddsStatus,
                        totalMatches = uiState.matches.size,
                        liveOnly = uiState.liveOnly,
                        favoritesOnly = uiState.favoritesOnly,
                        favoriteCount = uiState.favoriteMatchIds.size,
                        onSelectScope = viewModel::selectScope,
                        onSelectRegion = viewModel::selectRegion,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onToggleLiveOnly = viewModel::toggleLiveOnly,
                        onToggleFavoritesOnly = viewModel::toggleFavoritesOnly
                    )
                }
                item(key = "risk_card") { RiskSafeguardCard(uiState = uiState) }
                item(key = "section_header") {
                    MatchesSectionHeader(count = uiState.filteredMatches.size)
                }
                if (uiState.filteredMatches.isEmpty()) {
                    item(key = "empty_sport") { EmptySportCard() }
                } else {
                    items(
                        items = uiState.filteredMatches,
                        key = { it.id }
                    ) { match ->
                        MatchCard(
                            match = match,
                            selectedOutcomeIndex = selectionMap[match.id],
                            isFavorite = match.id in uiState.favoriteMatchIds,
                            onToggleFavorite = viewModel::toggleFavoriteMatch,
                            onCompareOdds = { viewModel.openOddsComparison(it.id) },
                            onSelectOdd = viewModel::toggleOdd
                        )
                    }
                }
                item(key = "footer") { LegalFooter() }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(top = 16.dp, bottom = 28.dp)
            ) {
                BetSlipPanel(
                    uiState = uiState,
                    onRemoveSelection = viewModel::removeSelection,
                    onClearSelections = viewModel::clearSelections,
                    onStakeChange = viewModel::updateStakeInput,
                    onQuickStakeClick = viewModel::applyQuickStake,
                    onTestBet = viewModel::testBet,
                    asCardContainer = true
                )
            }
        }
    }
}

@Composable
private fun MonBetBottomNavigationBar(
    currentTab: AppTab,
    pendingTicketsCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == currentTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.HISTORY && pendingTicketsCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = ErrorRed,
                                    contentColor = Color.White
                                ) {
                                    Text(pendingTicketsCount.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tab.iconVector(selected),
                                contentDescription = stringResource(tab.labelRes)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = tab.iconVector(selected),
                            contentDescription = stringResource(tab.labelRes)
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.onAccentLime,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = colors.accentLime,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun MonBetNavigationRail(
    currentTab: AppTab,
    pendingTicketsCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
        Spacer(modifier = Modifier.height(12.dp))
        AppTab.entries.forEach { tab ->
            val selected = tab == currentTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.HISTORY && pendingTicketsCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = ErrorRed,
                                    contentColor = Color.White
                                ) {
                                    Text(pendingTicketsCount.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tab.iconVector(selected),
                                contentDescription = stringResource(tab.labelRes)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = tab.iconVector(selected),
                            contentDescription = stringResource(tab.labelRes)
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.onAccentLime,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = colors.accentLime,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
            )
        }
    }
}

private fun AppTab.iconVector(selected: Boolean): ImageVector = when (this) {
    AppTab.MATCHES -> if (selected) Icons.Rounded.SportsSoccer else Icons.Outlined.SportsSoccer
    AppTab.GAMES -> if (selected) Icons.Rounded.Casino else Icons.Outlined.Casino
    AppTab.HISTORY -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.WALLET -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    AppTab.REFERRAL -> if (selected) Icons.Rounded.CardGiftcard else Icons.Outlined.CardGiftcard
}

@Composable
private fun MatchesSectionHeader(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.section_matches),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (count == 1) {
                stringResource(R.string.section_match_single)
            } else {
                stringResource(R.string.section_matches_count, count)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptySportCard() {
    val colors = MonBetThemeDefaults.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsScore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.empty_sport_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_sport_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StickyBetSlipBar(
    uiState: MonBetUiState,
    onOpenSlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val count = uiState.selections.size
    val badgeDescription = stringResource(R.string.cd_bet_slip_badge, count)

    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .heightIn(min = 58.dp)
            .testTag("open_slip_bar"),
        onClick = onOpenSlip,
        shape = RoundedCornerShape(16.dp),
        color = colors.headerContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (count > 0) colors.accentLime.copy(alpha = 0.65f) else colors.headerContainer
        ),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (count > 0) colors.accentLime else colors.onHeader.copy(alpha = 0.14f)
                        )
                        .semantics { contentDescription = badgeDescription },
                    contentAlignment = Alignment.Center
                ) {
                    if (count > 0) {
                        AnimatedContent(
                            targetState = count,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "slip_badge_count"
                        ) { value ->
                            Text(
                                text = value.toString(),
                                style = OddsNumberTextStyle,
                                color = colors.onAccentLime
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            tint = colors.onHeader,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = when (count) {
                            0 -> stringResource(R.string.slip_bar_empty)
                            1 -> stringResource(
                                R.string.slip_bar_summary_single,
                                MonBetFormatter.formatOdd(uiState.combinedOdds)
                            )
                            else -> stringResource(
                                R.string.slip_bar_summary_plural,
                                count,
                                MonBetFormatter.formatOdd(uiState.combinedOdds)
                            )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onHeader,
                        maxLines = 1
                    )
                    val gain = uiState.potentialGain
                    if (gain != null) {
                        Text(
                            text = stringResource(
                                R.string.slip_bar_gain,
                                MonBetFormatter.formatCurrency(gain, uiState.selectedCurrency)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentLime,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.slip_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onHeader.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.accentLime
            ) {
                Text(
                    text = stringResource(R.string.action_view_slip),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onAccentLime,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LegalFooter() {
    Text(
        text = stringResource(R.string.footer_legal),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp, start = 8.dp, end = 8.dp)
    )
}
