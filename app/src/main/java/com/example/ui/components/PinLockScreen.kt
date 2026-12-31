package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PinFlowMode
import com.example.ui.theme.MonBetThemeDefaults

@Composable
fun PinLockScreen(
    mode: PinFlowMode,
    remainingAttempts: Int,
    lockedOutSeconds: Int,
    onSubmitPin: (String) -> Boolean,
    onCancel: () -> Unit
) {
    val extended = MonBetThemeDefaults.colors
    var digits by remember(mode) { mutableStateOf("") }
    var firstSetupPin by remember(mode) { mutableStateOf<String?>(null) }
    var errorMessage by remember(mode) { mutableStateOf<String?>(null) }

    val isSetupConfirmStep = mode == PinFlowMode.SETUP_NEW && firstSetupPin != null
    val canCancel = mode != PinFlowMode.UNLOCK_APP
    val isLockedOut = lockedOutSeconds > 0 && mode != PinFlowMode.SETUP_NEW

    BackHandler(enabled = canCancel) {
        onCancel()
    }

    val titleText = when {
        mode == PinFlowMode.UNLOCK_APP -> stringResource(R.string.pin_unlock_title)
        mode == PinFlowMode.SETUP_NEW && !isSetupConfirmStep -> stringResource(R.string.pin_setup_title)
        mode == PinFlowMode.SETUP_NEW && isSetupConfirmStep -> stringResource(R.string.pin_confirm_title)
        mode == PinFlowMode.DISABLE_EXISTING -> stringResource(R.string.pin_disable_title)
        mode == PinFlowMode.CONFIRM_DEPOSIT -> stringResource(R.string.pin_deposit_title)
        else -> stringResource(R.string.pin_withdraw_title)
    }

    val subtitleText = when {
        mode == PinFlowMode.UNLOCK_APP -> stringResource(R.string.pin_unlock_subtitle)
        mode == PinFlowMode.SETUP_NEW && !isSetupConfirmStep -> stringResource(R.string.pin_setup_subtitle)
        mode == PinFlowMode.SETUP_NEW && isSetupConfirmStep -> stringResource(R.string.pin_confirm_subtitle)
        mode == PinFlowMode.DISABLE_EXISTING -> stringResource(R.string.pin_disable_subtitle)
        mode == PinFlowMode.CONFIRM_DEPOSIT -> stringResource(R.string.pin_deposit_subtitle)
        else -> stringResource(R.string.pin_withdraw_subtitle)
    }

    val mismatchError = stringResource(R.string.pin_error_mismatch)
    val wrongPinError = stringResource(R.string.pin_error_wrong, (remainingAttempts - 1).coerceAtLeast(0))

    fun handleDigit(digit: String) {
        if (isLockedOut || digits.length >= 4) return
        errorMessage = null
        val next = digits + digit
        digits = next

        if (next.length == 4) {
            when {
                mode == PinFlowMode.SETUP_NEW && firstSetupPin == null -> {
                    firstSetupPin = next
                    digits = ""
                }
                mode == PinFlowMode.SETUP_NEW && firstSetupPin != null -> {
                    if (next == firstSetupPin) {
                        onSubmitPin(next)
                    } else {
                        errorMessage = mismatchError
                        firstSetupPin = null
                        digits = ""
                    }
                }
                else -> {
                    val ok = onSubmitPin(next)
                    if (!ok) {
                        errorMessage = wrongPinError
                        digits = ""
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pin_lock_screen"),
        color = extended.headerContainer
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(extended.accentLime.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mode == PinFlowMode.SETUP_NEW) {
                            Icons.Rounded.Security
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = extended.accentLime,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = extended.onHeader,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extended.onHeader.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // 4-digit PIN dots indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val filled = index < digits.length
                        val dotColor by animateColorAsState(
                            targetValue = if (filled) extended.accentLime else extended.onHeader.copy(alpha = 0.25f),
                            animationSpec = tween(140),
                            label = "pinDot"
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = 1.5.dp,
                                    color = if (filled) extended.accentLime else extended.onHeader.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier.height(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLockedOut -> {
                            Text(
                                text = stringResource(R.string.pin_error_locked, lockedOutSeconds),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("pin_lockout_text")
                            )
                        }
                        errorMessage != null -> {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("pin_error_text")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Numeric keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { digit ->
                                PinKeyButton(
                                    label = digit,
                                    enabled = !isLockedOut,
                                    onClick = { handleDigit(digit) },
                                    modifier = Modifier.testTag("pin_key_$digit")
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (canCancel) {
                                TextButton(
                                    onClick = onCancel,
                                    modifier = Modifier.testTag("pin_cancel_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.pin_cancel),
                                        color = extended.accentLime,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                        PinKeyButton(
                            label = "0",
                            enabled = !isLockedOut,
                            onClick = { handleDigit("0") },
                            modifier = Modifier.testTag("pin_key_0")
                        )
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isLockedOut && digits.isNotEmpty()) {
                                    digits = digits.dropLast(1)
                                    errorMessage = null
                                }
                                .testTag("pin_key_backspace"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = stringResource(R.string.pin_cancel),
                                tint = if (digits.isNotEmpty() && !isLockedOut) {
                                    extended.onHeader
                                } else {
                                    extended.onHeader.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MonBetThemeDefaults.colors
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(extended.onHeader.copy(alpha = if (enabled) 0.12f else 0.05f))
            .border(
                width = 1.dp,
                color = extended.onHeader.copy(alpha = 0.22f),
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = extended.onHeader.copy(alpha = if (enabled) 1f else 0.4f)
        )
    }
}
