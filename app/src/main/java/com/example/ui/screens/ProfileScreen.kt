package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.entity.AuthAccountEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.domain.model.ClipTier
import com.example.domain.model.DisplayCurrency
import com.example.ui.components.BravexoFormat
import com.example.ui.components.BravexoMorphingLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoCobalt
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoPlasmaPurple
import com.example.ui.theme.BravexoSapphire
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import androidx.credentials.CredentialManager
import com.example.util.BravexoExportUtils
import com.example.util.onGoogleSignInClicked
import kotlinx.coroutines.launch
import java.util.Locale

private data class AchievementBadge(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
    val unlocked: Boolean
)

private val LOGO_PRISM_ACCENTS = listOf(
    "Teal" to BravexoBrandTeal,
    "Blue" to BravexoBrandBlue,
    "Violet" to BravexoAuroraViolet,
    "Emerald" to BravexoBuyGreen,
    "Amber" to BravexoWarnAmber
)

private fun formatCooldownDuration(remainingMs: Long): String {
    val totalHours = ((remainingMs + 3_599_999L) / 3_600_000L).coerceAtLeast(1L)
    val days = totalHours / 24L
    val hours = totalHours % 24L
    return if (days > 0L) "${days}d ${hours}h" else "${hours}h"
}

@Composable
fun ProfileScreen(
    profile: ProfileEntity,
    wallet: WalletStateEntity,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    isGuestMode: Boolean = false,
    activeAccount: AuthAccountEntity? = null,
    googleEmail: String = "",
    languageState: LanguageState = LanguageState(),
    pendingRequestsCount: Int = 0,
    fills: List<TradeFillEntity>,
    callouts: List<CalloutEntity>,
    scrollResetCounter: Int,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onClipSettingsChanged: (Boolean?, Boolean?) -> Unit,
    onToggleCurrency: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onRescanRegion: () -> Unit = {},
    onSwitchSimulatorMode: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onGuestGoogleSignInSuccess: () -> Unit = {},
    onLogout: () -> Unit = {},
    onToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var activeSection by remember { mutableIntStateOf(0) } // 0 = Profile, 1 = Settings
    var showEditDialog by remember { mutableStateOf(false) }
    var guestGoogleLoading by remember { mutableStateOf(false) }
    var logoSpeed by remember { mutableFloatStateOf(1.1f) }
    var logoGlow by remember { mutableFloatStateOf(1.15f) }
    var selectedPrismIdx by remember { mutableIntStateOf(0) }
    val activeLogoAccent = LOGO_PRISM_ACCENTS[selectedPrismIdx].second

    // Back gesture inside Settings returns cleanly to Profile tab first
    BackHandler(enabled = activeSection == 1) {
        activeSection = 0
    }

    LaunchedEffect(scrollResetCounter, activeSection) {
        scrollState.scrollTo(0)
    }

    val effectiveDisplayName = remember(isGuestMode, strings.guestDisplayName, profile.displayName, activeAccount?.username) {
        if (isGuestMode) {
            strings.guestDisplayName
        } else if (profile.displayName.equals("Bravexo Trader", ignoreCase = true) && !activeAccount?.username.isNullOrBlank()) {
            activeAccount!!.username
        } else {
            profile.displayName.ifBlank { activeAccount?.username ?: "Bravexo Trader" }
        }
    }
    val effectiveHandle = remember(isGuestMode, strings.guestHandle, profile.handle, activeAccount?.username) {
        if (isGuestMode) {
            strings.guestHandle
        } else if ((profile.handle.equals("@bravexo_trader", ignoreCase = true) || profile.handle.equals("@bravexo", ignoreCase = true)) &&
            !activeAccount?.username.isNullOrBlank()
        ) {
            "@${activeAccount!!.username.lowercase(Locale.US).replace(Regex("[^a-z0-9._-]"), "")}"
        } else {
            profile.handle.ifBlank { "@${effectiveDisplayName.lowercase(Locale.US)}" }
        }
    }

    val launchGuestGoogleSignIn: () -> Unit = {
        if (!guestGoogleLoading) {
            guestGoogleLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = CredentialManager.create(context),
                scope = scope,
                onAuthSuccess = {
                    guestGoogleLoading = false
                    onGuestGoogleSignInSuccess()
                },
                onAuthError = { errMsg ->
                    guestGoogleLoading = false
                    onToast(errMsg)
                },
                onAuthCancelled = {
                    guestGoogleLoading = false
                }
            )
        }
    }

    // Zero-permission Android Photo Picker for trader avatar
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateProfile(effectiveDisplayName, effectiveHandle, profile.bio, uri.toString())
        }
    }

    val level = (profile.xp / 250L).toInt() + 1
    val xpInLevel = (profile.xp % 250L).toFloat() / 250f
    val rankTitle = when {
        level >= 10 -> "Bravexo Legend"
        level >= 7 -> "Alpha Whale"
        level >= 5 -> "Degen Sniper"
        level >= 3 -> "Curve Hunter"
        level >= 2 -> "Trench Scout"
        else -> "Paper Rookie"
    }

    val sells = remember(fills) { fills.filter { it.side == "SELL" } }
    val totalSolVolume = remember(fills) { fills.sumOf { it.solAmount } }
    val hasMoonshot = remember(sells) { sells.any { it.clipTier == ClipTier.MOONSHOT.key || it.roiPercent >= 100.0 } }
    val hasProfit = remember(sells) { sells.any { it.realizedPnlSol > 0.0 } }
    val manualCalloutsCount = remember(callouts) { callouts.count { it.isManual } }

    val badges = remember(fills, sells, totalSolVolume, hasMoonshot, hasProfit, manualCalloutsCount, strings) {
        listOf(
            AchievementBadge(strings.badgeFirstFillTitle, strings.badgeFirstFillDesc, Icons.Rounded.Bolt, BravexoBrandTeal, fills.isNotEmpty()),
            AchievementBadge(strings.badgeGreenLockTitle, strings.badgeGreenLockDesc, Icons.Rounded.EmojiEvents, BravexoBuyGreen, hasProfit),
            AchievementBadge(strings.badgeMoonshotTitle, strings.badgeMoonshotDesc, Icons.Rounded.RocketLaunch, BravexoPlasmaPurple, hasMoonshot),
            AchievementBadge(strings.badgeCalloutProTitle, strings.badgeCalloutProDesc, Icons.Rounded.Campaign, BravexoWarnAmber, manualCalloutsCount > 0),
            AchievementBadge(strings.badgeHighRollerTitle, strings.badgeHighRollerDesc, Icons.Rounded.WorkspacePremium, BravexoBrandBlue, totalSolVolume >= 10.0),
            AchievementBadge(strings.badgeVeteranTitle, strings.badgeVeteranDesc, Icons.Rounded.MilitaryTech, BravexoAuroraViolet, fills.size >= 10)
        )
    }

    val cumulativePnlSeries = remember(sells) {
        val chronological = sells.sortedBy { it.timestampMillis }
        var acc = 0.0
        buildList {
            add(0.0)
            chronological.forEach { s ->
                acc += s.realizedPnlSol
                add(acc)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("profile_scroll_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // TOP SEGMENTED SWITCHER: PROFILE | SETTINGS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(BravexoGlassFill)
                .border(1.dp, BravexoGlassBorder, RoundedCornerShape(15.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ProfileSectionTabButton(
                label = strings.profileTabProfile,
                icon = Icons.Rounded.Person,
                selected = activeSection == 0,
                testTag = "profile_section_tab_profile",
                modifier = Modifier.weight(1f),
                onClick = { activeSection = 0 }
            )
            ProfileSectionTabButton(
                label = strings.profileTabSettings,
                icon = Icons.Rounded.Settings,
                selected = activeSection == 1,
                testTag = "profile_section_tab_settings",
                modifier = Modifier.weight(1f),
                onClick = { activeSection = 1 }
            )
        }

        if (activeSection == 0) {
            if (isGuestMode) {
                // ==================== GUEST PREVIEW PROFILE CARD ====================
                NeonGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_profile_passport_card"),
                    cornerRadius = 22.dp,
                    accentStart = BravexoBrandTeal,
                    accentEnd = BravexoBrandBlue,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(BravexoBrandTeal, BravexoBrandBlue, BravexoAuroraViolet, BravexoBrandTeal)
                                    )
                                )
                                .padding(2.5.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(BravexoCobalt, BravexoSapphire))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = strings.guestDisplayName,
                                tint = BravexoIceLight,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.guestDisplayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BravexoTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .testTag("guest_profile_display_name")
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(BravexoWarnAmber.copy(alpha = 0.18f))
                                        .border(0.8.dp, BravexoWarnAmber.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = strings.guestRoleBadge,
                                        style = MonoMetricSmall,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BravexoWarnAmber
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = strings.guestHandle,
                                style = MonoMetricSmall,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BravexoBrandTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("guest_profile_handle")
                            )
                        }

                        IconButton(
                            onClick = { activeSection = 1 },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(BravexoBrandBlue.copy(alpha = 0.16f))
                                .border(0.9.dp, BravexoBrandBlue.copy(alpha = 0.55f), CircleShape)
                                .testTag("profile_open_settings_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.profileTabSettings,
                                tint = BravexoIceLight,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = strings.guestProfileCardDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = launchGuestGoogleSignIn,
                        enabled = !guestGoogleLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("guest_profile_google_signin_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoBrandTeal,
                            contentColor = BravexoBgDeep,
                            disabledContainerColor = BravexoBrandTeal.copy(alpha = 0.45f),
                            disabledContentColor = BravexoBgDeep
                        )
                    ) {
                        if (guestGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp,
                                color = BravexoBgDeep
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = strings.guestSignInGoogleBtn,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = strings.guestSignInGoogleSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = BravexoTextMuted
                    )
                }
            } else {
            // ==================== PROFILE TAB ====================
            // 1. CYBER-TRADER PASSPORT CARD (NO EMAIL, NO LOGOUT — CLEAN PUBLIC IDENTITY)
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentStart = BravexoBrandBlue,
                accentEnd = BravexoAuroraViolet,
                contentPadding = 15.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(Brush.sweepGradient(listOf(BravexoBrandBlue, BravexoBrandTeal, BravexoAuroraViolet, BravexoBrandBlue)))
                            .padding(2.5.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BravexoCobalt, BravexoSapphire)))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.avatarUri.isNotBlank()) {
                            AsyncImage(
                                model = profile.avatarUri,
                                contentDescription = strings.profileAvatarPickerDesc,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = strings.profileAvatarPickerDesc,
                                tint = BravexoIceLight,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(BravexoBgDeep)
                                .border(1.dp, BravexoBrandTeal, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = strings.profileAvatarPickerDesc,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = effectiveDisplayName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (activeAccount != null) {
                                val roleAccent = if (activeAccount.isAdmin) BravexoWarnAmber else BravexoBrandTeal
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(roleAccent.copy(alpha = 0.18f))
                                        .border(0.8.dp, roleAccent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (activeAccount.isAdmin) strings.modeRoleAdmin else strings.modeRoleTrader,
                                        style = MonoMetricSmall,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = roleAccent
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        // ONLY @handle shown on Profile (email moved to Settings -> Account Info)
                        Text(
                            text = effectiveHandle,
                            style = MonoMetricSmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BravexoBrandTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BravexoBgDeep.copy(alpha = 0.58f))
                                .border(0.9.dp, BravexoBrandTeal.copy(alpha = 0.6f), CircleShape)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.profileEditBtnDesc,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { activeSection = 1 },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BravexoBrandBlue.copy(alpha = 0.16f))
                                .border(0.9.dp, BravexoBrandBlue.copy(alpha = 0.55f), CircleShape)
                                .testTag("profile_open_settings_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.profileTabSettings,
                                tint = BravexoIceLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Trader Telemetry Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    PassportStatCell(label = strings.profileStatTrades, value = "${fills.size}", accent = BravexoBrandBlue, modifier = Modifier.weight(1f))
                    PassportStatCell(label = strings.profileStatVolume, value = "${String.format(Locale.US, "%.1f", totalSolVolume)} SOL", accent = BravexoBrandTeal, modifier = Modifier.weight(1f))
                    PassportStatCell(label = strings.profileStatCallouts, value = "${callouts.size}", accent = BravexoWarnAmber, modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Luminous XP Level & Rank Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BravexoWarnAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "LVL $level  |  $rankTitle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BravexoTextPrimary
                        )
                    }
                    Text(
                        text = "${profile.xp} XP",
                        style = MonoMetricSmall,
                        color = BravexoBrandTeal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(BravexoMidnight)
                        .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(5.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(xpInLevel.coerceIn(0.05f, 1f))
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(BravexoBrandBlue, BravexoBrandTeal, BravexoBuyGreen)
                                )
                            )
                    )
                }
            }

            // 2. ACHIEVEMENT MEDALLIONS (VECTOR ICONS ONLY — ZERO EMOJIS)
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.profileBadgesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = "${badges.count { it.unlocked }} / ${badges.size}",
                        style = MonoMetricSmall,
                        color = BravexoBrandTeal
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    badges.chunked(3).forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowBadges.forEach { b ->
                                val tint = if (b.unlocked) b.accent else BravexoTextMuted
                                val borderCol = if (b.unlocked) b.accent.copy(alpha = 0.65f) else BravexoGlassBorder
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (b.unlocked) b.accent.copy(alpha = 0.13f) else BravexoMidnight.copy(alpha = 0.78f))
                                        .border(0.9.dp, borderCol, RoundedCornerShape(13.dp))
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (b.unlocked) b.accent.copy(alpha = 0.18f) else BravexoBgDeep.copy(alpha = 0.6f))
                                            .border(0.8.dp, borderCol, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = b.icon,
                                            contentDescription = b.title,
                                            tint = tint,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = b.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (b.unlocked) BravexoTextPrimary else BravexoTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = b.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 8.5.sp,
                                        color = BravexoTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. LUMINOUS CUMULATIVE REALIZED PNL CHART
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.profilePnlChartTitle} (SOL)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                    val lastPnl = cumulativePnlSeries.lastOrNull() ?: 0.0
                    Text(
                        text = BravexoFormat.formatSignedSol(lastPnl, 3),
                        style = MonoMetricMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (lastPnl >= 0.0) BravexoBuyGreen else BravexoSellRose
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                CumulativePnlChart(
                    series = cumulativePnlSeries,
                    emptyText = strings.profilePnlEmptyChart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }

            // 4. HOLOGRAM BRAVEXO LOGO SHOWCASE + PRISM ACCENT + HIGH-RES PNG EXPORT
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentStart = activeLogoAccent,
                accentEnd = BravexoBrandBlue,
                contentPadding = 16.dp
            ) {
                Text(
                    text = strings.profileLogoTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoTextPrimary
                )
                Text(
                    text = strings.profileLogoDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    activeLogoAccent.copy(alpha = 0.28f),
                                    BravexoSapphire.copy(alpha = 0.45f),
                                    BravexoBgDeep
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(activeLogoAccent.copy(alpha = 0.7f), BravexoBrandBlue.copy(alpha = 0.45f))),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BravexoMorphingLogo(
                        size = 158.dp,
                        speedMultiplier = logoSpeed,
                        accentColor = activeLogoAccent,
                        glowIntensity = logoGlow
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.profilePrismAura, style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LOGO_PRISM_ACCENTS.forEachIndexed { idx, (_, color) ->
                            val isSelected = selectedPrismIdx == idx
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.25f))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) BravexoTextPrimary else color.copy(alpha = 0.65f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedPrismIdx = idx }
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.profileRotationSpeed, style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                    Text("${String.format(Locale.US, "%.1f", logoSpeed)}x", style = MonoMetricSmall, color = activeLogoAccent)
                }
                Slider(
                    value = logoSpeed,
                    onValueChange = { logoSpeed = it },
                    valueRange = 0.3f..2.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = activeLogoAccent,
                        activeTrackColor = activeLogoAccent
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.profileNeonGlow, style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                    Text("${(logoGlow * 100).toInt()}%", style = MonoMetricSmall, color = activeLogoAccent)
                }
                Slider(
                    value = logoGlow,
                    onValueChange = { logoGlow = it },
                    valueRange = 0.4f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = activeLogoAccent,
                        activeTrackColor = activeLogoAccent
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val bmp = BravexoExportUtils.renderHighResLogoBitmap(1080)
                                val saved = BravexoExportUtils.saveBitmapToGallery(
                                    context = context,
                                    bitmap = bmp,
                                    filename = "bravexo_logo_${System.currentTimeMillis()}"
                                )
                                onToast(if (saved) strings.profileLogoSaved else strings.profileLogoSaveError)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_logo_png_button"),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileExportPng, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = BravexoExportUtils.renderHighResLogoBitmap(1080)
                                BravexoExportUtils.shareBitmap(
                                    context = context,
                                    bitmap = bmp,
                                    fileName = "bravexo_logo_hd",
                                    shareTitle = "Bravexo Terminal Logo HD"
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_logo_button"),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, BravexoGlassBorderBright),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileShareLogo, color = BravexoTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 5. ADMIN PANEL SHORTCUT (VISIBLE ONLY TO ADMIN ROLE)
            if (activeAccount?.isAdmin == true) {
                NeonGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_admin_shortcut_card"),
                    cornerRadius = 20.dp,
                    accentStart = BravexoWarnAmber,
                    accentEnd = BravexoBrandTeal,
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = BravexoWarnAmber,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.profileAdminShortcutTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BravexoTextPrimary
                                )
                                Text(
                                    text = if (pendingRequestsCount > 0) {
                                        "$pendingRequestsCount ${strings.profileAdminShortcutPending}"
                                    } else {
                                        strings.profileAdminShortcutIdle
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (pendingRequestsCount > 0) BravexoWarnAmber else BravexoTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier.testTag("profile_open_admin_panel_button"),
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BravexoWarnAmber,
                                contentColor = BravexoBgDeep
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(strings.profileOpenBtn, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            }
        } else {
            // ==================== SETTINGS TAB ====================
            // 1. LANGUAGE & AUTO REGION SCANNER
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                accentStart = BravexoBrandTeal,
                accentEnd = BravexoBrandBlue,
                contentPadding = 15.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = BravexoBrandTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Column {
                            Text(
                                text = strings.settingsLanguageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = strings.settingsLanguageDesc,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Detected Region Banner + Rescan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BravexoBgDeep.copy(alpha = 0.7f))
                        .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = BravexoBrandBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Column {
                            Text(
                                text = strings.settingsDetectedRegion,
                                style = MonoMetricSmall,
                                fontSize = 9.sp,
                                color = BravexoTextMuted
                            )
                            Text(
                                text = if (languageState.isScanningRegion) {
                                    strings.settingsScanningRegion
                                } else {
                                    val code = languageState.detectedCountryCode.ifBlank { "--" }
                                    val country = languageState.detectedCountryName.ifBlank { "Global" }
                                    "$code • $country (${languageState.resolvedLanguage.nativeLabel})"
                                },
                                style = MonoMetricSmall,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BravexoIceLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onRescanRegion,
                        enabled = !languageState.isScanningRegion,
                        modifier = Modifier.testTag("settings_rescan_region_button"),
                        shape = RoundedCornerShape(9.dp),
                        color = BravexoBrandBlue.copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, BravexoBrandBlue.copy(alpha = 0.65f))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (languageState.isScanningRegion) {
                                CircularProgressIndicator(
                                    color = BravexoBrandTeal,
                                    strokeWidth = 1.8.dp,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Text(
                                    text = strings.settingsRescanRegion,
                                    style = MonoMetricSmall,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BravexoTextPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Language Selection Chips (Auto, Polski, English, Deutsch, Espanol)
                val langOptions = listOf(
                    AppLanguage.AUTO to strings.settingsAutoOptionLabel,
                    AppLanguage.PL to AppLanguage.PL.nativeLabel,
                    AppLanguage.EN to AppLanguage.EN.nativeLabel,
                    AppLanguage.DE to AppLanguage.DE.nativeLabel,
                    AppLanguage.ES to AppLanguage.ES.nativeLabel
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    langOptions.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            rowItems.forEach { (lang, label) ->
                                val selected = languageState.selectedOption == lang
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) Brush.horizontalGradient(
                                                listOf(BravexoBrandBlue.copy(alpha = 0.34f), BravexoBrandTeal.copy(alpha = 0.28f))
                                            ) else Brush.horizontalGradient(
                                                listOf(BravexoMidnight, BravexoMidnight)
                                            )
                                        )
                                        .border(
                                            width = if (selected) 1.2.dp else 0.8.dp,
                                            color = if (selected) BravexoBrandTeal else BravexoGlassBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectLanguage(lang) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .testTag("settings_lang_${lang.code}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 2. ACCOUNT INFORMATION (ALL SENSITIVE DETAILS MOVED HERE FROM PROFILE!)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_account_info_card"),
                cornerRadius = 18.dp,
                contentPadding = 14.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = BravexoAuroraViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.settingsAccountInfoTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary
                        )
                        Text(
                            text = strings.settingsAccountInfoDesc,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = BravexoTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isGuestMode) {
                    AccountInfoRow(
                        label = strings.settingsFieldLogin,
                        value = strings.guestDisplayName
                    )
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                    AccountInfoRow(
                        label = strings.settingsFieldHandle,
                        value = strings.guestHandle,
                        valueColor = BravexoBrandTeal
                    )
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                    AccountInfoRow(
                        label = strings.settingsFieldRole,
                        value = strings.guestRoleBadge,
                        valueColor = BravexoWarnAmber
                    )
                } else {
                    val remainingCooldown = profile.remainingHandleCooldownMs()
                    AccountInfoRow(
                        label = strings.settingsFieldLogin,
                        value = activeAccount?.username?.ifBlank { effectiveDisplayName } ?: effectiveDisplayName
                    )
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                    AccountInfoRow(
                        label = strings.settingsFieldHandle,
                        value = effectiveHandle,
                        valueColor = BravexoBrandTeal
                    )
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                    AccountInfoRow(
                        label = strings.settingsFieldHandleCooldown,
                        value = if (remainingCooldown > 0L) formatCooldownDuration(remainingCooldown) else strings.settingsHandleReadyNow,
                        valueColor = if (remainingCooldown > 0L) BravexoWarnAmber else BravexoBuyGreen
                    )
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                    AccountInfoRow(
                        label = strings.settingsFieldEmail,
                        value = activeAccount?.email?.ifBlank { googleEmail.ifBlank { "-" } } ?: googleEmail.ifBlank { "-" }
                    )
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                    AccountInfoRow(
                        label = strings.settingsFieldRole,
                        value = if (activeAccount?.isAdmin == true) strings.modeRoleAdmin else strings.modeRoleTrader,
                        valueColor = if (activeAccount?.isAdmin == true) BravexoWarnAmber else BravexoIceLight
                    )
                    if (googleEmail.isNotBlank()) {
                        HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 7.dp))
                        AccountInfoRow(
                            label = strings.settingsFieldGoogleAccount,
                            value = googleEmail
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_edit_profile_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BravexoBrandTeal.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileEditTitle, color = BravexoTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. TERMINAL PREFERENCES (CURRENCY, TRADE CLIPS, SFX, SIMULATOR MODE)
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = BravexoBrandBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.settingsPreferencesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Currency View Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.settingsCurrencyLabel, style = MaterialTheme.typography.bodyMedium, color = BravexoTextPrimary)
                        Text(strings.settingsCurrencyDesc, style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onToggleCurrency,
                        modifier = Modifier.testTag("settings_currency_toggle"),
                        shape = RoundedCornerShape(10.dp),
                        color = BravexoBrandTeal.copy(alpha = 0.18f),
                        border = BorderStroke(0.9.dp, BravexoBrandTeal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = displayCurrency.label,
                                style = MonoMetricSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                        }
                    }
                }

                if (!isGuestMode) {
                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.settingsAutoClipsTitle, style = MaterialTheme.typography.bodyMedium, color = BravexoTextPrimary)
                            Text(strings.settingsAutoClipsDesc, style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                        }
                        Switch(
                            checked = wallet.autoPlayClips,
                            onCheckedChange = { onClipSettingsChanged(it, null) },
                            modifier = Modifier.testTag("toggle_auto_clips"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BravexoBgDeep,
                                checkedTrackColor = BravexoBrandTeal
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.settingsClipSfxTitle, style = MaterialTheme.typography.bodyMedium, color = BravexoTextPrimary)
                            Text(strings.settingsClipSfxDesc, style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                        }
                        Switch(
                            checked = wallet.clipSfxEnabled,
                            onCheckedChange = { onClipSettingsChanged(null, it) },
                            modifier = Modifier.testTag("toggle_clip_sfx"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BravexoBgDeep,
                                checkedTrackColor = BravexoBuyGreen
                            )
                        )
                    }

                    HorizontalDivider(color = BravexoGlassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 10.dp))

                    OutlinedButton(
                        onClick = onSwitchSimulatorMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_simulator_mode_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BravexoBrandBlue.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = BravexoIceLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.settingsSwitchSimulator, color = BravexoTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(strings.settingsSwitchSimulatorDesc, color = BravexoTextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }

            // 4. SESSION & LOGOUT (OR GUEST GOOGLE SIGN-IN / EXIT PREVIEW)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                borderColor = if (isGuestMode) BravexoBrandTeal.copy(alpha = 0.45f) else BravexoSellRose.copy(alpha = 0.45f),
                contentPadding = 14.dp
            ) {
                Text(
                    text = strings.settingsSessionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoTextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isGuestMode) strings.guestExitPreviewDesc else strings.settingsLogoutDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (isGuestMode) {
                    Button(
                        onClick = launchGuestGoogleSignIn,
                        enabled = !guestGoogleLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_guest_google_signin_button"),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoBrandTeal,
                            contentColor = BravexoBgDeep
                        )
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.guestSignInGoogleBtn,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Button(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoSellRoseDim,
                        contentColor = BravexoSellRose
                    ),
                    border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGuestMode) strings.guestExitPreviewBtn else strings.settingsLogoutButton,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showEditDialog && !isGuestMode) {
        EditProfileDialog(
            currentDisplayName = effectiveDisplayName,
            currentHandle = effectiveHandle,
            currentBio = profile.bio,
            remainingHandleCooldownMs = profile.remainingHandleCooldownMs(),
            onConfirm = { name, handle, bio ->
                onUpdateProfile(name, handle, bio, profile.avatarUri)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }
}

@Composable
private fun ProfileSectionTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(
                        listOf(
                            BravexoBrandBlue.copy(alpha = 0.34f),
                            BravexoBrandTeal.copy(alpha = 0.26f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(BravexoBgDeep.copy(alpha = 0.45f), BravexoBgDeep.copy(alpha = 0.45f))
                    )
                }
            )
            .border(
                width = if (selected) 1.dp else 0.6.dp,
                color = if (selected) BravexoBrandTeal else BravexoGlassBorder.copy(alpha = 0.35f),
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) BravexoBrandTeal else BravexoTextMuted,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountInfoRow(
    label: String,
    value: String,
    valueColor: Color = BravexoTextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = BravexoTextSecondary,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MonoMetricSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PassportStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(BravexoBgDeep.copy(alpha = 0.62f))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MonoMetricSmall, fontSize = 8.5.sp, color = BravexoTextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoMetricMedium,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CumulativePnlChart(
    series: List<Double>,
    emptyText: String,
    modifier: Modifier = Modifier
) {
    val isPositive = (series.lastOrNull() ?: 0.0) >= 0.0
    val lineColor = if (isPositive) BravexoBuyGreen else BravexoSellRose

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BravexoBgDeep.copy(alpha = 0.92f))
            .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (series.size < 2) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextMuted
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val minV = series.min().coerceAtMost(0.0)
                val maxV = series.max().coerceAtLeast(0.01)
                val range = (maxV - minV).coerceAtLeast(0.001)
                val stepX = size.width / (series.size - 1).coerceAtLeast(1)

                fun yFor(v: Double): Float {
                    val ratio = ((v - minV) / range).toFloat().coerceIn(0f, 1f)
                    return size.height - ratio * size.height
                }

                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
                for (i in 1..3) {
                    val gy = size.height * (i / 4f)
                    drawLine(
                        color = BravexoGlassBorder.copy(alpha = 0.25f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1f,
                        pathEffect = dash
                    )
                }

                val zeroY = yFor(0.0)
                drawLine(
                    color = BravexoIcePrimary.copy(alpha = 0.45f),
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.5f
                )

                val linePath = Path()
                val fillPath = Path()
                var lastPt = Offset.Zero
                series.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = yFor(v)
                    lastPt = Offset(x, y)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == series.lastIndex) {
                        fillPath.lineTo(x, zeroY)
                        fillPath.close()
                    }
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor.copy(alpha = 0.3f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
                drawCircle(color = lineColor.copy(alpha = 0.35f), radius = 9f, center = lastPt)
                drawCircle(color = BravexoTextPrimary, radius = 3.8f, center = lastPt)
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    currentDisplayName: String,
    currentHandle: String,
    currentBio: String,
    remainingHandleCooldownMs: Long,
    onConfirm: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val handleLocked = remainingHandleCooldownMs > 0L

    var name by remember { mutableStateOf(currentDisplayName) }
    var handle by remember { mutableStateOf(currentHandle) }
    var bio by remember { mutableStateOf(currentBio) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BravexoBrandTeal,
        unfocusedBorderColor = BravexoGlassBorder,
        disabledBorderColor = BravexoWarnAmber.copy(alpha = 0.45f),
        focusedTextColor = BravexoTextPrimary,
        unfocusedTextColor = BravexoTextPrimary,
        disabledTextColor = BravexoTextMuted,
        focusedLabelColor = BravexoBrandTeal,
        unfocusedLabelColor = BravexoTextSecondary,
        disabledLabelColor = BravexoWarnAmber
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BravexoGlassFillElevated,
        title = {
            Text(
                text = strings.profileEditTitle,
                color = BravexoTextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.profileDisplayNameLabel, fontSize = 11.sp) },
                    supportingText = {
                        Text(strings.profileDisplayNameHint, fontSize = 10.sp, color = BravexoTextMuted)
                    },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (!handleLocked) handle = it },
                    enabled = !handleLocked,
                    label = { Text(strings.profileHandleLabel, fontSize = 11.sp) },
                    trailingIcon = if (handleLocked) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.LockClock,
                                contentDescription = null,
                                tint = BravexoWarnAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    supportingText = {
                        if (handleLocked) {
                            Text(
                                text = "${strings.profileHandleCooldownHint} ${formatCooldownDuration(remainingHandleCooldownMs)}",
                                fontSize = 10.sp,
                                color = BravexoWarnAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = strings.profileHandleAvailableHint,
                                fontSize = 10.sp,
                                color = BravexoBrandTeal
                            )
                        }
                    },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_handle_input")
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(strings.profileBioLabel, fontSize = 11.sp) },
                    maxLines = 3,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_bio_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeHandle = if (handleLocked) currentHandle else handle
                    onConfirm(name, safeHandle, bio)
                },
                modifier = Modifier.testTag("edit_profile_save_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BravexoBrandTeal,
                    contentColor = BravexoBgDeep
                )
            ) {
                Text(strings.analyzerSave, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.analyzerCancel, color = BravexoTextSecondary)
            }
        }
    )
}
