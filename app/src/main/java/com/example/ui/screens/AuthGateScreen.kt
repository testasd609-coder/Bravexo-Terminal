package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.remote.AccessRequestMailer
import com.example.data.remote.CloudAccessRequest
import com.example.data.remote.CloudAccessRequestOutcome
import com.example.data.remote.CloudAuthRepository
import com.example.ui.components.BravexoMorphingLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoMist
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SpaceGroteskFamily
import com.example.util.attemptAutoSignIn
import com.example.util.onGoogleSignInClicked
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay

private enum class AuthGateMode {
    LOGIN,
    REQUEST_ACCESS
}

/**
 * Full-screen Global Cloud Auth Gate shown on app launch.
 * - Step 1: Google Sign-In via Jetpack Credential Manager (authenticates cloud Firestore access).
 * - Step 2: Global Bravexo Terminal login (username or email + password) OR
 *   "Nie masz konta? Popros o dostep juz teraz ->" saving requests globally to Firestore
 *   and forwarding notifications to kontakt@bravexo.pl.
 * - Zero public admin creation UI: regular users can never create an admin account.
 */
@Composable
fun AuthGateScreen(
    googleUser: FirebaseUser?,
    isCloudAdmin: Boolean,
    authError: String?,
    isBusy: Boolean,
    myAccessRequests: List<CloudAccessRequest>,
    lastAccessRequestResult: CloudAccessRequestOutcome?,
    onGoogleAuthSynced: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onQuickEnterAdmin: () -> Unit,
    onLogin: (identifier: String, password: String) -> Unit,
    onSubmitAccessRequest: (username: String, email: String, note: String) -> Unit,
    onEnterGuestPreview: () -> Unit,
    onClearFeedback: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var mode by remember { mutableStateOf(AuthGateMode.LOGIN) }
    var googleSignInLoading by remember { mutableStateOf(false) }
    var googleSignInError by remember { mutableStateOf<String?>(null) }
    var attemptedSilentSignIn by remember { mutableStateOf(false) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Access request state
    var reqUsername by remember { mutableStateOf("") }
    var reqEmail by remember(googleUser?.email) { mutableStateOf(googleUser?.email.orEmpty()) }
    var reqNote by remember { mutableStateOf("") }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    // Silent auto sign-in once on launch well after initial SurfaceSyncGroup frame settles
    LaunchedEffect(googleUser) {
        if (googleUser == null && !attemptedSilentSignIn) {
            attemptedSilentSignIn = true
            delay(1500L)
            attemptAutoSignIn(
                context = context,
                credentialManager = CredentialManager.create(context),
                scope = scope,
                onAuthSuccess = { onGoogleAuthSynced() },
                onUnauthenticated = { /* Interactive button remains visible */ }
            )
        }
    }

    val displayedError = localValidationError ?: googleSignInError ?: authError

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Official Bravexo Brand Pedestal
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    BravexoBrandTeal.copy(alpha = 0.24f),
                                    Color(0xFF0A1733),
                                    BravexoBgDeep
                                )
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(listOf(BravexoBrandTeal, BravexoBrandBlue, BravexoAuroraViolet)),
                            shape = RoundedCornerShape(26.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BravexoMorphingLogo(
                        modifier = Modifier.size(64.dp),
                        speedMultiplier = 1.05f,
                        glowIntensity = 1.15f
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "BRAVEXO TERMINAL",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.8.sp,
                    color = BravexoTextPrimary
                )
                Text(
                    text = strings.authSubtitle,
                    style = MonoMetricSmall,
                    fontSize = 10.5.sp,
                    color = BravexoBrandTeal,
                    textAlign = TextAlign.Center
                )
            }

            if (googleUser == null) {
                // STEP 1: Google Sign-In Gate (Mandatory for Global Firestore Access)
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    accentStart = BravexoBrandTeal,
                    accentEnd = BravexoBrandBlue,
                    contentPadding = 18.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(BravexoBrandTeal.copy(alpha = 0.14f))
                                .border(1.dp, BravexoBrandTeal.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = strings.authCloudBadge,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Text(
                            text = strings.authStep1Title,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = strings.authStep1Desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = BravexoTextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        if (!displayedError.isNullOrBlank()) {
                            AuthErrorBanner(message = displayedError)
                        }

                        // Primary Interactive Google Sign-In CTA
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(BravexoBrandTeal, BravexoBrandBlue)
                                    )
                                )
                                .clickable(enabled = !googleSignInLoading) {
                                    googleSignInError = null
                                    localValidationError = null
                                    onClearFeedback()
                                    googleSignInLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = CredentialManager.create(context),
                                        scope = scope,
                                        onAuthSuccess = {
                                            googleSignInLoading = false
                                            onGoogleAuthSynced()
                                        },
                                        onAuthError = { msg ->
                                            googleSignInLoading = false
                                            googleSignInError = msg
                                        },
                                        onAuthCancelled = {
                                            googleSignInLoading = false
                                        }
                                    )
                                }
                                .testTag("google_sign_in_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (googleSignInLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = BravexoBgDeep,
                                    strokeWidth = 2.4.dp
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = BravexoBgDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = strings.authContinueGoogle,
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BravexoBgDeep
                                    )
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
            } else {
                // Connected Google Cloud Bar
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    contentPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = strings.authConnectedGoogle,
                                tint = BravexoBuyGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.authCloudBadge,
                                    style = MonoMetricSmall,
                                    fontSize = 8.5.sp,
                                    letterSpacing = 1.sp,
                                    color = BravexoBuyGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = googleUser.email ?: strings.authConnectedGoogle,
                                    style = MonoMetricSmall,
                                    fontSize = 10.5.sp,
                                    color = BravexoTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onGoogleSignOut,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(BravexoSellRose.copy(alpha = 0.12f))
                                .border(0.8.dp, BravexoSellRose.copy(alpha = 0.4f), CircleShape)
                                .testTag("auth_switch_google_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = strings.authSwitchGoogle,
                                tint = BravexoSellRose,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Verified Global Admin Quick-Entry (ONLY shown to verified owner/admin, NEVER to regular users)
                if (isCloudAdmin) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, BravexoWarnAmber.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .clickable(enabled = !isBusy) { onQuickEnterAdmin() }
                            .testTag("admin_quick_enter_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = BravexoWarnAmber.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = strings.authAdminVerifiedTitle,
                                tint = BravexoWarnAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.authAdminVerifiedTitle} (${CloudAuthRepository.PRIMARY_ADMIN_USERNAME})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BravexoWarnAmber
                                )
                                Text(
                                    text = strings.authEnterAdminNow,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BravexoTextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = BravexoWarnAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // STEP 2: Login OR Request Access Card
                AnimatedContent(
                    targetState = mode,
                    label = "auth_gate_mode"
                ) { activeMode ->
                    when (activeMode) {
                        AuthGateMode.LOGIN -> {
                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                accentStart = BravexoBrandTeal,
                                accentEnd = BravexoBrandBlue,
                                contentPadding = 18.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = strings.authLoginTitle,
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BravexoTextPrimary
                                    )
                                    Text(
                                        text = strings.authLoginSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BravexoTextSecondary
                                    )

                                    if (!displayedError.isNullOrBlank()) {
                                        AuthErrorBanner(message = displayedError)
                                    }

                                    AuthTextField(
                                        value = loginIdentifier,
                                        onValueChange = {
                                            loginIdentifier = it
                                            localValidationError = null
                                            onClearFeedback()
                                        },
                                        label = strings.authUsernameOrEmail,
                                        placeholder = "trader_sol / email@domain.com",
                                        leadingIcon = Icons.Rounded.Person,
                                        keyboardType = KeyboardType.Email,
                                        testTag = "auth_login_identifier_input"
                                    )

                                    AuthTextField(
                                        value = loginPassword,
                                        onValueChange = {
                                            loginPassword = it
                                            localValidationError = null
                                            onClearFeedback()
                                        },
                                        label = strings.authPassword,
                                        placeholder = "••••••••",
                                        leadingIcon = Icons.Rounded.Lock,
                                        keyboardType = KeyboardType.Password,
                                        isPassword = true,
                                        passwordVisible = loginPasswordVisible,
                                        onTogglePasswordVisibility = { loginPasswordVisible = !loginPasswordVisible },
                                        testTag = "auth_login_password_input"
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(
                                                Brush.horizontalGradient(listOf(BravexoBrandTeal, BravexoBrandBlue))
                                            )
                                            .clickable(enabled = !isBusy) {
                                                if (loginIdentifier.isBlank() || loginPassword.isBlank()) {
                                                    localValidationError = strings.authLoginSubtitle
                                                } else {
                                                    localValidationError = null
                                                    onLogin(loginIdentifier, loginPassword)
                                                }
                                            }
                                            .testTag("auth_login_submit_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                color = BravexoBgDeep,
                                                strokeWidth = 2.4.dp
                                            )
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = strings.authLoginButton,
                                                    fontFamily = SpaceGroteskFamily,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = BravexoBgDeep
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = BravexoBgDeep,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Request Access CTA underneath
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(0.9.dp, BravexoBrandTeal.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                localValidationError = null
                                                onClearFeedback()
                                                mode = AuthGateMode.REQUEST_ACCESS
                                            }
                                            .testTag("auth_open_request_access_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = BravexoBrandTeal.copy(alpha = 0.08f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = strings.authNoAccountCta,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = BravexoIceLight,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AuthGateMode.REQUEST_ACCESS -> {
                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                accentStart = BravexoBrandBlue,
                                accentEnd = BravexoAuroraViolet,
                                contentPadding = 18.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                localValidationError = null
                                                onClearFeedback()
                                                mode = AuthGateMode.LOGIN
                                            },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(BravexoBgDeep.copy(alpha = 0.65f))
                                                .border(0.8.dp, BravexoGlassBorder, CircleShape)
                                                .testTag("auth_request_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.authBackToLogin,
                                                tint = BravexoTextPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = strings.authRequestTitle,
                                                fontFamily = SpaceGroteskFamily,
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = BravexoTextPrimary
                                            )
                                            Text(
                                                text = strings.authRequestSubtitle,
                                                style = MonoMetricSmall,
                                                fontSize = 9.5.sp,
                                                color = BravexoBrandTeal
                                            )
                                        }
                                    }

                                    if (!displayedError.isNullOrBlank()) {
                                        AuthErrorBanner(message = displayedError)
                                    }

                                    if (lastAccessRequestResult != null && lastAccessRequestResult.success) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(1.dp, BravexoBuyGreen.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                                            shape = RoundedCornerShape(14.dp),
                                            color = BravexoBuyGreenDim
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = strings.authRequestSavedTitle,
                                                        tint = BravexoBuyGreen,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = lastAccessRequestResult.message,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = BravexoTextPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }

                                                if (!lastAccessRequestResult.emailDelivered) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            val subject = Uri.encode(
                                                                "Bravexo Terminal - Access Request (${lastAccessRequestResult.requestedUsername})"
                                                            )
                                                            val body = Uri.encode(
                                                                "Username: ${lastAccessRequestResult.requestedUsername}\n" +
                                                                    "Email: ${lastAccessRequestResult.email}\n" +
                                                                    "Note: ${lastAccessRequestResult.note.ifBlank { "-" }}"
                                                            )
                                                            val intent = Intent(
                                                                Intent.ACTION_SENDTO,
                                                                Uri.parse("mailto:${AccessRequestMailer.SUPPORT_EMAIL}?subject=$subject&body=$body")
                                                            )
                                                            runCatching { context.startActivity(intent) }
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, BravexoBrandTeal),
                                                        contentPadding = PaddingValues(vertical = 8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Email,
                                                            contentDescription = null,
                                                            tint = BravexoBrandTeal,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = strings.authSendMailCopy,
                                                            color = BravexoBrandTeal,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    AuthTextField(
                                        value = reqUsername,
                                        onValueChange = {
                                            reqUsername = it
                                            localValidationError = null
                                            onClearFeedback()
                                        },
                                        label = strings.authRequestedUsername,
                                        placeholder = "trader_sol",
                                        leadingIcon = Icons.Rounded.Person,
                                        keyboardType = KeyboardType.Ascii,
                                        testTag = "auth_request_username_input"
                                    )

                                    AuthTextField(
                                        value = reqEmail,
                                        onValueChange = {
                                            reqEmail = it
                                            localValidationError = null
                                            onClearFeedback()
                                        },
                                        label = strings.authEmailLabel,
                                        placeholder = "you@email.com",
                                        leadingIcon = Icons.Rounded.AlternateEmail,
                                        keyboardType = KeyboardType.Email,
                                        testTag = "auth_request_email_input"
                                    )

                                    AuthTextField(
                                        value = reqNote,
                                        onValueChange = { reqNote = it.take(400) },
                                        label = strings.authNoteOptional,
                                        placeholder = "...",
                                        leadingIcon = Icons.Rounded.Email,
                                        keyboardType = KeyboardType.Text,
                                        singleLine = false,
                                        testTag = "auth_request_note_input"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(
                                                Brush.horizontalGradient(listOf(BravexoBrandBlue, BravexoAuroraViolet))
                                            )
                                            .clickable(enabled = !isBusy) {
                                                if (reqUsername.isBlank() || reqEmail.isBlank()) {
                                                    localValidationError = "${strings.authRequestedUsername} + ${strings.authEmailLabel}"
                                                } else {
                                                    localValidationError = null
                                                    onSubmitAccessRequest(reqUsername, reqEmail, reqNote)
                                                }
                                            }
                                            .testTag("auth_request_submit_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                color = BravexoTextPrimary,
                                                strokeWidth = 2.4.dp
                                            )
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                                    contentDescription = null,
                                                    tint = BravexoTextPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = strings.authSubmitRequest,
                                                    fontFamily = SpaceGroteskFamily,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = BravexoTextPrimary
                                                )
                                            }
                                        }
                                    }

                                    // Show user's own global request status if already submitted
                                    if (myAccessRequests.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = strings.authMyRequestsTitle.uppercase(),
                                            style = MonoMetricSmall,
                                            fontSize = 9.5.sp,
                                            color = BravexoTextMuted,
                                            fontWeight = FontWeight.Bold
                                        )
                                        myAccessRequests.take(3).forEach { req ->
                                            val stColor = when (req.status) {
                                                "APPROVED" -> BravexoBuyGreen
                                                "REJECTED" -> BravexoSellRose
                                                else -> BravexoWarnAmber
                                            }
                                            val localizedStatus = when (req.status) {
                                                "APPROVED" -> strings.authStatusApproved
                                                "REJECTED" -> strings.authStatusRejected
                                                else -> strings.authStatusPending
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(BravexoBgDeep.copy(alpha = 0.6f))
                                                    .border(0.7.dp, stColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = req.requestedUsername,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = BravexoTextPrimary
                                                    )
                                                    Text(
                                                        text = req.deliveryStatus.ifBlank { req.email },
                                                        style = MonoMetricSmall,
                                                        fontSize = 9.sp,
                                                        color = BravexoTextMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = localizedStatus,
                                                    style = MonoMetricSmall,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = stColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Guest Preview Mode Entry (available on both Step 1 & Step 2 — read-only preview)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        width = 0.9.dp,
                        color = BravexoGlassBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(enabled = !isBusy && !googleSignInLoading) {
                        onEnterGuestPreview()
                    }
                    .testTag("auth_guest_preview_button"),
                shape = RoundedCornerShape(16.dp),
                color = BravexoGlassFill
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(BravexoWarnAmber.copy(alpha = 0.14f))
                            .border(0.8.dp, BravexoWarnAmber.copy(alpha = 0.5f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RemoveRedEye,
                            contentDescription = strings.guestEnterButton,
                            tint = BravexoWarnAmber,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.guestEnterButton,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary
                        )
                        Text(
                            text = strings.guestEnterSublabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = BravexoTextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = BravexoWarnAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BravexoSellRoseDim)
            .border(0.9.dp, BravexoSellRose.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = "Blad",
            tint = BravexoSellRose,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = BravexoTextPrimary
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    singleLine: Boolean = true,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, color = BravexoMist.copy(alpha = 0.7f), fontSize = 13.sp) },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = BravexoBrandTeal,
                modifier = Modifier.size(19.dp)
            )
        },
        trailingIcon = if (isPassword && onTogglePasswordVisibility != null) {
            {
                val strings = LocalAppStrings.current
                IconButton(onClick = onTogglePasswordVisibility) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) strings.authHidePassword else strings.authShowPassword,
                        tint = BravexoTextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 3,
        textStyle = TextStyle(color = BravexoTextPrimary, fontSize = 14.sp),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BravexoBrandTeal,
            unfocusedBorderColor = BravexoGlassBorder,
            focusedContainerColor = BravexoGlassFill,
            unfocusedContainerColor = BravexoMidnight.copy(alpha = 0.75f),
            focusedLabelColor = BravexoBrandTeal,
            unfocusedLabelColor = BravexoTextSecondary,
            cursorColor = BravexoBrandTeal
        )
    )
}
