package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Mandatory first popup shown immediately upon entering Guest Preview mode.
 * The primary Continue button remains locked until the user explicitly checks the
 * acknowledgement checkbox confirming they understand Guest mode is preview-only.
 */
@Composable
fun GuestPreviewDisclaimerDialog(
    onContinueToPreview: () -> Unit,
    onGoToSignIn: () -> Unit
) {
    val strings = LocalAppStrings.current
    var acknowledged by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { /* Mandatory acknowledgement before continuing */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 430.dp)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            BravexoWarnAmber.copy(alpha = 0.85f),
                            BravexoBrandTeal.copy(alpha = 0.75f),
                            BravexoBrandBlue.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .testTag("guest_disclaimer_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = BravexoGlassFillElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BravexoWarnAmber.copy(alpha = 0.13f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(BravexoWarnAmber.copy(alpha = 0.16f))
                        .border(1.1.dp, BravexoWarnAmber.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RemoveRedEye,
                        contentDescription = strings.guestPopupBadge,
                        tint = BravexoWarnAmber,
                        modifier = Modifier.size(30.dp)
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
                        text = strings.guestPopupBadge,
                        style = MonoMetricSmall,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.3.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoWarnAmber
                    )
                }

                Text(
                    text = strings.guestPopupTitle,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = strings.guestPopupBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                // Key Preview Limitations Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BravexoBgDeep.copy(alpha = 0.65f))
                        .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuestInfoBullet(
                        icon = Icons.Rounded.RemoveRedEye,
                        accent = BravexoBrandTeal,
                        text = strings.guestPopupBullet1
                    )
                    GuestInfoBullet(
                        icon = Icons.Rounded.Lock,
                        accent = BravexoWarnAmber,
                        text = strings.guestPopupBullet2
                    )
                    GuestInfoBullet(
                        icon = Icons.Rounded.VerifiedUser,
                        accent = BravexoBrandBlue,
                        text = strings.guestPopupBullet3
                    )
                }

                // Mandatory Acknowledgement Checkbox Row (Unlocks Continue button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (acknowledged) BravexoBrandTeal.copy(alpha = 0.14f)
                            else BravexoMidnight.copy(alpha = 0.85f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (acknowledged) BravexoBrandTeal else BravexoGlassBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { acknowledged = !acknowledged }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("guest_disclaimer_checkbox_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it },
                        modifier = Modifier.testTag("guest_disclaimer_checkbox"),
                        colors = CheckboxDefaults.colors(
                            checkedColor = BravexoBrandTeal,
                            uncheckedColor = BravexoTextSecondary,
                            checkmarkColor = BravexoBgDeep
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.guestPopupCheckboxLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (acknowledged) BravexoTextPrimary else BravexoTextSecondary,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Primary CTA (Unlocked ONLY when checkbox is checked)
                Button(
                    onClick = onContinueToPreview,
                    enabled = acknowledged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_disclaimer_continue_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBrandTeal,
                        contentColor = BravexoBgDeep,
                        disabledContainerColor = BravexoMidnight,
                        disabledContentColor = BravexoTextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = if (acknowledged) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.guestPopupContinueBtn,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }

                // Optional jump back to Login/Sign-Up screen
                OutlinedButton(
                    onClick = onGoToSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("guest_disclaimer_sign_in_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BravexoGlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BravexoIceLight)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = strings.guestPopupSignInInsteadBtn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestInfoBullet(
    icon: ImageVector,
    accent: Color,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.5.sp,
            color = BravexoTextPrimary,
            lineHeight = 16.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Slim top indicator strip shown in Guest Preview mode so users always know
 * they are browsing in read-only preview mode and can jump straight to Profile/Sign-In.
 */
@Composable
fun GuestReadOnlyBanner(
    onOpenGuestProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BravexoWarnAmber.copy(alpha = 0.14f))
            .border(0.9.dp, BravexoWarnAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenGuestProfile)
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .testTag("guest_readonly_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOutline,
                contentDescription = strings.guestRoleBadge,
                tint = BravexoWarnAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = strings.guestBannerText,
                style = MonoMetricSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = BravexoTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(BravexoWarnAmber)
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = strings.guestBannerAction,
                style = MonoMetricSmall,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BravexoBgDeep
            )
        }
    }
}
