package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MatchItem
import com.example.model.MatchScope
import com.example.model.OutcomeOption
import com.example.model.SportCategory
import com.example.ui.MonBetFormatter
import com.example.ui.theme.BasketballAccent
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FootballAccent
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle
import com.example.ui.theme.TeamAwayBg
import com.example.ui.theme.TeamHomeBg
import com.example.ui.theme.TennisAccent
import com.example.ui.theme.VolleyballAccent

@Composable
fun MatchCard(
    match: MatchItem,
    selectedOutcomeIndex: Int?,
    isFavorite: Boolean = false,
    onToggleFavorite: (Int) -> Unit = {},
    onCompareOdds: (MatchItem) -> Unit = {},
    onSelectOdd: (MatchItem, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val sportLabel = stringResource(match.sport.labelRes)
    val sportAccent = match.sport.accentColor()
    val isInternational = match.scope == MatchScope.INTERNATIONAL

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_card_${match.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                selectedOutcomeIndex != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                match.isLive -> ErrorRed.copy(alpha = 0.35f)
                else -> colors.cardBorder
            }
        ),
        shadowElevation = if (selectedOutcomeIndex != null) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top metadata row: sport pill + scope badge + live/kickoff
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = sportAccent.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = match.sport.iconVector(),
                                contentDescription = stringResource(R.string.cd_sport_icon, sportLabel),
                                tint = sportAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = sportLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = sportAccent,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isInternational) {
                            Color(0xFF1D5D8C).copy(alpha = 0.12f)
                        } else {
                            colors.headerContainer.copy(alpha = 0.10f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = if (isInternational) Color(0xFF1D5D8C) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = match.countryLabel.ifEmpty {
                                    stringResource(
                                        if (isInternational) R.string.scope_international else R.string.scope_national
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (isInternational) Color(0xFF1D5D8C) else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                if (match.isLive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ErrorRed
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = "${match.liveMinute ?: 45}'",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = match.kickoffLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { onToggleFavorite(match.id) },
                    modifier = Modifier.testTag("favorite_match_${match.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = stringResource(
                            R.string.cd_toggle_favorite,
                            "${match.homeTeam} - ${match.awayTeam}"
                        ),
                        tint = if (isFavorite) Color(0xFFF5B700) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = match.leagueLabelOverride ?: stringResource(match.leagueRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Teams matchup row with monogram badges & score/VS pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TeamBadgeBlock(
                    initials = match.homeInitials,
                    name = match.homeTeam,
                    badgeColor = TeamHomeBg,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (match.isLive) colors.headerContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = if (match.isLive && match.liveScore != null) {
                            match.liveScore
                        } else {
                            stringResource(R.string.match_vs)
                        },
                        style = if (match.isLive) {
                            OddsNumberTextStyle.copy(fontSize = 13.sp)
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = if (match.isLive) colors.accentLime else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                TeamBadgeBlock(
                    initials = match.awayInitials,
                    name = match.awayTeam,
                    badgeColor = TeamAwayBg,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1 / (N) / 2 odds selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                match.odds.forEachIndexed { index, oddValue ->
                    if (index == 1 && (!match.hasDrawMarket || oddValue < 1.01)) {
                        return@forEachIndexed
                    }
                    val option = OutcomeOption.fromIndex(index)
                    val previousOdd = match.previousOdds.getOrNull(index) ?: oddValue
                    val trend = when {
                        oddValue > previousOdd + 0.001 -> 1
                        oddValue < previousOdd - 0.001 -> -1
                        else -> 0
                    }
                    val outcomeDescription = when (option) {
                        OutcomeOption.HOME -> stringResource(R.string.odd_desc_1, match.homeTeam)
                        OutcomeOption.DRAW -> stringResource(R.string.odd_desc_n)
                        OutcomeOption.AWAY -> stringResource(R.string.odd_desc_2, match.awayTeam)
                    }
                    OddSelectionButton(
                        pickLabel = option.code,
                        oddValue = oddValue,
                        trend = trend,
                        isSelected = selectedOutcomeIndex == index,
                        accessibilityLabel = "$outcomeDescription, ${MonBetFormatter.formatOdd(oddValue)}",
                        onClick = { onSelectOdd(match, index) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("odd_btn_${match.id}_${option.code}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Implied margin / integrity indicator + multi-bookmaker comparison button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.odds_verified_badge,
                            MonBetFormatter.formatMargin(match.impliedMarginPercent)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(
                    onClick = { onCompareOdds(match) },
                    modifier = Modifier.testTag("compare_odds_${match.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            R.string.action_compare_odds,
                            match.resolvedBookmakerOdds.size
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamBadgeBlock(
    initials: String,
    name: String,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OddSelectionButton(
    pickLabel: String,
    oddValue: Double,
    trend: Int,
    isSelected: Boolean,
    accessibilityLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) colors.oddBgSelected else colors.oddBgUnselected,
        animationSpec = tween(durationMillis = 160),
        label = "odd_bg"
    )
    val valueColor by animateColorAsState(
        targetValue = if (isSelected) colors.oddTextSelected else colors.oddTextUnselected,
        animationSpec = tween(durationMillis = 160),
        label = "odd_fg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (colors.oddBgSelected == colors.accentLime) {
                colors.onAccentLime.copy(alpha = 0.85f)
            } else {
                colors.accentLime
            }
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 160),
        label = "odd_pick_label"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "odd_scale"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) colors.oddBgSelected else colors.oddBorderUnselected
        ),
        modifier = modifier
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = accessibilityLabel
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = pickLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = labelColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = MonBetFormatter.formatOdd(oddValue),
                    style = OddsNumberTextStyle,
                    color = valueColor
                )
                if (trend != 0) {
                    Text(
                        text = if (trend > 0) "▲" else "▼",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = if (trend > 0) Color(0xFF2E9E47) else ErrorRed
                    )
                }
            }
        }
    }
}

private fun SportCategory.accentColor(): Color = when (this) {
    SportCategory.ALL -> FootballAccent
    SportCategory.FOOTBALL -> FootballAccent
    SportCategory.BASKETBALL -> BasketballAccent
    SportCategory.TENNIS -> TennisAccent
    SportCategory.VOLLEYBALL -> VolleyballAccent
    SportCategory.HANDBALL -> Color(0xFF8C4A1D)
    SportCategory.RUGBY -> Color(0xFF285C3A)
    SportCategory.HOCKEY -> Color(0xFF1A5276)
    SportCategory.ESPORTS -> Color(0xFF5B3F9E)
}
