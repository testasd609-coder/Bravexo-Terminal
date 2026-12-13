package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AuthAccountEntity
import com.example.domain.model.TradingSimulatorMode
import com.example.domain.model.WsConnectionState
import com.example.ui.components.BravexoMorphingLogo
import com.example.ui.components.GlassCard
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale

/**
 * Post-login 2-step Trading Mode Selector:
 * Step 1: Select either "Memecoin Trading (pumpfun based)" or "Normal Trading".
 * Step 2: Confirm via the dedicated launch button below to enter the selected simulator
 * (or display the Under Construction dialog for Normal Trading).
 */
@Composable
fun TradingModeSelectorScreen(
    activeAccount: AuthAccountEntity,
    solPriceUsd: Double,
    wsState: WsConnectionState,
    onEnterMemecoinSimulator: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedMode by remember { mutableStateOf<TradingSimulatorMode?>(null) }
    var showNormalUnavailableDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Identity Bar: Animated Bravexo Logo + User Account Badge + Logout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        BravexoBrandTeal.copy(alpha = 0.22f),
                                        BravexoMidnight
                                    )
                                )
                            )
                            .border(1.dp, BravexoBrandTeal.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        BravexoMorphingLogo(
                            modifier = Modifier.size(34.dp),
                            speedMultiplier = 1.0f,
                            glowIntensity = 1.05f
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@${activeAccount.username}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val roleAccent = if (activeAccount.isAdmin) BravexoWarnAmber else BravexoBrandTeal
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(roleAccent.copy(alpha = 0.16f))
                                    .border(0.8.dp, roleAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (activeAccount.isAdmin) "ADMIN" else "TRADER",
                                    style = MonoMetricSmall,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = roleAccent
                                )
                            }
                        }
                        Text(
                            text = activeAccount.email,
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            color = BravexoTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BravexoSellRose.copy(alpha = 0.12f))
                        .border(1.dp, BravexoSellRose.copy(alpha = 0.45f), CircleShape)
                        .testTag("mode_selector_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Wyloguj sie",
                        tint = BravexoSellRose,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Hero Header + 2-Step Verification Progress Indicator
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "BRAVEXO LAUNCHPAD",
                    style = MonoMetricSmall,
                    fontSize = 10.5.sp,
                    letterSpacing = 2.4.sp,
                    color = BravexoBrandTeal,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Wybierz symulator tradingu",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 26.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoTextPrimary
                )
                Text(
                    text = "Zaznacz jeden z modulow ponizej, a nastepnie potwierdz wejscie przyciskiem pod spodem.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BravexoTextSecondary
                )
            }

            // 2-Step Indicator Strip
            TwoStepModeProgressBar(selectedMode = selectedMode)

            // OPTION 1: Memecoin Trading (pumpfun based)
            TradingModeOptionCard(
                mode = TradingSimulatorMode.MEMECOIN_PUMPFUN,
                selected = selectedMode == TradingSimulatorMode.MEMECOIN_PUMPFUN,
                accentColor = BravexoBrandTeal,
                secondaryAccent = BravexoBrandBlue,
                icon = Icons.Rounded.RocketLaunch,
                badgeLabel = if (wsState == WsConnectionState.CONNECTED) {
                    "LIVE  •  SOL $${String.format(Locale.US, "%.2f", solPriceUsd)}"
                } else {
                    "PUMPFUN LIVE"
                },
                badgeColor = BravexoBuyGreen,
                showLiveDot = true,
                description = "Natywny symulator paper-tradingu memecoinow Solana na 100% prawdziwych danych live z Pump.fun i multi-launchpad.",
                featureTags = listOf(
                    Icons.Rounded.Radar to "Live Trenches",
                    Icons.Rounded.CandlestickChart to "OHLCV Chart",
                    Icons.Rounded.CurrencyExchange to "SOL / USDC Swap"
                ),
                testTag = "mode_option_memecoin",
                onSelect = { selectedMode = TradingSimulatorMode.MEMECOIN_PUMPFUN }
            )

            // OPTION 2: Normal Trading
            TradingModeOptionCard(
                mode = TradingSimulatorMode.NORMAL_TRADING,
                selected = selectedMode == TradingSimulatorMode.NORMAL_TRADING,
                accentColor = BravexoWarnAmber,
                secondaryAccent = BravexoAuroraViolet,
                icon = Icons.Rounded.AutoGraph,
                badgeLabel = "UNDER CONSTRUCTION",
                badgeColor = BravexoWarnAmber,
                showLiveDot = false,
                description = "Klasyczny symulator rynkow spot, futures i indeksow (BTC, ETH, major pairs) z arkuszem zlecen i dzwignia.",
                featureTags = listOf(
                    Icons.Rounded.CandlestickChart to "Spot & Futures",
                    Icons.Rounded.Schedule to "Wkrotce dostepne"
                ),
                testTag = "mode_option_normal",
                onSelect = { selectedMode = TradingSimulatorMode.NORMAL_TRADING }
            )

            // STEP 2: Confirmation Gate Panel ("2-step confirm before entering")
            ConfirmationLaunchPanel(
                selectedMode = selectedMode,
                onConfirm = {
                    when (selectedMode) {
                        TradingSimulatorMode.MEMECOIN_PUMPFUN -> onEnterMemecoinSimulator()
                        TradingSimulatorMode.NORMAL_TRADING -> showNormalUnavailableDialog = true
                        null -> Unit
                    }
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showNormalUnavailableDialog) {
        NormalTradingUnderConstructionDialog(
            onDismiss = { showNormalUnavailableDialog = false },
            onSelectMemecoinInstead = {
                showNormalUnavailableDialog = false
                selectedMode = TradingSimulatorMode.MEMECOIN_PUMPFUN
            }
        )
    }
}

@Composable
private fun TwoStepModeProgressBar(selectedMode: TradingSimulatorMode?) {
    val step1Done = selectedMode != null
    val step1Color by animateColorAsState(
        targetValue = if (step1Done) BravexoBuyGreen else BravexoBrandTeal,
        label = "step1_color"
    )
    val step2Color by animateColorAsState(
        targetValue = when (selectedMode) {
            TradingSimulatorMode.MEMECOIN_PUMPFUN -> BravexoBrandTeal
            TradingSimulatorMode.NORMAL_TRADING -> BravexoWarnAmber
            null -> BravexoTextMuted
        },
        label = "step2_color"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Step 1 Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(step1Color.copy(alpha = 0.2f))
                        .border(1.dp, step1Color, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (step1Done) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Krok 1 ukonczony",
                            tint = step1Color,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "1",
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = step1Color
                        )
                    }
                }
                Text(
                    text = "Krok 1: Zaznacz tryb",
                    style = MonoMetricSmall,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (step1Done) BravexoTextPrimary else step1Color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = BravexoTextMuted,
                modifier = Modifier.size(14.dp)
            )

            // Step 2 Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(step2Color.copy(alpha = if (step1Done) 0.2f else 0.08f))
                        .border(1.dp, step2Color.copy(alpha = if (step1Done) 1f else 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "2",
                        style = MonoMetricSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = step2Color
                    )
                }
                Text(
                    text = "Krok 2: Potwierdz",
                    style = MonoMetricSmall,
                    fontSize = 10.5.sp,
                    fontWeight = if (step1Done) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (step1Done) step2Color else BravexoTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TradingModeOptionCard(
    mode: TradingSimulatorMode,
    selected: Boolean,
    accentColor: Color,
    secondaryAccent: Color,
    icon: ImageVector,
    badgeLabel: String,
    badgeColor: Color,
    showLiveDot: Boolean,
    description: String,
    featureTags: List<Pair<ImageVector, String>>,
    testTag: String,
    onSelect: () -> Unit
) {
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.8.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_border_width"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (selected) 1.012f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_scale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            accentColor.copy(alpha = 0.13f)
        } else {
            BravexoGlassFill
        },
        label = "card_bg"
    )
    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(accentColor, secondaryAccent))
    } else {
        Brush.linearGradient(listOf(BravexoGlassBorder, BravexoGlassBorder.copy(alpha = 0.45f)))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale)
            .clip(RoundedCornerShape(22.dp))
            .border(borderWidth, borderBrush, RoundedCornerShape(22.dp))
            .clickable(onClick = onSelect)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode Icon Orb
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = if (selected) 0.30f else 0.16f),
                                    secondaryAccent.copy(alpha = if (selected) 0.22f else 0.08f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = accentColor.copy(alpha = if (selected) 0.85f else 0.35f),
                            shape = RoundedCornerShape(15.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.title,
                        tint = if (selected) BravexoIceLight else accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Title + Subtitle + Status Pill
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (mode == TradingSimulatorMode.MEMECOIN_PUMPFUN) {
                            "Memecoin Trading (pumpfun based)"
                        } else {
                            mode.title
                        },
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoTextPrimary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .border(0.8.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (showLiveDot) {
                                    ModeLiveDot(color = badgeColor)
                                }
                                Text(
                                    text = badgeLabel,
                                    style = MonoMetricSmall,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }

                // Selection Indicator (Radio / Verified Check)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) accentColor.copy(alpha = 0.22f) else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (selected) "Zaznaczono" else "Niezaznaczono",
                        tint = if (selected) accentColor else BravexoTextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextSecondary,
                lineHeight = 18.sp
            )

            // Feature Chips Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                featureTags.forEach { (tagIcon, tagLabel) ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(BravexoBgDeep.copy(alpha = 0.62f))
                            .border(
                                width = 0.8.dp,
                                color = if (selected) accentColor.copy(alpha = 0.4f) else BravexoGlassBorder,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = tagIcon,
                            contentDescription = null,
                            tint = if (selected) accentColor else BravexoTextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tagLabel,
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BravexoTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmationLaunchPanel(
    selectedMode: TradingSimulatorMode?,
    onConfirm: () -> Unit
) {
    val isReady = selectedMode != null
    val activeAccent = when (selectedMode) {
        TradingSimulatorMode.MEMECOIN_PUMPFUN -> BravexoBrandTeal
        TradingSimulatorMode.NORMAL_TRADING -> BravexoWarnAmber
        null -> BravexoTextMuted
    }
    val secondaryAccent = when (selectedMode) {
        TradingSimulatorMode.MEMECOIN_PUMPFUN -> BravexoBrandBlue
        TradingSimulatorMode.NORMAL_TRADING -> BravexoAuroraViolet
        null -> BravexoGlassBorder
    }

    val buttonText = when (selectedMode) {
        TradingSimulatorMode.MEMECOIN_PUMPFUN -> "Wejdz do Memecoin Trading"
        TradingSimulatorMode.NORMAL_TRADING -> "Wejdz do Normal Trading"
        null -> "Zaznacz tryb powyzej, aby wejsc"
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = 14.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Verification status line
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(activeAccent.copy(alpha = if (isReady) 0.18f else 0.08f))
                        .border(0.9.dp, activeAccent.copy(alpha = if (isReady) 0.6f else 0.3f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isReady) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                        contentDescription = "Potwierdzenie wyboru",
                        tint = activeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isReady) "POTWIERDZENIE WEJSCIA (KROK 2/2)" else "OCZEKIWANIE NA WYBOR (KROK 1/2)",
                        style = MonoMetricSmall,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = activeAccent
                    )
                    Text(
                        text = when (selectedMode) {
                            TradingSimulatorMode.MEMECOIN_PUMPFUN -> "Wybrano: Memecoin Trading (pumpfun based)"
                            TradingSimulatorMode.NORMAL_TRADING -> "Wybrano: Normal Trading"
                            null -> "Kliknij jedna z kart powyzej, aby odblokowac wejscie"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Confirm CTA Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isReady) {
                            Brush.horizontalGradient(listOf(activeAccent, secondaryAccent))
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    BravexoBgDeep.copy(alpha = 0.85f),
                                    BravexoMidnight.copy(alpha = 0.85f)
                                )
                            )
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (isReady) Color.White.copy(alpha = 0.25f) else BravexoGlassBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(enabled = isReady, onClick = onConfirm)
                    .testTag("enter_simulator_confirm_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = if (isReady) Icons.Rounded.RocketLaunch else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (isReady) BravexoBgDeep else BravexoTextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = buttonText,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isReady) BravexoBgDeep else BravexoTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isReady) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = BravexoBgDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NormalTradingUnderConstructionDialog(
    onDismiss: () -> Unit,
    onSelectMemecoinInstead: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            BravexoWarnAmber.copy(alpha = 0.85f),
                            BravexoBrandBlue.copy(alpha = 0.5f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .testTag("normal_trading_unavailable_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = BravexoGlassFillElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BravexoWarnAmber.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(BravexoWarnAmber.copy(alpha = 0.16f))
                        .border(1.2.dp, BravexoWarnAmber.copy(alpha = 0.65f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Construction,
                        contentDescription = "Under construction",
                        tint = BravexoWarnAmber,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BravexoWarnAmber.copy(alpha = 0.16f))
                        .border(0.8.dp, BravexoWarnAmber.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "UNDER CONSTRUCTION",
                        style = MonoMetricSmall,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoWarnAmber
                    )
                }

                Text(
                    text = "Normal Trading is not available yet",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Modul Normal Trading (Spot / Futures / Classic Markets) jest obecnie w budowie. W miedzyczasie mozesz korzystac z pelnego symulatora Memecoin Trading (pumpfun based) z danymi live.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onSelectMemecoinInstead,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("normal_unavailable_switch_memecoin_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBrandTeal,
                        contentColor = BravexoBgDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Wybierz Memecoin Trading",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("normal_unavailable_dismiss_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BravexoGlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = BravexoTextPrimary
                    )
                ) {
                    Text(
                        text = "Zamknij",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeLiveDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "mode_live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mode_live_alpha"
    )
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}
