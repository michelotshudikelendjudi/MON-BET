package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WorldOddsStatus
import com.example.model.DemoAuthMode
import com.example.model.MonBetUiState
import com.example.ui.MonBetFormatter
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle

@Composable
fun ReferralScreen(
    uiState: MonBetUiState,
    onOpenCountryPicker: () -> Unit,
    onSavePhoneNumber: (String) -> Unit,
    onLogout: () -> Unit,
    onApplyPromo: (String) -> Boolean,
    onRefreshWorldOdds: () -> Unit,
    onOpenSettings: () -> Unit,
    onCopiedFeedback: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MonBetThemeDefaults.colors
    val profile = uiState.userProfile
    val shareMessage = stringResource(
        R.string.referral_share_text,
        profile.personalReferralCode,
        profile.referralLink
    )
    var promoField by remember { mutableStateOf("") }
    var phoneField by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("referral_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Account header card
        item(key = "account_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.headerContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = profile.country.flagEmoji, fontSize = 24.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.cloudUserDisplayName.ifBlank {
                                    stringResource(R.string.referral_account_title)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (uiState.cloudUserEmail.isNotBlank()) {
                                Text(
                                    text = uiState.cloudUserEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (profile.phoneNumber.isNotBlank()) {
                                    "${profile.formattedFullPhone} • ${profile.country.nameFr}"
                                } else {
                                    profile.country.nameFr
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.accentLime.copy(alpha = 0.28f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.badge_18_plus),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = ForestGreen
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Phone & country editor synced to Firebase profile
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenCountryPicker,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("referral_country_picker_btn")
                        ) {
                            Text(
                                text = "${profile.country.flagEmoji} ${profile.country.dialCode}",
                                style = OddsNumberTextStyle.copy(fontSize = 13.sp)
                            )
                        }
                        OutlinedTextField(
                            value = phoneField,
                            onValueChange = { phoneField = it.filter { ch -> ch.isDigit() }.take(15) },
                            placeholder = { Text(stringResource(R.string.auth_phone_placeholder)) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("referral_phone_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onSavePhoneNumber(phoneField) },
                        enabled = phoneField.length >= 6 && phoneField != profile.phoneNumber,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.headerContainer,
                            contentColor = colors.accentLime
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("referral_save_phone_btn")
                    ) {
                        Text(text = stringResource(R.string.firebase_phone_save_btn))
                    }

                    if (profile.usedPromoCode.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.chipUnselectedBg,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.referral_used_code_label, profile.usedPromoCode),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("referral_open_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_open_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("referral_logout_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_logout), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Personal Promo Code & Shareable Link Card
        item(key = "promo_share_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ForestGreen
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.referral_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.referral_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Promo Code Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.accentLime.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.referral_your_code),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = profile.personalReferralCode,
                                    style = OddsNumberTextStyle.copy(fontSize = 18.sp),
                                    color = colors.accentLime
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "Code promo", profile.personalReferralCode)
                                    onCopiedFeedback(R.string.referral_copied_code)
                                },
                                modifier = Modifier.testTag("copy_promo_code_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_code),
                                    tint = colors.accentLime
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Referral Link Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.referral_your_link),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = profile.referralLink,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "Lien parrainage", profile.referralLink)
                                    onCopiedFeedback(R.string.referral_copied_link)
                                },
                                modifier = Modifier.testTag("copy_referral_link_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_link),
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccentLime
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("share_referral_link_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_link),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_share),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStatTile(
                            label = stringResource(R.string.referral_stats_invited),
                            value = profile.invitedCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = stringResource(R.string.referral_stats_bonus),
                            value = MonBetFormatter.formatMoney(
                                uiState.activeBonusBalance,
                                uiState.selectedCurrency,
                                uiState.hideBalances
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Apply friend's promo code / link card
        item(key = "apply_promo_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.referral_apply_code_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = promoField,
                            onValueChange = { promoField = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.auth_promo_placeholder),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_promo_input")
                        )
                        Button(
                            onClick = {
                                if (onApplyPromo(promoField)) {
                                    promoField = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.headerContainer,
                                contentColor = colors.accentLime
                            ),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("apply_promo_btn")
                        ) {
                            Text(text = stringResource(R.string.action_confirm))
                        }
                    }
                }
            }
        }

        // How bonuses work card
        item(key = "how_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.referral_how_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.referral_how_1),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.referral_how_2),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.referral_how_3),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Firebase Cloud real-time sync status card
        item(key = "hosting_card") {
            val isSynced = uiState.isCloudAccountSynced
            val hasError = !uiState.cloudSyncError.isNullOrBlank()
            val statusLabel = when {
                hasError -> stringResource(R.string.firebase_status_error)
                isSynced -> stringResource(R.string.firebase_status_connected)
                else -> stringResource(R.string.firebase_status_syncing)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firebase_status_card"),
                shape = RoundedCornerShape(16.dp),
                color = if (isSynced && !hasError) colors.chipUnselectedBg else colors.noticeBg,
                border = BorderStroke(
                    1.dp,
                    if (isSynced && !hasError) MaterialTheme.colorScheme.secondary else colors.noticeBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.CloudQueue,
                            contentDescription = null,
                            tint = if (isSynced && !hasError) MaterialTheme.colorScheme.secondary else colors.noticeText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.firebase_status_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSynced && !hasError) MaterialTheme.colorScheme.onSurface else colors.noticeText
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSynced && !hasError) MaterialTheme.colorScheme.primary else colors.noticeText
                            )
                            if (uiState.cloudUserEmail.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.firebase_account_label, uiState.cloudUserEmail),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            uiState.cloudSyncError?.let { err ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.firebase_status_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSynced && !hasError) MaterialTheme.colorScheme.onSurfaceVariant else colors.noticeText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("firebase_sign_out_btn")
                    ) {
                        Text(text = stringResource(R.string.firebase_sign_out_btn))
                    }
                }
            }
        }

        // The Odds API worldwide live feed status card
        item(key = "world_odds_api_card") {
            val status = uiState.worldOddsStatus
            val statusText = when (status) {
                is WorldOddsStatus.NotConfigured -> stringResource(R.string.odds_api_not_configured)
                is WorldOddsStatus.Loading -> stringResource(R.string.odds_api_loading)
                is WorldOddsStatus.Connected -> stringResource(
                    R.string.odds_api_connected,
                    status.matchCount,
                    status.bookmakerCount
                )
                is WorldOddsStatus.Error -> status.message
            }
            val isLive = status is WorldOddsStatus.Connected

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("world_odds_api_card"),
                shape = RoundedCornerShape(16.dp),
                color = if (isLive) colors.chipUnselectedBg else colors.noticeBg,
                border = BorderStroke(
                    1.dp,
                    if (isLive) MaterialTheme.colorScheme.secondary else colors.noticeBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (isLive) MaterialTheme.colorScheme.secondary else colors.noticeText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.odds_api_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isLive) MaterialTheme.colorScheme.onSurface else colors.noticeText
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLive) MaterialTheme.colorScheme.primary else colors.noticeText
                            )
                            if (status is WorldOddsStatus.Connected && !status.remainingQuota.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.odds_api_quota, status.remainingQuota),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.odds_api_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLive) MaterialTheme.colorScheme.onSurfaceVariant else colors.noticeText
                            )
                        }
                    }
                    if (status !is WorldOddsStatus.NotConfigured) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRefreshWorldOdds,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sync_world_odds_btn")
                        ) {
                            Text(text = stringResource(R.string.odds_api_btn_sync))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.10f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = OddsNumberTextStyle.copy(fontSize = 15.sp),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
