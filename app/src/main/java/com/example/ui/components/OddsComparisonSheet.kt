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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BookmakerOdds
import com.example.model.MatchItem
import com.example.ui.MonBetFormatter
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OddsComparisonSheet(
    match: MatchItem,
    selectedOutcomeIndex: Int?,
    onSelectOddFromBookmaker: (MatchItem, Int, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MonBetThemeDefaults.colors
    val quotes = match.resolvedBookmakerOdds

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("odds_comparison_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.odds_comp_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${match.homeTeam} vs ${match.awayTeam}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_odds_comparison_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_dialog)
                    )
                }
            }

            // Source banner (Live The Odds API vs Simulated fallback)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (match.isFromLiveApi) colors.chipUnselectedBg else colors.noticeBg,
                border = BorderStroke(
                    1.dp,
                    if (match.isFromLiveApi) MaterialTheme.colorScheme.secondary else colors.noticeBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = if (match.isFromLiveApi) MaterialTheme.colorScheme.secondary else colors.noticeText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (match.isFromLiveApi) {
                            stringResource(R.string.odds_comp_source_live, quotes.size)
                        } else {
                            stringResource(R.string.odds_comp_source_sim)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (match.isFromLiveApi) MaterialTheme.colorScheme.onSurface else colors.noticeText
                    )
                }
            }

            Text(
                text = stringResource(R.string.odds_comp_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.odds_comp_col_site),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.65f)
                )
                Text(
                    text = "1",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "N",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "2",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = colors.cardBorder)

            // Bookmaker comparison rows
            quotes.forEach { quote ->
                BookmakerComparisonRow(
                    quote = quote,
                    hasDrawMarket = match.hasDrawMarket,
                    selectedOutcomeIndex = selectedOutcomeIndex,
                    onPickOdd = { outcomeIdx, oddVal ->
                        onSelectOddFromBookmaker(match, outcomeIdx, oddVal)
                        onDismiss()
                    }
                )
            }

            // Market average summary row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.headerContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.65f)) {
                        Text(
                            text = stringResource(R.string.odds_comp_avg_row),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onHeader
                        )
                        Text(
                            text = stringResource(
                                R.string.odds_comp_margin,
                                MonBetFormatter.formatMargin(match.impliedMarginPercent)
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = colors.accentLime
                        )
                    }
                    listOf(0, 1, 2).forEach { idx ->
                        val v = match.odds.getOrNull(idx) ?: 0.0
                        Text(
                            text = if (idx == 1 && (!match.hasDrawMarket || v < 1.01)) "-" else MonBetFormatter.formatOdd(v),
                            style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                            color = colors.onHeader,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmakerComparisonRow(
    quote: BookmakerOdds,
    hasDrawMarket: Boolean,
    selectedOutcomeIndex: Int?,
    onPickOdd: (Int, Double) -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bookmaker_row_${quote.bookmakerKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(modifier = Modifier.weight(1.65f)) {
                Text(
                    text = quote.bookmakerName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = quote.regionTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.odds_comp_margin,
                            MonBetFormatter.formatMargin(quote.impliedMarginPercent)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ComparisonOddCell(
                odd = quote.odds.getOrNull(0) ?: 0.0,
                isBest = quote.isBest1,
                isSelected = selectedOutcomeIndex == 0,
                enabled = (quote.odds.getOrNull(0) ?: 0.0) >= 1.01,
                onClick = { onPickOdd(0, quote.odds[0]) },
                modifier = Modifier.weight(1f)
            )
            ComparisonOddCell(
                odd = quote.odds.getOrNull(1) ?: 0.0,
                isBest = quote.isBestN,
                isSelected = selectedOutcomeIndex == 1,
                enabled = hasDrawMarket && (quote.odds.getOrNull(1) ?: 0.0) >= 1.01,
                onClick = { onPickOdd(1, quote.odds[1]) },
                modifier = Modifier.weight(1f)
            )
            ComparisonOddCell(
                odd = quote.odds.getOrNull(2) ?: 0.0,
                isBest = quote.isBest2,
                isSelected = selectedOutcomeIndex == 2,
                enabled = (quote.odds.getOrNull(2) ?: 0.0) >= 1.01,
                onClick = { onPickOdd(2, quote.odds[2]) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ComparisonOddCell(
    odd: Double,
    isBest: Boolean,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        isBest -> colors.accentLime
        isSelected -> colors.headerContainer
        else -> colors.oddBgUnselected
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        isBest -> colors.onAccentLime
        isSelected -> colors.accentLime
        else -> colors.oddTextUnselected
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (enabled) MonBetFormatter.formatOdd(odd) else "-",
                style = OddsNumberTextStyle.copy(fontSize = 13.sp),
                fontWeight = if (isBest) FontWeight.Black else FontWeight.Bold,
                color = fg
            )
            if (enabled && isBest) {
                Text(
                    text = stringResource(R.string.odds_comp_best_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.onAccentLime,
                    maxLines = 1
                )
            }
        }
    }
}
