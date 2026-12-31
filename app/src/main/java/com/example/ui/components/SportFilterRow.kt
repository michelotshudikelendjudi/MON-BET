package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsHandball
import androidx.compose.material.icons.rounded.SportsHockey
import androidx.compose.material.icons.rounded.SportsRugby
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.SportsVolleyball
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SportCategory
import com.example.ui.theme.MonBetThemeDefaults

@Composable
fun SportFilterRow(
    selectedSport: SportCategory,
    onSelectSport: (SportCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.filterBarBg
    ) {
        Column {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = SportCategory.entries,
                    key = { it.name }
                ) { sport ->
                    val isSelected = sport == selectedSport
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) colors.headerContainer else colors.chipUnselectedBg,
                        animationSpec = tween(durationMillis = 180),
                        label = "sport_chip_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) colors.onHeader else MaterialTheme.colorScheme.onSurface,
                        animationSpec = tween(durationMillis = 180),
                        label = "sport_chip_fg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) colors.accentLime else MaterialTheme.colorScheme.primary,
                        animationSpec = tween(durationMillis = 180),
                        label = "sport_chip_icon"
                    )
                    val borderColor = if (isSelected) colors.headerContainer else colors.cardBorder
                    val label = stringResource(sport.labelRes)

                    Surface(
                        onClick = { onSelectSport(sport) },
                        shape = RoundedCornerShape(12.dp),
                        color = containerColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sport_filter_${sport.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = sport.iconVector(),
                                contentDescription = stringResource(R.string.cd_sport_icon, label),
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.cardBorder)
        }
    }
}

fun SportCategory.iconVector(): ImageVector = when (this) {
    SportCategory.ALL -> Icons.Rounded.Star
    SportCategory.FOOTBALL -> Icons.Rounded.SportsSoccer
    SportCategory.BASKETBALL -> Icons.Rounded.SportsBasketball
    SportCategory.TENNIS -> Icons.Rounded.SportsTennis
    SportCategory.VOLLEYBALL -> Icons.Rounded.SportsVolleyball
    SportCategory.HANDBALL -> Icons.Rounded.SportsHandball
    SportCategory.RUGBY -> Icons.Rounded.SportsRugby
    SportCategory.HOCKEY -> Icons.Rounded.SportsHockey
    SportCategory.ESPORTS -> Icons.Rounded.SportsEsports
}
