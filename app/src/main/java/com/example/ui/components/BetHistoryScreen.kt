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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BetHistoryFilter
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
import com.example.model.CashOutPolicy
import com.example.model.MonBetUiState
import com.example.ui.MonBetFormatter
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle
import com.example.ui.theme.PayoutNumberTextStyle

@Composable
fun BetHistoryScreen(
    uiState: MonBetUiState,
    onSelectFilter: (BetHistoryFilter) -> Unit,
    onSettleTicket: (String) -> Unit,
    onRequestCashOut: (String) -> Unit,
    onGoToMatches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val totalCount = uiState.betHistory.size
    val pendingCount = uiState.betHistory.count { it.status == BetTicketStatus.PENDING }
    val wonCount = uiState.betHistory.count { it.status == BetTicketStatus.WON }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.history_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Summary counters
        item(key = "stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HistoryStatBox(
                    label = stringResource(R.string.history_stat_total),
                    value = totalCount.toString(),
                    accent = colors.headerContainer,
                    textColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                HistoryStatBox(
                    label = stringResource(R.string.history_stat_pending),
                    value = pendingCount.toString(),
                    accent = colors.noticeBg,
                    textColor = colors.noticeText,
                    modifier = Modifier.weight(1f)
                )
                HistoryStatBox(
                    label = stringResource(R.string.history_stat_won),
                    value = wonCount.toString(),
                    accent = colors.accentLime,
                    textColor = colors.onAccentLime,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filter row
        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BetHistoryFilter.entries) { filter ->
                    val selected = filter == uiState.historyFilter
                    Surface(
                        onClick = { onSelectFilter(filter) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.headerContainer else colors.chipUnselectedBg,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.headerContainer else colors.cardBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("history_filter_${filter.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = stringResource(filter.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) colors.accentLime else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (uiState.filteredHistory.isEmpty()) {
            item(key = "empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.history_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onGoToMatches,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentLime,
                                contentColor = colors.onAccentLime
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_go_matches_btn")
                        ) {
                            Text(text = stringResource(R.string.action_go_matches))
                        }
                    }
                }
            }
        } else {
            items(
                items = uiState.filteredHistory,
                key = { it.ticketId }
            ) { ticket ->
                BetTicketCard(
                    ticket = ticket,
                    onSettle = { onSettleTicket(ticket.ticketId) },
                    onCashOut = { onRequestCashOut(ticket.ticketId) }
                )
            }
        }
    }
}

@Composable
private fun HistoryStatBox(
    label: String,
    value: String,
    accent: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = PayoutNumberTextStyle.copy(fontSize = 20.sp),
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun BetTicketCard(
    ticket: BetTicketRecord,
    onSettle: () -> Unit,
    onCashOut: () -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    val statusColor: Color
    val statusBg: Color
    val statusTextRes: Int
    val statusIcon = when (ticket.status) {
        BetTicketStatus.PENDING -> {
            statusColor = colors.noticeText
            statusBg = colors.noticeBg
            statusTextRes = R.string.history_status_pending
            Icons.Rounded.HourglassTop
        }
        BetTicketStatus.WON -> {
            statusColor = ForestGreen
            statusBg = colors.accentLime
            statusTextRes = R.string.history_status_won
            Icons.Rounded.CheckCircle
        }
        BetTicketStatus.LOST -> {
            statusColor = ErrorRed
            statusBg = ErrorRed.copy(alpha = 0.14f)
            statusTextRes = R.string.history_status_lost
            Icons.Rounded.HighlightOff
        }
        BetTicketStatus.CASHED_OUT -> {
            statusColor = MaterialTheme.colorScheme.primary
            statusBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            statusTextRes = R.string.history_status_cashed_out
            Icons.Rounded.AccountBalanceWallet
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ticket_card_${ticket.ticketId}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.history_ticket_id, ticket.ticketId),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ticket.createdAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(statusTextRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.cardBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ticket.picksSummary.forEach { pick ->
                    Text(
                        text = "• $pick",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.chipUnselectedBg, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.slip_stake_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MonBetFormatter.formatCurrency(ticket.stakeAmount, ticket.currency),
                            style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Cote",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MonBetFormatter.formatOdd(ticket.combinedOdds),
                            style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.slip_potential_gain_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MonBetFormatter.formatCurrency(ticket.potentialGain, ticket.currency),
                            style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                            color = if (ticket.status == BetTicketStatus.LOST) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }

            if (ticket.status == BetTicketStatus.PENDING) {
                Spacer(modifier = Modifier.height(10.dp))
                val isCashOutEligible = CashOutPolicy.isEligible(ticket)
                val recoveryAmount = CashOutPolicy.userRecoveryAmount(ticket.stakeAmount)

                Button(
                    onClick = onSettle,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.headerContainer,
                        contentColor = colors.accentLime
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settle_ticket_${ticket.ticketId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_settle_ticket),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isCashOutEligible) {
                    OutlinedButton(
                        onClick = onCashOut,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cashout_ticket_${ticket.ticketId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.cashout_action_button,
                                MonBetFormatter.formatCurrency(recoveryAmount, ticket.currency)
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.chipUnselectedBg,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.cashout_locked_hint,
                                    MonBetFormatter.formatCurrency(ticket.currency.minCashOutStake, ticket.currency)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
