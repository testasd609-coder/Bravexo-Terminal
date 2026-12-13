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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.AccessRequestMailer
import com.example.data.repository.AccessRequestSubmitResult
import com.example.ui.components.BravexoMorphingLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlassCard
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

private enum class AuthGateMode {
    LOGIN,
    REQUEST_ACCESS,
    ADMIN_SETUP
}

/**
 * Full-screen Cyber-Glass Login & Request-Access Gate shown immediately on app launch.
 * Supports:
 * - Login via account username OR email + password (PBKDF2-HMAC-SHA256 verified)
 * - "Nie masz konta? Popros o dostep juz teraz ->" form auto-dispatching to kontakt@bravexo.pl
 * - One-time first-run Admin password claim flow (locks itself permanently once configured)
 */
@Composable
fun AuthGateScreen(
    hasConfiguredAdmin: Boolean,
    authError: String?,
    isBusy: Boolean,
    lastAccessRequestResult: AccessRequestSubmitResult?,
    onLogin: (identifier: String, password: String) -> Unit,
    onClaimAdmin: (username: String, email: String, password: String) -> Unit,
    onSubmitAccessRequest: (username: String, email: String, note: String) -> Unit,
    onClearFeedback: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var mode by remember { mutableStateOf(AuthGateMode.LOGIN) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Access request state
    var reqUsername by remember { mutableStateOf("") }
    var reqEmail by remember { mutableStateOf("") }
    var reqNote by remember { mutableStateOf("") }

    // First-run Admin setup state
    var adminUsername by remember { mutableStateOf("admin") }
    var adminEmail by remember { mutableStateOf(AccessRequestMailer.SUPPORT_EMAIL) }
    var adminPassword by remember { mutableStateOf("") }
    var adminConfirmPassword by remember { mutableStateOf("") }
    var adminPasswordVisible by remember { mutableStateOf(false) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    val displayedError = localValidationError ?: authError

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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    BravexoBrandTeal.copy(alpha = 0.22f),
                                    Color(0xFF0A1733),
                                    BravexoBgDeep
                                )
                            )
                        )
                        .border(
                            width = 1.3.dp,
                            brush = Brush.linearGradient(
                                listOf(BravexoBrandBlue, BravexoBrandTeal, BravexoAuroraViolet)
                            ),
                            shape = RoundedCornerShape(26.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BravexoMorphingLogo(size = 66.dp, speedMultiplier = 0.9f, glowIntensity = 1.2f)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "BRAVEXO",
                    style = TextStyle(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        letterSpacing = 3.2.sp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(BravexoTextPrimary, BravexoMist, BravexoBrandTeal)
                        )
                    )
                )
                Text(
                    text = "SOLANA PRO PAPER TERMINAL  |  INVITE ACCESS",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.6.sp,
                    color = BravexoBrandBlue,
                    textAlign = TextAlign.Center
                )
            }

            AnimatedContent(
                targetState = mode,
                label = "auth_gate_mode"
            ) { activeMode ->
                when (activeMode) {
                    AuthGateMode.LOGIN -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                accentStart = BravexoBrandBlue,
                                accentEnd = BravexoBrandTeal,
                                contentPadding = 18.dp
                            ) {
                                Text(
                                    text = "Logowanie do Terminala",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BravexoTextPrimary
                                )
                                Text(
                                    text = "Zaloguj sie nazwa konta lub adresem email powiazanym z kontem.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BravexoTextSecondary
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = loginIdentifier,
                                    onValueChange = {
                                        loginIdentifier = it
                                        localValidationError = null
                                        onClearFeedback()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_identifier_input"),
                                    label = { Text("Nazwa konta lub email") },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = BravexoBrandTeal
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = authFieldColors()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = loginPassword,
                                    onValueChange = {
                                        loginPassword = it
                                        localValidationError = null
                                        onClearFeedback()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_password_input"),
                                    label = { Text("Haslo") },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = BravexoBrandBlue
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                            Icon(
                                                imageVector = if (loginPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Pokaz lub ukryj haslo",
                                                tint = BravexoTextSecondary
                                            )
                                        }
                                    },
                                    visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = authFieldColors()
                                )

                                if (!displayedError.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AuthFeedbackBanner(
                                        text = displayedError,
                                        isError = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthGradientButton(
                                    text = "Zaloguj sie",
                                    isBusy = isBusy,
                                    enabled = !isBusy && loginIdentifier.isNotBlank() && loginPassword.isNotBlank(),
                                    testTag = "login_submit_button",
                                    onClick = { onLogin(loginIdentifier, loginPassword) }
                                )
                            }

                            // "Nie masz konta? Popros o dostep juz teraz ->"
                            Surface(
                                onClick = {
                                    localValidationError = null
                                    onClearFeedback()
                                    mode = AuthGateMode.REQUEST_ACCESS
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_access_request_button"),
                                shape = RoundedCornerShape(18.dp),
                                color = BravexoGlassFill,
                                border = BorderStroke(
                                    1.dp,
                                    Brush.horizontalGradient(
                                        listOf(BravexoBrandTeal.copy(alpha = 0.65f), BravexoAuroraViolet.copy(alpha = 0.55f))
                                    )
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Nie masz konta?",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BravexoTextSecondary
                                        )
                                        Text(
                                            text = "Popros o dostep juz teraz",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BravexoBrandTeal
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(BravexoBrandTeal.copy(alpha = 0.18f))
                                            .border(0.9.dp, BravexoBrandTeal.copy(alpha = 0.7f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Przejdz do wniosku o dostep",
                                            tint = BravexoBrandTeal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // One-time First-Run Admin Setup Card (vanishes permanently once Admin password is set)
                            if (!hasConfiguredAdmin) {
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 18.dp,
                                    borderColor = BravexoWarnAmber.copy(alpha = 0.65f),
                                    contentPadding = 14.dp
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(BravexoWarnAmber.copy(alpha = 0.18f))
                                                .border(0.9.dp, BravexoWarnAmber.copy(alpha = 0.6f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                contentDescription = null,
                                                tint = BravexoWarnAmber,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Pierwsze uruchomienie: Konto Administratora",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = BravexoTextPrimary
                                            )
                                            Text(
                                                text = "Ustaw haslo dla konta admin (kontakt@bravexo.pl), aby aktywowac panel i zakladke Database.",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.sp,
                                                color = BravexoTextSecondary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = {
                                            localValidationError = null
                                            onClearFeedback()
                                            mode = AuthGateMode.ADMIN_SETUP
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_admin_setup_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, BravexoWarnAmber),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "Aktywuj konto Administratora",
                                            color = BravexoWarnAmber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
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
                            accentStart = BravexoBrandTeal,
                            accentEnd = BravexoAuroraViolet,
                            contentPadding = 18.dp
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(BravexoBgDeep.copy(alpha = 0.65f))
                                        .border(0.8.dp, BravexoGlassBorder, CircleShape)
                                        .testTag("back_to_login_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Wroc do logowania",
                                        tint = BravexoBrandTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Popros o dostep",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BravexoTextPrimary
                                    )
                                    Text(
                                        text = "Wniosek zostanie wyslany na ${AccessRequestMailer.SUPPORT_EMAIL}",
                                        style = MonoMetricSmall,
                                        fontSize = 10.sp,
                                        color = BravexoBrandTeal
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = reqUsername,
                                onValueChange = {
                                    reqUsername = it
                                    localValidationError = null
                                    onClearFeedback()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("request_username_input"),
                                label = { Text("Proponowana nazwa konta") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = BravexoBrandTeal)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = reqEmail,
                                onValueChange = {
                                    reqEmail = it
                                    localValidationError = null
                                    onClearFeedback()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("request_email_input"),
                                label = { Text("Adres email") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = BravexoBrandBlue)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = reqNote,
                                onValueChange = { reqNote = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("request_note_input"),
                                label = { Text("Krotka notatka (opcjonalnie)") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            if (!displayedError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthFeedbackBanner(text = displayedError, isError = true)
                            }

                            if (lastAccessRequestResult != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthFeedbackBanner(
                                    text = lastAccessRequestResult.message,
                                    isError = false
                                )
                                if (!lastAccessRequestResult.deliveredAutomatically) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val subject = "Bravexo Terminal - Prosba o dostep ($reqUsername)"
                                            val body = "Nazwa konta: $reqUsername\nEmail: $reqEmail\nNotatka: ${reqNote.ifBlank { "Brak" }}"
                                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                                data = Uri.parse("mailto:")
                                                putExtra(Intent.EXTRA_EMAIL, arrayOf(AccessRequestMailer.SUPPORT_EMAIL))
                                                putExtra(Intent.EXTRA_SUBJECT, subject)
                                                putExtra(Intent.EXTRA_TEXT, body)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(intent, "Wyslij wniosek email")) }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, BravexoBrandTeal)
                                    ) {
                                        Icon(Icons.Rounded.Email, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Otworz aplikacje pocztowa", color = BravexoBrandTeal, fontSize = 12.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            AuthGradientButton(
                                text = "Wyslij wniosek o dostep",
                                isBusy = isBusy,
                                enabled = !isBusy && reqUsername.isNotBlank() && reqEmail.isNotBlank(),
                                testTag = "submit_access_request_button",
                                leadingIcon = Icons.Rounded.Send,
                                onClick = { onSubmitAccessRequest(reqUsername, reqEmail, reqNote) }
                            )
                        }
                    }

                    AuthGateMode.ADMIN_SETUP -> {
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            accentStart = BravexoWarnAmber,
                            accentEnd = BravexoBrandTeal,
                            contentPadding = 18.dp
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(BravexoBgDeep.copy(alpha = 0.65f))
                                        .border(0.8.dp, BravexoGlassBorder, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Wroc",
                                        tint = BravexoWarnAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Konfiguracja Administratora",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BravexoTextPrimary
                                    )
                                    Text(
                                        text = "Jednorazowe ustawienie hasla dla roli ADMIN",
                                        style = MonoMetricSmall,
                                        fontSize = 10.sp,
                                        color = BravexoWarnAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = adminUsername,
                                onValueChange = { adminUsername = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_setup_username"),
                                label = { Text("Nazwa konta Administratora") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = BravexoWarnAmber) },
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = adminEmail,
                                onValueChange = { adminEmail = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_setup_email"),
                                label = { Text("Email Administratora") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = BravexoBrandBlue) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = adminPassword,
                                onValueChange = {
                                    adminPassword = it
                                    localValidationError = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_setup_password"),
                                label = { Text("Haslo (min. 8 znakow)") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = BravexoBrandTeal) },
                                trailingIcon = {
                                    IconButton(onClick = { adminPasswordVisible = !adminPasswordVisible }) {
                                        Icon(
                                            imageVector = if (adminPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Pokaz haslo",
                                            tint = BravexoTextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (adminPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = adminConfirmPassword,
                                onValueChange = {
                                    adminConfirmPassword = it
                                    localValidationError = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_setup_confirm_password"),
                                label = { Text("Powtorz haslo") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = BravexoBrandTeal) },
                                visualTransformation = if (adminPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = RoundedCornerShape(14.dp),
                                colors = authFieldColors()
                            )

                            if (!displayedError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthFeedbackBanner(text = displayedError, isError = true)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            AuthGradientButton(
                                text = "Utworz konto Administratora",
                                isBusy = isBusy,
                                enabled = !isBusy && adminUsername.isNotBlank() && adminEmail.isNotBlank() && adminPassword.isNotBlank(),
                                testTag = "claim_admin_submit_button",
                                onClick = {
                                    if (adminPassword != adminConfirmPassword) {
                                        localValidationError = "Hasla nie sa identyczne"
                                    } else {
                                        localValidationError = null
                                        onClaimAdmin(adminUsername, adminEmail, adminPassword)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeedbackBanner(
    text: String,
    isError: Boolean
) {
    val accent = if (isError) BravexoSellRose else BravexoBuyGreen
    val bg = if (isError) BravexoSellRoseDim else BravexoBuyGreenDim
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(0.9.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isError) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = BravexoTextPrimary,
            fontSize = 11.5.sp
        )
    }
}

@Composable
private fun AuthGradientButton(
    text: String,
    isBusy: Boolean,
    enabled: Boolean,
    testTag: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(BravexoBrandBlue, BravexoBrandTeal))
    } else {
        Brush.horizontalGradient(listOf(BravexoMidnight, BravexoMidnight))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(brush)
            .border(
                width = if (enabled) 1.dp else 0.7.dp,
                color = if (enabled) Color.White.copy(alpha = 0.25f) else BravexoGlassBorder,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                color = BravexoBgDeep,
                strokeWidth = 2.4.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (enabled) BravexoBgDeep else BravexoTextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                }
                Text(
                    text = text,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = if (enabled) BravexoBgDeep else BravexoTextMuted
                )
            }
        }
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = BravexoBrandTeal,
    unfocusedBorderColor = BravexoGlassBorder,
    focusedContainerColor = BravexoBgDeep.copy(alpha = 0.85f),
    unfocusedContainerColor = BravexoBgDeep.copy(alpha = 0.72f),
    focusedTextColor = BravexoTextPrimary,
    unfocusedTextColor = BravexoTextPrimary,
    focusedLabelColor = BravexoIceLight,
    unfocusedLabelColor = BravexoTextSecondary
)
