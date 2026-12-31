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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.PasswordStrength
import com.example.data.PinSecurityHelper
import com.example.model.CountryDirectory
import com.example.model.DemoAuthMode
import com.example.model.PromoCodeHelper
import com.example.model.SimulationResult
import com.example.ui.MonBetFormatter
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle
import com.example.ui.theme.PayoutNumberTextStyle

@Composable
fun DemoAuthDialog(
    mode: DemoAuthMode,
    selectedCountryIso: String,
    initialPromoCode: String,
    lockedOutSeconds: Int,
    isSubmitting: Boolean,
    onOpenCountryPicker: () -> Unit,
    onSubmitAuth: (
        mode: DemoAuthMode,
        countryIso: String,
        rawPhone: String,
        passwordChars: CharArray,
        rawPromoOrLink: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    val country = remember(selectedCountryIso) { CountryDirectory.findByIso(selectedCountryIso) }

    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var promoInput by remember { mutableStateOf(initialPromoCode) }
    var ageConfirmed by remember { mutableStateOf(true) }
    var errorPair by remember { mutableStateOf<Pair<Int, String?>?>(null) }
    var serverErrorMessage by remember { mutableStateOf<String?>(null) }

    val extractedPromo = remember(promoInput) { PromoCodeHelper.extractPromoCode(promoInput) }
    val passwordStrength = remember(password) { PinSecurityHelper.evaluatePasswordStrength(password) }
    val isLockedOut = mode == DemoAuthMode.LOGIN && lockedOutSeconds > 0

    val dismissSafely = {
        password = ""
        confirmPassword = ""
        onDismiss()
    }

    Dialog(
        onDismissRequest = dismissSafely,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("demo_auth_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(mode.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = dismissSafely,
                        modifier = Modifier.testTag("close_auth_dialog_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.noticeBg,
                    border = BorderStroke(1.dp, colors.noticeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.modal_demo_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.noticeText,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Country dial code picker trigger
                Text(
                    text = stringResource(R.string.auth_country_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onOpenCountryPicker,
                    shape = RoundedCornerShape(12.dp),
                    color = colors.chipUnselectedBg,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("auth_country_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = country.flagEmoji, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = country.nameFr,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = country.dialCode,
                            style = OddsNumberTextStyle.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_country_picker),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.auth_wallets_preview,
                            country.wallets.joinToString(", ") { it.name }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Phone number input
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { ch -> ch.isDigit() || ch == ' ' }.take(15)
                        errorPair = null
                    },
                    label = { Text(stringResource(R.string.auth_phone_label)) },
                    placeholder = { Text(stringResource(R.string.auth_phone_placeholder)) },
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_phone_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Secure password input
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it.take(64)
                        errorPair = null
                    },
                    label = { Text(stringResource(R.string.auth_password_label)) },
                    placeholder = { Text(stringResource(R.string.auth_password_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("auth_password_visibility_toggle")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    supportingText = if (mode == DemoAuthMode.REGISTER) {
                        {
                            Text(
                                text = stringResource(R.string.auth_password_hint),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    } else null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )

                // Password strength indicator & confirmation (registration only)
                if (mode == DemoAuthMode.REGISTER) {
                    if (password.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val (progress, barColor, labelRes) = when (passwordStrength) {
                            PasswordStrength.WEAK -> Triple(0.33f, MaterialTheme.colorScheme.error, R.string.auth_password_strength_weak)
                            PasswordStrength.MEDIUM -> Triple(0.66f, Color(0xFFD98A1C), R.string.auth_password_strength_medium)
                            PasswordStrength.STRONG -> Triple(1.0f, MaterialTheme.colorScheme.primary, R.string.auth_password_strength_strong)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = barColor,
                                trackColor = colors.chipUnselectedBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = barColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it.take(64)
                            errorPair = null
                        },
                        label = { Text(stringResource(R.string.auth_password_confirm_label)) },
                        placeholder = { Text(stringResource(R.string.auth_password_confirm_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = stringResource(R.string.cd_toggle_password),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_confirm_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = { promoInput = it },
                        label = { Text(stringResource(R.string.auth_promo_label)) },
                        placeholder = { Text(stringResource(R.string.auth_promo_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_promo_input")
                    )

                    if (extractedPromo.length >= 3) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.accentLime.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, colors.accentLime)
                        ) {
                            Text(
                                text = stringResource(R.string.auth_promo_applied, extractedPromo),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mandatory 18+ confirmation checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            ageConfirmed = !ageConfirmed
                            errorPair = null
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = ageConfirmed,
                        onCheckedChange = {
                            ageConfirmed = it
                            errorPair = null
                        },
                        modifier = Modifier.testTag("auth_age_checkbox")
                    )
                    Text(
                        text = stringResource(R.string.auth_age_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val activeLocalError = if (isLockedOut) {
                    R.string.auth_error_login_locked to lockedOutSeconds.toString()
                } else {
                    errorPair
                }
                val displayedError = when {
                    isLockedOut -> stringResource(R.string.auth_error_login_locked, lockedOutSeconds.toString())
                    serverErrorMessage != null -> serverErrorMessage
                    activeLocalError != null -> {
                        val (resId, arg) = activeLocalError
                        if (arg != null) stringResource(resId, arg) else stringResource(resId)
                    }
                    else -> null
                }
                displayedError?.let { text ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("auth_error_text")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        serverErrorMessage = null
                        val digits = phone.filter { it.isDigit() }
                        when {
                            isLockedOut -> errorPair = R.string.auth_error_login_locked to lockedOutSeconds.toString()
                            digits.length < 6 -> errorPair = R.string.auth_error_phone to null
                            !ageConfirmed -> errorPair = R.string.auth_error_age to null
                            mode == DemoAuthMode.REGISTER && !PinSecurityHelper.meetsPasswordPolicy(password) ->
                                errorPair = R.string.auth_error_password_policy to null
                            mode == DemoAuthMode.REGISTER && password != confirmPassword ->
                                errorPair = R.string.auth_error_password_mismatch to null
                            mode == DemoAuthMode.LOGIN && password.isEmpty() ->
                                errorPair = R.string.auth_error_password_policy to null
                            else -> {
                                errorPair = null
                                val chars = password.toCharArray()
                                onSubmitAuth(
                                    mode,
                                    country.iso,
                                    digits,
                                    chars,
                                    promoInput,
                                    { msg ->
                                        serverErrorMessage = msg
                                        password = ""
                                    },
                                    {
                                        password = ""
                                        confirmPassword = ""
                                    }
                                )
                            }
                        }
                    },
                    enabled = !isLockedOut && !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccentLime
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("auth_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.onAccentLime
                        )
                    } else {
                        Text(
                            text = stringResource(
                                if (mode == DemoAuthMode.REGISTER) R.string.auth_submit_register
                                else R.string.auth_submit_login
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SimulationResultDialog(
    result: SimulationResult,
    onKeepEditing: () -> Unit,
    onNewSimulation: () -> Unit
) {
    val colors = MonBetThemeDefaults.colors

    Dialog(onDismissRequest = onKeepEditing) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("simulation_result_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(colors.headerContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.simulation_success_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.simulation_success_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.chipUnselectedBg,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryLine(
                            label = stringResource(R.string.simulation_summary_selections),
                            value = result.selectionCount.toString()
                        )
                        SummaryLine(
                            label = stringResource(R.string.simulation_summary_combined),
                            value = MonBetFormatter.formatOdd(result.combinedOdds),
                            isMono = true
                        )
                        SummaryLine(
                            label = stringResource(R.string.simulation_summary_stake),
                            value = MonBetFormatter.formatCurrency(result.stakeAmount, result.currency),
                            isMono = true
                        )
                        HorizontalDivider(color = colors.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.simulation_summary_gain),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = MonBetFormatter.formatCurrency(result.potentialGain, result.currency),
                                style = PayoutNumberTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onKeepEditing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("keep_editing_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_keep_editing),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onNewSimulation,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccentLime
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("new_simulation_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_clear_slip),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    isMono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (isMono) OddsNumberTextStyle else MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
