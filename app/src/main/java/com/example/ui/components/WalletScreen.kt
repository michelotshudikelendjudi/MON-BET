package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MonBetUiState
import com.example.model.PromoCodeHelper
import com.example.model.WalletMethod
import com.example.model.WalletOperationType
import com.example.model.WalletTransaction
import com.example.ui.MonBetFormatter
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenBright
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle
import com.example.ui.theme.PayoutNumberTextStyle

@Composable
fun WalletScreen(
    uiState: MonBetUiState,
    onOpenCountryPicker: () -> Unit,
    onToggleHideBalances: () -> Unit,
    onDeposit: (WalletMethod, String, String) -> Boolean,
    onWithdraw: (WalletMethod, String, String) -> Boolean,
    sanitizeAmount: (String) -> String,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val country = uiState.selectedCountry
    val wallets = country.wallets
    val currency = uiState.selectedCurrency

    var isDepositMode by remember { mutableStateOf(true) }
    var selectedWallet by remember(country.iso) { mutableStateOf(wallets.first()) }
    var walletPhone by remember(uiState.userProfile.phoneNumber) {
        mutableStateOf(uiState.userProfile.phoneNumber)
    }
    var amountInput by remember { mutableStateOf("") }

    LaunchedEffect(wallets) {
        if (wallets.none { it.id == selectedWallet.id }) {
            selectedWallet = wallets.first()
        }
    }

    LaunchedEffect(uiState.walletFormResetCount) {
        if (uiState.walletFormResetCount > 0) {
            amountInput = ""
        }
    }

    val parsedAmount = amountInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val isAmountBelowMin = amountInput.isNotBlank() && parsedAmount > 0.0 && parsedAmount < (if (isDepositMode) currency.minDeposit else currency.minStake)
    val isAmountOverMax = isDepositMode && parsedAmount > currency.maxDeposit
    val isWithdrawOverBalance = !isDepositMode && parsedAmount > uiState.activeBalance
    val hasAmountError = isAmountBelowMin || isAmountOverMax || isWithdrawOverBalance
    val estimatedBonus = if (isDepositMode && parsedAmount >= currency.minDeposit && uiState.userProfile.usedPromoCode.isNotEmpty()) {
        parsedAmount * PromoCodeHelper.REFERRAL_BONUS_RATE
    } else {
        0.0
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wallet_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Balance Card
        item(key = "balance_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ForestGreen,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ForestGreen, ForestGreenBright.copy(alpha = 0.85f))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = colors.accentLime,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.wallet_balance_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            IconButton(
                                onClick = onToggleHideBalances,
                                modifier = Modifier.testTag("wallet_privacy_toggle")
                            ) {
                                Icon(
                                    imageVector = if (uiState.hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = stringResource(R.string.cd_toggle_privacy),
                                    tint = colors.accentLime,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Country selector pill
                        Surface(
                            onClick = onOpenCountryPicker,
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wallet_country_picker_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = country.flagEmoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = country.dialCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.action_change_country),
                                    tint = colors.accentLime,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = MonBetFormatter.formatMoney(
                            uiState.activeBalance,
                            uiState.selectedCurrency,
                            uiState.hideBalances
                        ),
                        style = PayoutNumberTextStyle.copy(fontSize = 28.sp),
                        color = colors.accentLime,
                        modifier = Modifier.testTag("wallet_main_balance")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = colors.accentLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.wallet_bonus_label)} : ",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = MonBetFormatter.formatMoney(
                                    uiState.activeBonusBalance,
                                    uiState.selectedCurrency,
                                    uiState.hideBalances
                                ),
                                style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                                color = colors.accentLime
                            )
                        }
                    }
                }
            }
        }

        // Simulation notice banner
        item(key = "wallet_disclaimer") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.noticeBg,
                border = BorderStroke(1.dp, colors.noticeBorder)
            ) {
                Text(
                    text = stringResource(R.string.wallet_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.noticeText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Deposit / Withdraw segmented toggle + form card
        item(key = "wallet_form") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Toggle buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeTogglePill(
                            label = stringResource(R.string.action_deposit),
                            selected = isDepositMode,
                            onClick = { isDepositMode = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_mode_deposit")
                        )
                        ModeTogglePill(
                            label = stringResource(R.string.action_withdraw),
                            selected = !isDepositMode,
                            onClick = { isDepositMode = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_mode_withdraw")
                        )
                    }

                    if (isDepositMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.accentLime.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, colors.accentLime.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_free_auto_badge")
                        ) {
                            Text(
                                text = stringResource(R.string.wallet_free_auto_badge),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.wallet_methods_title, country.nameFr),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Country-specific wallets grid (2 columns)
                    wallets.chunked(2).forEach { rowWallets ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowWallets.forEach { method ->
                                val isSelected = method.id == selectedWallet.id
                                Surface(
                                    onClick = { selectedWallet = method },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) colors.headerContainer else colors.chipUnselectedBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) colors.accentLime else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 58.dp)
                                        .testTag("wallet_method_${method.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) colors.accentLime
                                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = method.shortCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Black,
                                                color = if (isSelected) colors.onAccentLime
                                                else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = method.name,
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                                color = if (isSelected) Color.White
                                                else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = method.subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                                color = if (isSelected) Color.White.copy(alpha = 0.78f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowWallets.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Phone number field
                    OutlinedTextField(
                        value = walletPhone,
                        onValueChange = { walletPhone = it.filter { ch -> ch.isDigit() || ch == ' ' }.take(15) },
                        label = { Text(stringResource(R.string.wallet_phone_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        prefix = {
                            Text(
                                text = "${country.dialCode} ",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Amount field
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = sanitizeAmount(it) },
                        label = { Text(stringResource(R.string.wallet_amount_label)) },
                        placeholder = { Text(stringResource(R.string.wallet_amount_placeholder)) },
                        suffix = {
                            Text(
                                text = currency.code,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        isError = hasAmountError,
                        supportingText = {
                            val minDepositLabel = MonBetFormatter.formatCurrency(currency.minDeposit, currency)
                            val maxDepositLabel = MonBetFormatter.formatCurrency(currency.maxDeposit, currency)
                            val minWithdrawLabel = MonBetFormatter.formatCurrency(currency.minStake, currency)
                            val availLabel = MonBetFormatter.formatMoney(uiState.activeBalance, currency, uiState.hideBalances)
                            val text = when {
                                isDepositMode && isAmountBelowMin -> stringResource(R.string.wallet_error_min_deposit, minDepositLabel)
                                isDepositMode && isAmountOverMax -> stringResource(R.string.wallet_error_max_deposit, maxDepositLabel)
                                !isDepositMode && isAmountBelowMin -> stringResource(R.string.wallet_error_min_withdraw, minWithdrawLabel)
                                isWithdrawOverBalance -> stringResource(R.string.wallet_error_withdraw_balance)
                                isDepositMode -> stringResource(R.string.wallet_min_deposit_helper, minDepositLabel, maxDepositLabel)
                                else -> stringResource(R.string.wallet_min_withdraw_helper, minWithdrawLabel, availLabel)
                            }
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasAmountError) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_amount_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Quick amount presets (Deposit starts at 1 000 CDF; Withdraw starts at 500 CDF)
                    val presets = if (isDepositMode) currency.quickDeposits else currency.quickStakes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val isSelected = amountInput == preset.toString()
                            Surface(
                                onClick = { amountInput = preset.toString() },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.headerContainer else colors.chipUnselectedBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) colors.headerContainer else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("wallet_preset_$preset")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = MonBetFormatter.formatQuickStake(preset),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.accentLime
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (isDepositMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (estimatedBonus > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.accentLime.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, colors.accentLime),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.wallet_bonus_preview,
                                        MonBetFormatter.formatCurrency(estimatedBonus, uiState.selectedCurrency)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else if (uiState.userProfile.usedPromoCode.isEmpty()) {
                            Text(
                                text = stringResource(R.string.wallet_no_promo_tip),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            if (isDepositMode) {
                                onDeposit(selectedWallet, walletPhone, amountInput)
                            } else {
                                onWithdraw(selectedWallet, walletPhone, amountInput)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccentLime
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("wallet_submit_button")
                    ) {
                        Text(
                            text = stringResource(
                                if (isDepositMode) R.string.action_submit_deposit
                                else R.string.action_submit_withdraw
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Simulated transactions history
        item(key = "history_header") {
            Text(
                text = stringResource(R.string.wallet_history_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (uiState.transactions.isEmpty()) {
            item(key = "history_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(
                        text = stringResource(R.string.wallet_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(
                items = uiState.transactions,
                key = { it.id }
            ) { tx ->
                TransactionRow(tx = tx)
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.headerContainer else colors.chipUnselectedBg,
        border = BorderStroke(1.dp, if (selected) colors.headerContainer else colors.cardBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.accentLime else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TransactionRow(tx: WalletTransaction) {
    val colors = MonBetThemeDefaults.colors
    val isPositive = tx.type == WalletOperationType.DEPOSIT ||
        tx.type == WalletOperationType.BONUS ||
        tx.type == WalletOperationType.WIN_SIMULATION ||
        tx.type == WalletOperationType.CASH_OUT
    val icon = when (tx.type) {
        WalletOperationType.DEPOSIT -> Icons.Rounded.ArrowDownward
        WalletOperationType.WITHDRAW -> Icons.Rounded.ArrowUpward
        WalletOperationType.BONUS -> Icons.Rounded.CardGiftcard
        WalletOperationType.BET_SIMULATION -> Icons.Rounded.ConfirmationNumber
        WalletOperationType.WIN_SIMULATION -> Icons.Rounded.ArrowDownward
        WalletOperationType.CASH_OUT -> Icons.Rounded.AccountBalanceWallet
    }
    val accent = if (isPositive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tx.timestampLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isPositive) "+ " else "- ") +
                    MonBetFormatter.formatCurrency(tx.amount, tx.currency),
                style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                color = if (isPositive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
