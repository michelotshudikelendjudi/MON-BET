package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BetSelection
import com.example.model.MonBetUiState
import com.example.ui.MonBetFormatter
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle
import com.example.ui.theme.PayoutNumberTextStyle

@Composable
fun BetSlipPanel(
    uiState: MonBetUiState,
    onRemoveSelection: (Int) -> Unit,
    onClearSelections: () -> Unit,
    onStakeChange: (String) -> Unit,
    onQuickStakeClick: (Long) -> Unit,
    onTestBet: () -> Unit,
    modifier: Modifier = Modifier,
    inlineErrorText: String? = null,
    asCardContainer: Boolean = true
) {
    val content: @Composable () -> Unit = {
        BetSlipInnerContent(
            uiState = uiState,
            onRemoveSelection = onRemoveSelection,
            onClearSelections = onClearSelections,
            onStakeChange = onStakeChange,
            onQuickStakeClick = onQuickStakeClick,
            onTestBet = onTestBet,
            inlineErrorText = inlineErrorText
        )
    }

    if (asCardContainer) {
        val colors = MonBetThemeDefaults.colors
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = 2.dp
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun BetSlipInnerContent(
    uiState: MonBetUiState,
    onRemoveSelection: (Int) -> Unit,
    onClearSelections: () -> Unit,
    onStakeChange: (String) -> Unit,
    onQuickStakeClick: (Long) -> Unit,
    onTestBet: () -> Unit,
    inlineErrorText: String?
) {
    val colors = MonBetThemeDefaults.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        // Title row with live count badge & Clear button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.headerContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.slip_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (uiState.selections.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colors.accentLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.selections.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onAccentLime
                        )
                    }
                }
            }

            if (uiState.selections.isNotEmpty()) {
                TextButton(
                    onClick = onClearSelections,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("clear_slip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_clear_slip),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Active demo wallet balance pill
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = colors.chipUnselectedBg,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.wallet_balance_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = MonBetFormatter.formatMoney(
                        uiState.activeBalance,
                        uiState.selectedCurrency,
                        uiState.hideBalances
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Selections list or empty state
        if (uiState.selections.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.slip_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.slip_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.selections.forEach { selection ->
                    SelectionRowItem(
                        selection = selection,
                        onRemove = { onRemoveSelection(selection.matchId) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Stake input
        Text(
            text = stringResource(R.string.slip_stake_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = uiState.stakeInput,
            onValueChange = onStakeChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.slip_stake_placeholder),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            suffix = {
                Text(
                    text = uiState.selectedCurrency.code,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            isError = uiState.isStakeBelowMin || uiState.isStakeOverCap || uiState.isPayoutOverCap,
            supportingText = {
                val minText = MonBetFormatter.formatCurrency(uiState.selectedCurrency.minStake, uiState.selectedCurrency)
                val maxText = MonBetFormatter.formatCurrency(uiState.selectedCurrency.maxStake, uiState.selectedCurrency)
                Text(
                    text = if (uiState.isStakeBelowMin) {
                        stringResource(R.string.error_min_stake, minText)
                    } else {
                        stringResource(R.string.slip_stake_limits_helper, minText, maxText)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.isStakeBelowMin) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = colors.cardBorder,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stake_input")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Quick stake preset buttons (starts at 500 CDF)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            uiState.selectedCurrency.quickStakes.forEach { preset ->
                val isCurrent = uiState.stakeInput == preset.toString()
                Surface(
                    onClick = { onQuickStakeClick(preset) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) colors.headerContainer else colors.chipUnselectedBg,
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) colors.headerContainer else colors.cardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_stake_$preset")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = MonBetFormatter.formatQuickStake(preset),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) colors.accentLime else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Summary block: combined odds, margin control & potential payout
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.headerContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.slip_combined_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onHeader.copy(alpha = 0.82f)
                    )
                    Text(
                        text = if (uiState.selections.isNotEmpty()) {
                            MonBetFormatter.formatOdd(uiState.combinedOdds)
                        } else {
                            stringResource(R.string.slip_placeholder_dash)
                        },
                        style = OddsNumberTextStyle,
                        color = colors.onHeader,
                        modifier = Modifier.testTag("combined_odds_value")
                    )
                }

                if (uiState.selections.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.accentLime,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.slip_margin_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onHeader.copy(alpha = 0.72f)
                            )
                        }
                        Text(
                            text = "${MonBetFormatter.formatMargin(uiState.averageMarginPercent)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentLime
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.onHeader.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.slip_potential_gain_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onHeader
                    )
                    Text(
                        text = uiState.potentialGain?.let {
                            MonBetFormatter.formatCurrency(it, uiState.selectedCurrency)
                        } ?: stringResource(R.string.slip_placeholder_dash),
                        style = PayoutNumberTextStyle,
                        color = if (uiState.isPayoutOverCap) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            colors.accentLime
                        },
                        modifier = Modifier.testTag("potential_gain_value")
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.slip_max_cap_label,
                        MonBetFormatter.formatCurrency(
                            uiState.selectedCurrency.maxPayout,
                            uiState.selectedCurrency
                        )
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onHeader.copy(alpha = 0.65f)
                )
            }
        }

        // Inline validation message (visible inside modal bottom sheet)
        AnimatedVisibility(
            visible = inlineErrorText != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (inlineErrorText != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = inlineErrorText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onTestBet,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentLime,
                contentColor = colors.onAccentLime
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("test_bet_button")
        ) {
            Text(
                text = stringResource(R.string.action_test_slip),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SelectionRowItem(
    selection: BetSelection,
    onRemove: () -> Unit
) {
    val colors = MonBetThemeDefaults.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("slip_selection_${selection.matchId}"),
        shape = RoundedCornerShape(12.dp),
        color = colors.chipUnselectedBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selection.matchLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.headerContainer
                    ) {
                        Text(
                            text = stringResource(R.string.slip_pick_prefix, selection.pickCode),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentLime,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.slip_odd_prefix,
                            MonBetFormatter.formatOdd(selection.odd)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_selection_${selection.matchId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(
                        R.string.cd_remove_selection,
                        selection.matchLabel
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
