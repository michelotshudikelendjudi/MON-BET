package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameSection
import com.example.model.MatchFixtures
import com.example.model.MonBetUiState
import com.example.model.OutcomeOption
import com.example.ui.MonBetFormatter
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenBright
import com.example.ui.theme.MonBetThemeDefaults
import com.example.ui.theme.OddsNumberTextStyle
import com.example.ui.theme.PayoutNumberTextStyle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

@Composable
fun GamesScreen(
    uiState: MonBetUiState,
    onDebitStake: (gameName: String, stake: Double) -> Boolean,
    onCreditWin: (gameName: String, amount: Double) -> Unit,
    onRefundStake: (gameName: String, stake: Double) -> Unit = { _, _ -> },
    onSubmitJackpot: (Map<Int, Int>) -> Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    var activeSection by remember { mutableStateOf(GameSection.CRASH) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("games_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.games_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.games_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "balance_pill") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.headerContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.wallet_balance_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = MonBetFormatter.formatMoney(
                            uiState.activeBalance,
                            uiState.selectedCurrency,
                            uiState.hideBalances
                        ),
                        style = PayoutNumberTextStyle.copy(fontSize = 18.sp),
                        color = colors.accentLime
                    )
                }
            }
        }

        // Section selector pills
        item(key = "game_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameSection.entries.forEach { section ->
                    val selected = section == activeSection
                    val icon = when (section) {
                        GameSection.CRASH -> Icons.Rounded.RocketLaunch
                        GameSection.JACKPOT -> Icons.Rounded.EmojiEvents
                        GameSection.VIRTUAL -> Icons.Rounded.SportsSoccer
                    }
                    Surface(
                        onClick = { activeSection = section },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.headerContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.accentLime else colors.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("game_tab_${section.name.lowercase()}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) colors.accentLime else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(section.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item(key = "active_game") {
            when (activeSection) {
                GameSection.CRASH -> CrashDemoGameCard(
                    uiState = uiState,
                    onDebitStake = onDebitStake,
                    onCreditWin = onCreditWin,
                    onRefundStake = onRefundStake
                )

                GameSection.JACKPOT -> JackpotGridCard(
                    uiState = uiState,
                    onSubmitJackpot = onSubmitJackpot
                )

                GameSection.VIRTUAL -> VirtualFootballCard(
                    uiState = uiState,
                    onDebitStake = onDebitStake,
                    onCreditWin = onCreditWin
                )
            }
        }
    }
}

@Composable
private fun CrashDemoGameCard(
    uiState: MonBetUiState,
    onDebitStake: (String, Double) -> Boolean,
    onCreditWin: (String, Double) -> Unit,
    onRefundStake: (String, Double) -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    val defaultStake = uiState.selectedCurrency.quickStakes.first().toDouble()
    var stakeAmount by remember(uiState.selectedCurrency) { mutableDoubleStateOf(defaultStake) }
    var isRunning by remember { mutableStateOf(false) }
    var multiplier by remember { mutableDoubleStateOf(1.0) }
    var crashPoint by remember { mutableDoubleStateOf(2.5) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isCrashed by remember { mutableStateOf(false) }
    var isCashedOut by remember { mutableStateOf(false) }

    val latestRunning by rememberUpdatedState(isRunning)
    val latestCashedOut by rememberUpdatedState(isCashedOut)
    val latestCrashed by rememberUpdatedState(isCrashed)
    val latestStake by rememberUpdatedState(stakeAmount)
    val latestRefund by rememberUpdatedState(onRefundStake)

    DisposableEffect(Unit) {
        onDispose {
            if (latestRunning && !latestCashedOut && !latestCrashed && latestStake > 0.0) {
                latestRefund("Multiplicateur", latestStake)
            }
        }
    }

    val readyLabel = stringResource(R.string.crash_status_ready)
    val cashedTemplate = stringResource(R.string.crash_status_cashed)
    val crashedTemplate = stringResource(R.string.crash_status_crashed)

    LaunchedEffect(isRunning) {
        if (isRunning) {
            while (isRunning) {
                delay(65L)
                val next = multiplier + 0.03 + (multiplier * 0.015)
                if (next >= crashPoint) {
                    multiplier = crashPoint
                    isRunning = false
                    isCrashed = true
                    statusMessage = String.format(
                        Locale.FRANCE,
                        crashedTemplate,
                        String.format(Locale.US, "%.2f", crashPoint)
                    )
                } else {
                    multiplier = next
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("crash_game_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.crash_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.crash_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Multiplier curve visual canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(
                        Brush.verticalGradient(listOf(ForestGreen, Color(0xFF091C13))),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val progress = ((multiplier - 1.0) / 4.0).coerceIn(0.0, 1.0).toFloat()
                    val curvePath = Path().apply {
                        moveTo(0f, size.height)
                        val endX = size.width * progress
                        val endY = size.height * (1f - (progress * 0.85f))
                        quadraticTo(
                            endX * 0.55f,
                            size.height,
                            endX,
                            endY
                        )
                    }
                    val lineColor = if (isCrashed) ErrorRed else ElectricLime
                    drawPath(
                        path = curvePath,
                        color = lineColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    val dotX = size.width * progress
                    val dotY = size.height * (1f - (progress * 0.85f))
                    drawCircle(
                        color = lineColor,
                        radius = 10f,
                        center = Offset(dotX, dotY)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${String.format(Locale.US, "%.2f", multiplier)}x",
                        style = PayoutNumberTextStyle.copy(fontSize = 38.sp),
                        color = when {
                            isCrashed -> ErrorRed
                            isCashedOut -> ElectricLime
                            else -> Color.White
                        }
                    )
                    Text(
                        text = when {
                            isRunning -> stringResource(R.string.crash_status_running)
                            else -> statusMessage ?: readyLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick stake selector (starts at 500 CDF)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                uiState.selectedCurrency.quickStakes.forEach { preset ->
                    val selected = stakeAmount == preset.toDouble()
                    Surface(
                        onClick = { if (!isRunning) stakeAmount = preset.toDouble() },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.headerContainer else colors.chipUnselectedBg,
                        border = BorderStroke(1.dp, if (selected) colors.headerContainer else colors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = MonBetFormatter.formatQuickStake(preset),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) colors.accentLime else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isRunning) {
                Button(
                    onClick = {
                        isRunning = false
                        isCashedOut = true
                        val payout = stakeAmount * multiplier
                        onCreditWin("Multiplicateur", payout)
                        statusMessage = String.format(
                            Locale.FRANCE,
                            cashedTemplate,
                            String.format(Locale.US, "%.2f", multiplier),
                            MonBetFormatter.formatCurrency(payout, uiState.selectedCurrency)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccentLime
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("crash_cashout_btn")
                ) {
                    Text(
                        text = "${stringResource(R.string.action_cashout)} (${
                            MonBetFormatter.formatCurrency(stakeAmount * multiplier, uiState.selectedCurrency)
                        })",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Button(
                    onClick = {
                        if (onDebitStake("Multiplicateur", stakeAmount)) {
                            multiplier = 1.0
                            isCrashed = false
                            isCashedOut = false
                            statusMessage = null
                            // Balanced random crash curve between 1.15x and 5.20x
                            val r = Random.nextDouble()
                            crashPoint = when {
                                r < 0.25 -> Random.nextDouble(1.15, 1.55)
                                r < 0.72 -> Random.nextDouble(1.55, 2.85)
                                else -> Random.nextDouble(2.85, 5.20)
                            }
                            isRunning = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccentLime
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("crash_start_btn")
                ) {
                    Text(
                        text = stringResource(R.string.action_play_crash),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun JackpotGridCard(
    uiState: MonBetUiState,
    onSubmitJackpot: (Map<Int, Int>) -> Boolean
) {
    val colors = MonBetThemeDefaults.colors
    val fixtures = MatchFixtures.jackpotFixtures
    val picks = remember { mutableStateMapOf<Int, Int>() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("jackpot_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ForestGreen
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(listOf(ForestGreen, ForestGreenBright))
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.jackpot_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.jackpot_pool_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentLime
                        )
                    }
                    Text(
                        text = MonBetFormatter.formatCurrency(
                            uiState.selectedCurrency.jackpotPool,
                            uiState.selectedCurrency
                        ),
                        style = OddsNumberTextStyle.copy(fontSize = 15.sp),
                        color = colors.accentLime
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        R.string.jackpot_ticket_cost,
                        MonBetFormatter.formatCurrency(
                            uiState.selectedCurrency.jackpotCost,
                            uiState.selectedCurrency
                        )
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.jackpot_progress, picks.size, fixtures.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fixtures.forEach { match ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.chipUnselectedBg,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${match.homeTeam} vs ${match.awayTeam}",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutcomeOption.entries.forEach { opt ->
                                    val selected = picks[match.id] == opt.index
                                    Surface(
                                        onClick = { picks[match.id] = opt.index },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) colors.headerContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) colors.headerContainer else colors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = opt.code,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) colors.accentLime else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (onSubmitJackpot(picks.toMap())) {
                        picks.clear()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentLime,
                    contentColor = colors.onAccentLime
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("submit_jackpot_btn")
            ) {
                Text(
                    text = stringResource(R.string.action_submit_jackpot),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun VirtualFootballCard(
    uiState: MonBetUiState,
    onDebitStake: (String, Double) -> Boolean,
    onCreditWin: (String, Double) -> Unit
) {
    val colors = MonBetThemeDefaults.colors
    val stake = uiState.selectedCurrency.quickStakes.first().toDouble()
    var selectedPick by remember { mutableStateOf(0) }
    var lastResult by remember { mutableStateOf<String?>(null) }
    var lastScore by remember { mutableStateOf("0 - 0") }

    val winTemplate = stringResource(R.string.virtual_result_win)
    val lossTemplate = stringResource(R.string.virtual_result_loss)
    val virtualOdds = listOf(2.10, 3.10, 2.40)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("virtual_game_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.virtual_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.virtual_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ForestGreen
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Kinshasa Stars  VS  Lubumbashi Lions",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lastScore,
                        style = PayoutNumberTextStyle.copy(fontSize = 32.sp),
                        color = colors.accentLime
                    )
                    lastResult?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutcomeOption.entries.forEach { opt ->
                    val selected = selectedPick == opt.index
                    Surface(
                        onClick = { selectedPick = opt.index },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.headerContainer else colors.oddBgUnselected,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.headerContainer else colors.oddBorderUnselected
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = opt.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.accentLime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = MonBetFormatter.formatOdd(virtualOdds[opt.index]),
                                style = OddsNumberTextStyle.copy(fontSize = 14.sp),
                                color = if (selected) Color.White else colors.oddTextUnselected
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (onDebitStake("Virtuel", stake)) {
                        val homeGoals = Random.nextInt(0, 4)
                        val awayGoals = Random.nextInt(0, 4)
                        lastScore = "$homeGoals - $awayGoals"
                        val actual = when {
                            homeGoals > awayGoals -> 0
                            homeGoals == awayGoals -> 1
                            else -> 2
                        }
                        if (actual == selectedPick) {
                            val payout = stake * virtualOdds[selectedPick]
                            onCreditWin("Virtuel", payout)
                            lastResult = String.format(
                                Locale.FRANCE,
                                winTemplate,
                                homeGoals,
                                awayGoals,
                                MonBetFormatter.formatCurrency(payout, uiState.selectedCurrency)
                            )
                        } else {
                            lastResult = String.format(Locale.FRANCE, lossTemplate, homeGoals, awayGoals)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentLime,
                    contentColor = colors.onAccentLime
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("play_virtual_btn")
            ) {
                Text(
                    text = "${stringResource(R.string.action_play_virtual)} (${
                        MonBetFormatter.formatCurrency(stake, uiState.selectedCurrency)
                    })",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
