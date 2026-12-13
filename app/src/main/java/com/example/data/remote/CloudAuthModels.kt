package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.entity.AccessRequestEntity
import com.example.data.local.entity.AuthAccountEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudAdminGrant(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val username: String = "",
    @ServerTimestamp val grantedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTerminalAccount(
    @DocumentId val id: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val email: String = "",
    val emailLower: String = "",
    val role: String = "USER",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val ownerUid: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toLocalEntity(active: Boolean = false): AuthAccountEntity = AuthAccountEntity(
        id = id.hashCode().toLong().let { if (it == 0L) 1L else kotlin.math.abs(it) },
        username = username,
        email = email,
        passwordHash = passwordHash,
        passwordSalt = passwordSalt,
        role = if (role.equals("ADMIN", ignoreCase = true)) "ADMIN" else "USER",
        isActive = true,
        isSessionActive = active,
        createdAtMillis = (createdAt ?: Timestamp.now()).toDate().time
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAccessRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requestedUsername: String = "",
    val email: String = "",
    val note: String = "",
    val status: String = "PENDING",
    val deliveryStatus: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toLocalEntity(): AccessRequestEntity = AccessRequestEntity(
        id = id.hashCode().toLong().let { if (it == 0L) 1L else kotlin.math.abs(it) },
        requestedUsername = requestedUsername,
        email = email,
        note = note,
        deliveryStatus = status.ifBlank { deliveryStatus },
        createdAtMillis = (createdAt ?: Timestamp.now()).toDate().time
    )
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfileSync(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Bravexo Trader",
    val handle: String = "@bravexo",
    val bio: String = "",
    val displayCurrency: String = "SOL",
    val solBalance: Double = 10.0,
    val usdcBalance: Double = 0.0,
    val xp: Long = 0L,
    val lastHandleChangeMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "Bravexo Trader",
    val handle: String = "@bravexo",
    val realizedPnlSol: Double = 0.0,
    val totalPnlSol: Double = 0.0,
    val totalPnlUsd: Double = 0.0,
    val winRatePercent: Double = 0.0,
    val closedTrades: Int = 0,
    val totalPortfolioSol: Double = 10.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
