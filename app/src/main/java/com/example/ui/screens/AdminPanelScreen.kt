package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.CloudAccessRequest
import com.example.data.remote.CloudAuthRepository
import com.example.data.remote.CloudTerminalAccount
import com.example.domain.model.AccountRole
import com.example.ui.components.BravexoFormat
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
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall

/**
 * Dedicated Admin-Only Control Center (AppTab.ADMIN):
 * - Live notifications for incoming access requests
 * - Approve (with global user provisioning) OR Reject OR Delete access requests
 * - Full global user management: create users, search accounts, promote/demote roles, delete users
 * - Rotate primary brvterminal_admin global password in Firestore
 */
@Composable
fun AdminPanelScreen(
    cloudAccounts: List<CloudTerminalAccount>,
    accessRequests: List<CloudAccessRequest>,
    leaderboardCount: Int,
    scrollResetCounter: Int,
    onCreateAccount: (String, String, String, AccountRole, CloudAccessRequest?) -> Unit,
    onRejectRequest: (CloudAccessRequest) -> Unit,
    onDeleteRequest: (CloudAccessRequest) -> Unit,
    onDeleteAccount: (CloudTerminalAccount) -> Unit,
    onChangeAccountRole: (CloudTerminalAccount, AccountRole) -> Unit,
    onSetPrimaryPassword: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    var subTab by remember { mutableIntStateOf(0) } // 0 = Notifications, 1 = Requests, 2 = Users
    var requestFilter by remember { mutableStateOf("ALL") } // ALL, PENDING, APPROVED, REJECTED
    var userSearch by remember { mutableStateOf("") }

    var showCreateUserDialog by remember { mutableStateOf(false) }
    var showPrimaryPasswordDialog by remember { mutableStateOf(false) }
    var prefillUsername by remember { mutableStateOf("") }
    var prefillEmail by remember { mutableStateOf("") }
    var approvingRequest by remember { mutableStateOf<CloudAccessRequest?>(null) }

    var accountPendingDeletion by remember { mutableStateOf<CloudTerminalAccount?>(null) }
    var requestPendingDeletion by remember { mutableStateOf<CloudAccessRequest?>(null) }

    LaunchedEffect(scrollResetCounter, subTab) {
        listState.scrollToItem(0)
    }

    val pendingRequests = remember(accessRequests) {
        accessRequests.filter { it.status.equals("PENDING", ignoreCase = true) }
    }
    val adminCount = remember(cloudAccounts) {
        cloudAccounts.count { it.role.equals("ADMIN", ignoreCase = true) }
    }
    val filteredRequests = remember(accessRequests, requestFilter) {
        if (requestFilter == "ALL") accessRequests
        else accessRequests.filter { it.status.equals(requestFilter, ignoreCase = true) }
    }
    val filteredAccounts = remember(cloudAccounts, userSearch) {
        val q = userSearch.trim()
        if (q.isBlank()) cloudAccounts
        else cloudAccounts.filter {
            it.username.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.role.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_panel_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. ADMIN COMMAND HERO + GLOBAL KPIs
        item(key = "admin_hero", contentType = "admin_hero") {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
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
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(BravexoWarnAmber.copy(alpha = 0.30f), BravexoBrandBlue.copy(alpha = 0.25f))
                                    )
                                )
                                .border(1.dp, BravexoWarnAmber.copy(alpha = 0.7f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = BravexoWarnAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.adminTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = strings.adminSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = BravexoTextSecondary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(BravexoWarnAmberDim)
                            .border(0.9.dp, BravexoWarnAmber.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ROLE: ADMIN",
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoWarnAmber
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4 Live Global KPI Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AdminKpiTile(strings.adminKpiAccounts, "${cloudAccounts.size}", BravexoBrandTeal, Modifier.weight(1f))
                    AdminKpiTile(strings.adminKpiAdmins, "$adminCount", BravexoWarnAmber, Modifier.weight(1f))
                    AdminKpiTile(
                        strings.adminKpiRequests,
                        "${pendingRequests.size}",
                        if (pendingRequests.isNotEmpty()) BravexoSellRose else BravexoBuyGreen,
                        Modifier.weight(1f)
                    )
                    AdminKpiTile(strings.adminKpiRanking, "$leaderboardCount", BravexoAuroraViolet, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Primary Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            prefillUsername = ""
                            prefillEmail = ""
                            approvingRequest = null
                            showCreateUserDialog = true
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .height(40.dp)
                            .testTag("admin_create_global_user_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoWarnAmber,
                            contentColor = BravexoBgDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.adminCreateUserBtn, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = { showPrimaryPasswordDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("admin_rotate_password_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BravexoBrandTeal.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.adminRotatePassBtn,
                            color = BravexoIceLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. ADMIN SUB-TABS SWITCHER
        item(key = "admin_subtabs", contentType = "admin_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(BravexoGlassFill)
                    .border(1.dp, BravexoGlassBorder, RoundedCornerShape(15.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    "${strings.adminTabNotifications} (${pendingRequests.size})",
                    "${strings.adminTabRequests} (${accessRequests.size})",
                    "${strings.adminTabUsers} (${cloudAccounts.size})"
                )
                tabs.forEachIndexed { idx, label ->
                    val selected = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            BravexoWarnAmber.copy(alpha = 0.28f),
                                            BravexoBrandBlue.copy(alpha = 0.24f)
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
                                color = if (selected) BravexoWarnAmber else BravexoGlassBorder.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { subTab = idx }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("admin_subtab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (subTab) {
            // SUB-TAB 0: LIVE NOTIFICATIONS & PENDING ACTIONS
            0 -> {
                item(key = "notif_summary", contentType = "notif_banner") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        borderColor = if (pendingRequests.isNotEmpty()) BravexoWarnAmber.copy(alpha = 0.55f) else BravexoBuyGreen.copy(alpha = 0.45f),
                        contentPadding = 12.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pendingRequests.isNotEmpty()) BravexoWarnAmberDim else BravexoBuyGreenDim
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (pendingRequests.isNotEmpty()) Icons.Rounded.NotificationsActive else Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (pendingRequests.isNotEmpty()) BravexoWarnAmber else BravexoBuyGreen,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (pendingRequests.isNotEmpty()) {
                                        "Masz ${pendingRequests.size} oczekujacych wnioskow o dostep"
                                    } else {
                                        "Wszystkie powiadomienia przetworzone"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BravexoTextPrimary
                                )
                                Text(
                                    text = if (pendingRequests.isNotEmpty()) {
                                        "Potwierdz, aby od razu utworzyc globalne konto w Firestore, lub odrzuc wniosek jednym kliknieciem."
                                    } else {
                                        "Nowe prosby o dostep wyslane przez uzytkownikow pojawia sie tutaj w czasie rzeczywistym."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = BravexoTextSecondary
                                )
                            }
                        }
                    }
                }

                if (pendingRequests.isNotEmpty()) {
                    items(
                        items = pendingRequests,
                        key = { "notif_${it.id}" },
                        contentType = { "pending_request" }
                    ) { req ->
                        AdminAccessRequestCard(
                            request = req,
                            onApprove = {
                                prefillUsername = req.requestedUsername
                                prefillEmail = req.email
                                approvingRequest = req
                                showCreateUserDialog = true
                            },
                            onReject = { onRejectRequest(req) },
                            onDelete = { requestPendingDeletion = req }
                        )
                    }
                }

                // System Status & Recent Global Activity
                item(key = "system_audit_card", contentType = "system_card") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        borderColor = BravexoBrandBlue.copy(alpha = 0.4f),
                        contentPadding = 12.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Status Bezpieczenstwa Chmury",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BravexoTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AdminStatusRow("Baza globalna Firestore", "ONLINE (Synchronizacja live)", BravexoBuyGreen)
                        AdminStatusRow("Ochrona zakladki Database", "Tylko rola ADMIN", BravexoBrandTeal)
                        AdminStatusRow("Szyfrowanie hasel kont", "PBKDF2-HMAC-SHA256 + losowa sol", BravexoIceLight)
                        AdminStatusRow("Aktywni traderzy w Rankingu", "$leaderboardCount uzytkownikow", BravexoAuroraViolet)
                    }
                }
            }

            // SUB-TAB 1: ALL ACCESS REQUESTS (APPROVE / REJECT / DELETE)
            1 -> {
                item(key = "req_filters", contentType = "req_filters") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterPillChip("Wszystkie", requestFilter == "ALL", BravexoBrandTeal) { requestFilter = "ALL" }
                        FilterPillChip("Oczekujace", requestFilter == "PENDING", BravexoWarnAmber) { requestFilter = "PENDING" }
                        FilterPillChip("Przyjete", requestFilter == "APPROVED", BravexoBuyGreen) { requestFilter = "APPROVED" }
                        FilterPillChip("Odrzucone", requestFilter == "REJECTED", BravexoSellRose) { requestFilter = "REJECTED" }
                    }
                }

                if (filteredRequests.isEmpty()) {
                    item(key = "req_empty", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                            Text(
                                text = "Brak wnioskow w tej kategorii",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Gdy uzytkownicy poprosza o dostep na ekranie logowania, ich wnioski pojawia sie tutaj automatycznie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredRequests,
                        key = { "req_${it.id}" },
                        contentType = { "access_request" }
                    ) { req ->
                        AdminAccessRequestCard(
                            request = req,
                            onApprove = {
                                prefillUsername = req.requestedUsername
                                prefillEmail = req.email
                                approvingRequest = req
                                showCreateUserDialog = true
                            },
                            onReject = { onRejectRequest(req) },
                            onDelete = { requestPendingDeletion = req }
                        )
                    }
                }
            }

            // SUB-TAB 2: GLOBAL ACCOUNTS MANAGEMENT (CREATE / SEARCH / ROLE / DELETE)
            else -> {
                item(key = "user_search_bar", contentType = "search") {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input"),
                        placeholder = { Text("Szukaj uzytkownika po loginie, emailu lub roli...", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (userSearch.isNotEmpty()) {
                                IconButton(onClick = { userSearch = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Wyczysc", tint = BravexoTextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BravexoWarnAmber,
                            unfocusedBorderColor = BravexoGlassBorder,
                            focusedTextColor = BravexoTextPrimary,
                            unfocusedTextColor = BravexoTextPrimary,
                            focusedContainerColor = BravexoBgDeep.copy(alpha = 0.78f),
                            unfocusedContainerColor = BravexoBgDeep.copy(alpha = 0.65f)
                        )
                    )
                }

                if (filteredAccounts.isEmpty()) {
                    item(key = "users_empty", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                            Text(
                                text = "Brak pasujacych kont w chmurze",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredAccounts,
                        key = { "acc_${it.id}" },
                        contentType = { "global_account" }
                    ) { acc ->
                        AdminGlobalAccountCard(
                            account = acc,
                            onToggleRole = {
                                val nextRole = if (acc.role.equals("ADMIN", ignoreCase = true)) {
                                    AccountRole.USER
                                } else {
                                    AccountRole.ADMIN
                                }
                                onChangeAccountRole(acc, nextRole)
                            },
                            onDeleteClick = { accountPendingDeletion = acc }
                        )
                    }
                }
            }
        }
    }

    if (showCreateUserDialog) {
        AdminCreateGlobalUserDialog(
            initialUsername = prefillUsername,
            initialEmail = prefillEmail,
            isApprovingRequest = approvingRequest != null,
            onConfirm = { username, email, password, role ->
                onCreateAccount(username, email, password, role, approvingRequest)
                showCreateUserDialog = false
                approvingRequest = null
            },
            onDismiss = {
                showCreateUserDialog = false
                approvingRequest = null
            }
        )
    }

    if (showPrimaryPasswordDialog) {
        AdminRotatePrimaryPasswordDialog(
            onConfirm = { newPass ->
                onSetPrimaryPassword(newPass)
                showPrimaryPasswordDialog = false
            },
            onDismiss = { showPrimaryPasswordDialog = false }
        )
    }

    accountPendingDeletion?.let { acc ->
        AlertDialog(
            onDismissRequest = { accountPendingDeletion = null },
            containerColor = BravexoGlassFillElevated,
            title = { Text("Usunac globalne konto?", color = BravexoTextPrimary) },
            text = {
                Text(
                    text = "Konto ${acc.username} (${acc.email}) zostanie trwale usuniete z chmury Firestore wraz z uprawnieniami administratora oraz wpisem w leaderboardzie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(acc)
                        accountPendingDeletion = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoSellRose, contentColor = BravexoBgDeep)
                ) {
                    Text("Usun konto", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { accountPendingDeletion = null }) {
                    Text("Anuluj", color = BravexoTextSecondary)
                }
            }
        )
    }

    requestPendingDeletion?.let { req ->
        AlertDialog(
            onDismissRequest = { requestPendingDeletion = null },
            containerColor = BravexoGlassFillElevated,
            title = { Text("Usunac wniosek?", color = BravexoTextPrimary) },
            text = {
                Text(
                    text = "Czy na pewno chcesz trwale usunac wniosek uzytkownika ${req.requestedUsername} (${req.email})?",
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRequest(req)
                        requestPendingDeletion = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoSellRose, contentColor = BravexoBgDeep)
                ) {
                    Text("Usun", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { requestPendingDeletion = null }) {
                    Text("Anuluj", color = BravexoTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BravexoBgDeep.copy(alpha = 0.68f))
            .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
            .padding(horizontal = 7.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MonoMetricSmall,
            fontSize = 8.5.sp,
            color = BravexoTextMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MonoMetricMedium,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun AdminStatusRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = BravexoTextSecondary)
        Text(value, style = MonoMetricSmall, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun AdminAccessRequestCard(
    request: CloudAccessRequest,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    val statusUpper = request.status.uppercase()
    val statusAccent = when (statusUpper) {
        "APPROVED" -> BravexoBuyGreen
        "REJECTED" -> BravexoSellRose
        else -> BravexoWarnAmber
    }
    val statusBg = when (statusUpper) {
        "APPROVED" -> BravexoBuyGreenDim
        "REJECTED" -> BravexoSellRoseDim
        else -> BravexoWarnAmberDim
    }
    val isPending = statusUpper == "PENDING"
    val createdMillis = request.createdAt?.toDate()?.time ?: System.currentTimeMillis()

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_request_card_${request.id}"),
        cornerRadius = 16.dp,
        borderColor = statusAccent.copy(alpha = 0.45f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(statusBg)
                    .border(0.9.dp, statusAccent.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MarkEmailUnread,
                    contentDescription = null,
                    tint = statusAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = request.requestedUsername,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusBg)
                            .border(0.7.dp, statusAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = statusUpper,
                            style = MonoMetricSmall,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusAccent
                        )
                    }
                }
                Text(
                    text = request.email,
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoIceLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = BravexoFormat.formatTimestamp(createdMillis),
                    style = MonoMetricSmall,
                    fontSize = 9.sp,
                    color = BravexoTextMuted
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("admin_delete_request_${request.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Usun wniosek",
                    tint = BravexoTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (request.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = request.note,
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (request.deliveryStatus.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = request.deliveryStatus,
                style = MonoMetricSmall,
                fontSize = 9.sp,
                color = BravexoTextMuted
            )
        }

        if (isPending) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(38.dp)
                        .testTag("admin_approve_request_${request.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBuyGreen,
                        contentColor = BravexoBgDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Potwierdz i Utworz", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(38.dp)
                        .testTag("admin_reject_request_${request.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.75f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = BravexoSellRose, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Odrzuc", color = BravexoSellRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminGlobalAccountCard(
    account: CloudTerminalAccount,
    onToggleRole: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isAccountAdmin = account.role.equals("ADMIN", ignoreCase = true)
    val isPrimaryAdmin = account.usernameLower == CloudAuthRepository.PRIMARY_ADMIN_USERNAME.lowercase()
    val roleAccent = if (isAccountAdmin) BravexoWarnAmber else BravexoBrandTeal
    val isBound = account.ownerUid.isNotBlank()

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_account_card_${account.usernameLower}"),
        cornerRadius = 16.dp,
        borderColor = roleAccent.copy(alpha = 0.42f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(roleAccent.copy(alpha = 0.16f))
                    .border(0.9.dp, roleAccent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAccountAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Group,
                    contentDescription = null,
                    tint = roleAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = account.username,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(roleAccent.copy(alpha = 0.18f))
                            .border(0.7.dp, roleAccent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = account.role.uppercase(),
                            style = MonoMetricSmall,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = roleAccent
                        )
                    }
                }
                Text(
                    text = account.email,
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBound) "UID polaczony (${account.ownerUid.take(8)}...)" else "Oczekuje na pierwsze logowanie",
                    style = MonoMetricSmall,
                    fontSize = 9.sp,
                    color = if (isBound) BravexoBuyGreen else BravexoTextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        if (isPrimaryAdmin) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = BravexoWarnAmberDim,
                border = BorderStroke(0.8.dp, BravexoWarnAmber.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Glowne konto administratora — chronione przed usunieciem",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoWarnAmber,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleRole,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(36.dp)
                        .testTag("admin_toggle_role_${account.usernameLower}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.9.dp, BravexoBrandBlue.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = BravexoIceLight, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isAccountAdmin) "Zmien na USER" else "Nadaj ADMIN",
                        color = BravexoIceLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(36.dp)
                        .testTag("admin_delete_account_${account.usernameLower}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.9.dp, BravexoSellRose.copy(alpha = 0.75f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = BravexoSellRose, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Usun", color = BravexoSellRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminCreateGlobalUserDialog(
    initialUsername: String,
    initialEmail: String,
    isApprovingRequest: Boolean,
    onConfirm: (String, String, String, AccountRole) -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(AccountRole.USER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BravexoGlassFillElevated,
        title = {
            Text(
                text = if (isApprovingRequest) "Zatwierdz wniosek i utworz konto" else "Utworz globalne konto",
                color = BravexoTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Nazwa konta (3-32 znaki)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Adres email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Haslo (min. 8 znakow)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountRole.entries.forEach { option ->
                        val selected = role == option
                        val accent = if (option == AccountRole.ADMIN) BravexoWarnAmber else BravexoBrandTeal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else BravexoMidnight)
                                .border(1.dp, if (selected) accent else BravexoGlassBorder, RoundedCornerShape(10.dp))
                                .clickable { role = option }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MonoMetricSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else BravexoTextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(username, email, password, role) },
                enabled = username.trim().length >= 3 && email.contains("@") && password.length >= 8,
                colors = ButtonDefaults.buttonColors(containerColor = BravexoBuyGreen, contentColor = BravexoBgDeep)
            ) {
                Text(if (isApprovingRequest) "Zatwierdz i zapisz" else "Utworz globalnie", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}

@Composable
private fun AdminRotatePrimaryPasswordDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    val valid = password.length >= 8 && password == confirmPassword

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BravexoGlassFillElevated,
        title = {
            Text(
                text = "Globalne haslo ${CloudAuthRepository.PRIMARY_ADMIN_USERNAME}",
                color = BravexoTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Haslo zostanie zaszyfrowane skrotem PBKDF2-HMAC-SHA256 z losowa sola i zapisane w chmurze Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Nowe haslo (min. 8 znakow)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoWarnAmber,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Powtorz haslo") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoWarnAmber,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = BravexoWarnAmber, contentColor = BravexoBgDeep)
            ) {
                Text("Zapisz globalnie", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}
