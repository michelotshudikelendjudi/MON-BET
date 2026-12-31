package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Currency
import com.example.model.DemoAuthMode
import com.example.model.DemoUserProfile
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenMid
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OutfitFontFamily

@Composable
fun TopBrandBar(
    selectedCurrency: Currency,
    userProfile: DemoUserProfile,
    onCurrencySelected: (Currency) -> Unit,
    onOpenAuth: (DemoAuthMode) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.headerContainer,
        shadowElevation = 4.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ForestGreen, ForestGreenMid, ForestGreen)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val isWide = maxWidth >= 560.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BrandLogo()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyDropdownChip(
                            selectedCurrency = selectedCurrency,
                            onCurrencySelected = onCurrencySelected
                        )
                        if (userProfile.isRegistered) {
                            ProfileChip(profile = userProfile, onClick = onOpenProfile)
                        } else {
                            AuthButtons(onOpenAuth = onOpenAuth, fillWidth = false)
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_open_settings),
                                tint = colors.onHeader
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BrandLogo()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyDropdownChip(
                                selectedCurrency = selectedCurrency,
                                onCurrencySelected = onCurrencySelected
                            )
                            if (userProfile.isRegistered) {
                                ProfileChip(profile = userProfile, onClick = onOpenProfile)
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_open_settings),
                                    tint = colors.onHeader
                                )
                            }
                        }
                    }
                    if (!userProfile.isRegistered) {
                        AuthButtons(onOpenAuth = onOpenAuth, fillWidth = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandLogo() {
    val colors = MonBetThemeDefaults.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("brand_logo")
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accentLime),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsSoccer,
                contentDescription = stringResource(R.string.cd_brand_logo),
                tint = colors.onAccentLime,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.brand_mon),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.sp,
                color = colors.onHeader
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.brand_bet),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.sp,
                color = colors.accentLime
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ErrorRed
            ) {
                Text(
                    text = stringResource(R.string.badge_18_plus),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileChip(
    profile: DemoUserProfile,
    onClick: () -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.accentLime.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, colors.accentLime.copy(alpha = 0.65f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("header_profile_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = profile.country.flagEmoji, fontSize = 15.sp)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = profile.country.dialCode,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.accentLime,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CurrencyDropdownChip(
    selectedCurrency: Currency,
    onCurrencySelected: (Currency) -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("currency_selector")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(selectedCurrency.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onHeader
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(
                        R.string.cd_currency_selector,
                        selectedCurrency.code
                    ),
                    tint = colors.accentLime,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            Currency.entries.forEach { currency ->
                val isSelected = currency == selectedCurrency
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(currency.labelRes),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    },
                    onClick = {
                        onCurrencySelected(currency)
                        expanded = false
                    },
                    modifier = Modifier.testTag("currency_option_${currency.code.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun AuthButtons(
    onOpenAuth: (DemoAuthMode) -> Unit,
    fillWidth: Boolean
) {
    val colors = MonBetThemeDefaults.colors

    Row(
        modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { onOpenAuth(DemoAuthMode.LOGIN) },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = ForestGreen
            ),
            border = BorderStroke(1.dp, Color.White),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = (if (fillWidth) Modifier.weight(1f) else Modifier)
                .heightIn(min = 48.dp)
                .testTag("login_button")
        ) {
            Text(
                text = stringResource(R.string.action_login),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }

        Button(
            onClick = { onOpenAuth(DemoAuthMode.REGISTER) },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentLime,
                contentColor = colors.onAccentLime
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = (if (fillWidth) Modifier.weight(1f) else Modifier)
                .heightIn(min = 48.dp)
                .testTag("register_button")
        ) {
            Text(
                text = stringResource(R.string.action_register),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}
