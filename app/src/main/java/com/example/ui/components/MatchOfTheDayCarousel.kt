package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MatchItem
import com.example.model.OutcomeOption
import com.example.ui.MonBetFormatter
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenBright
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle

@Composable
fun MatchOfTheDaySection(
    matches: List<MatchItem>,
    selectionMap: Map<Int, Int>,
    lastUpdatedLabel: String,
    onSelectOdd: (MatchItem, Int) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Whatshot,
                    contentDescription = null,
                    tint = Color(0xFFD96A1C),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = stringResource(R.string.motd_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.last_updated_label, lastUpdatedLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = onRefresh,
                shape = RoundedCornerShape(10.dp),
                color = colors.chipUnselectedBg,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("refresh_odds_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_odds),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_refresh),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(
                items = matches,
                key = { "motd_${it.id}" }
            ) { match ->
                MatchOfTheDayCard(
                    match = match,
                    selectedOutcomeIndex = selectionMap[match.id],
                    onSelectOdd = onSelectOdd
                )
            }
        }
    }
}

@Composable
private fun MatchOfTheDayCard(
    match: MatchItem,
    selectedOutcomeIndex: Int?,
    onSelectOdd: (MatchItem, Int) -> Unit
) {
    val colors = MonBetThemeDefaults.colors

    Surface(
        modifier = Modifier
            .width(292.dp)
            .testTag("motd_card_${match.id}"),
        shape = RoundedCornerShape(18.dp),
        color = ForestGreen,
        border = BorderStroke(1.dp, colors.accentLime.copy(alpha = 0.45f)),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(ForestGreen, ForestGreenBright.copy(alpha = 0.85f))
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.accentLime
                ) {
                    Text(
                        text = stringResource(R.string.motd_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Black,
                        color = colors.onAccentLime,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (match.isLive) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ErrorRed
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = "${match.liveScore ?: ""} • ${match.liveMinute ?: 45}'",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Text(
                        text = match.kickoffLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val leagueText = match.leagueLabelOverride ?: stringResource(match.leagueRes)
            val leagueHeader = if (match.countryLabel.isNotBlank() && !leagueText.contains(match.countryLabel, ignoreCase = true)) {
                "${match.countryLabel} · $leagueText"
            } else {
                leagueText
            }
            Text(
                text = leagueHeader,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentLime.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${match.homeTeam}  vs  ${match.awayTeam}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                match.odds.forEachIndexed { index, odd ->
                    if (index == 1 && (!match.hasDrawMarket || odd < 1.01)) {
                        return@forEachIndexed
                    }
                    val option = OutcomeOption.fromIndex(index)
                    val isSelected = selectedOutcomeIndex == index
                    Surface(
                        onClick = { onSelectOdd(match, index) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) colors.accentLime else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colors.accentLime else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = option.code,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isSelected) colors.onAccentLime.copy(alpha = 0.8f)
                                else Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = MonBetFormatter.formatOdd(odd),
                                style = OddsNumberTextStyle.copy(fontSize = 14.sp),
                                color = if (isSelected) colors.onAccentLime else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
