package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Currency
import com.example.model.MonBetUiState
import com.example.model.PinFlowMode
import com.example.model.ThemeMode
import com.example.ui.MonBetFormatter
import com.example.ui.theme.MonBetThemeDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSettingsSheet(
    uiState: MonBetUiState,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectCurrency: (Currency) -> Unit,
    onOpenCountryPicker: () -> Unit,
    onToggleHideBalances: () -> Unit,
    onSetConfirmWithdrawals: (Boolean) -> Unit,
    onStartPinFlow: (PinFlowMode) -> Unit,
    onLockAppNow: () -> Unit,
    onSetDailyLimit: (Currency, Double) -> Unit,
    onResetSimulation: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = MonBetThemeDefaults.colors
    var showResetConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("user_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_dialog)
                    )
                }
            }

            // 1. Appearance
            SettingsSectionHeader(
                icon = Icons.Rounded.DarkMode,
                title = stringResource(R.string.settings_section_appearance)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = uiState.themeMode == mode
                        SelectableOptionChip(
                            label = stringResource(mode.labelRes),
                            selected = selected,
                            onClick = { onSelectTheme(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_option_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(color = extended.cardBorder)

            // 2. Region & Currency
            SettingsSectionHeader(
                icon = Icons.Rounded.Language,
                title = stringResource(R.string.settings_section_region)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCountryPicker)
                    .testTag("settings_country_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_country_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${uiState.selectedCountry.flagEmoji} ${uiState.selectedCountry.nameFr} (${uiState.selectedCountry.dialCode})",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = stringResource(R.string.action_change_country),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Currency.entries.forEach { currency ->
                    SelectableOptionChip(
                        label = stringResource(currency.labelRes),
                        selected = uiState.selectedCurrency == currency,
                        onClick = { onSelectCurrency(currency) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_currency_${currency.code.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = extended.cardBorder)

            // 3. Security & Privacy
            SettingsSectionHeader(
                icon = Icons.Rounded.Security,
                title = stringResource(R.string.settings_section_security)
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.VisibilityOff,
                title = stringResource(R.string.settings_hide_balances),
                description = stringResource(R.string.settings_hide_balances_desc),
                checked = uiState.hideBalances,
                onCheckedChange = { onToggleHideBalances() },
                testTag = "switch_hide_balances"
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.settings_confirm_withdraw),
                description = stringResource(R.string.settings_confirm_withdraw_desc),
                checked = uiState.confirmWithdrawals,
                onCheckedChange = onSetConfirmWithdrawals,
                testTag = "switch_confirm_withdrawals"
            )

            // PIN card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.hasPinEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (uiState.hasPinEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_pin_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    if (uiState.hasPinEnabled) R.string.settings_pin_active else R.string.settings_pin_inactive
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!uiState.hasPinEnabled) {
                        Button(
                            onClick = { onStartPinFlow(PinFlowMode.SETUP_NEW) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_enable_button")
                        ) {
                            Text(stringResource(R.string.settings_pin_enable))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onStartPinFlow(PinFlowMode.SETUP_NEW) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_change_button")
                            ) {
                                Text(stringResource(R.string.settings_pin_change))
                            }
                            OutlinedButton(
                                onClick = { onStartPinFlow(PinFlowMode.DISABLE_EXISTING) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_disable_button")
                            ) {
                                Text(stringResource(R.string.settings_pin_disable))
                            }
                        }
                        TextButton(
                            onClick = onLockAppNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_lock_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_pin_lock_now))
                        }
                    }
                }
            }

            HorizontalDivider(color = extended.cardBorder)

            // 4. Responsible Gaming Daily Limit
            val activeCurrency = uiState.selectedCurrency
            val currentLimit = uiState.activeDailyLimit
            val currentStaked = uiState.activeDailyStaked
            val limitOptions = if (activeCurrency == Currency.CDF) {
                listOf(0.0, 25_000.0, 50_000.0, 100_000.0)
            } else {
                listOf(0.0, 10.0, 25.0, 50.0)
            }

            SettingsSectionHeader(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.settings_section_responsible)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_daily_limit_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    limitOptions.forEach { limitVal ->
                        val label = if (limitVal <= 0.0) {
                            "Sans"
                        } else {
                            MonBetFormatter.formatQuickStake(limitVal.toLong())
                        }
                        SelectableOptionChip(
                            label = label,
                            selected = currentLimit == limitVal,
                            onClick = { onSetDailyLimit(activeCurrency, limitVal) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("daily_limit_${limitVal.toLong()}")
                        )
                    }
                }
                if (currentLimit > 0.0) {
                    val progress = (currentStaked / currentLimit).toFloat().coerceIn(0f, 1f)
                    Text(
                        text = stringResource(
                            R.string.settings_daily_limit_progress,
                            MonBetFormatter.formatMoney(currentStaked, activeCurrency, uiState.hideBalances),
                            MonBetFormatter.formatCurrency(currentLimit, activeCurrency)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (progress >= 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progress >= 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = stringResource(R.string.settings_daily_limit_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = extended.cardBorder)

            // 5. Local Data Reset
            SettingsSectionHeader(
                icon = Icons.Rounded.DeleteOutline,
                title = stringResource(R.string.settings_section_data)
            )
            OutlinedButton(
                onClick = { showResetConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_reset_demo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_reset_demo))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetSimulation()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_reset_demo_button")
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.pin_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MonBetThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) extended.oddBgSelected else extended.chipUnselectedBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) extended.oddBgSelected else extended.cardBorder
        ),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) extended.oddTextSelected else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
