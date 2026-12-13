package com.example.data.remote

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AccountRole
import com.example.util.BravexoAuthSecurity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class CloudLoginOutcome(
    val success: Boolean,
    val account: CloudTerminalAccount? = null,
    val message: String
)

data class CloudAccessRequestOutcome(
    val success: Boolean,
    val cloudSaved: Boolean,
    val emailDelivered: Boolean,
    val message: String,
    val requestedUsername: String = "",
    val email: String = "",
    val note: String = ""
)

/**
 * Global cloud authentication & persistence repository backed by the provisioned
 * Firebase Firestore database (R.string.firestore_database_id).
 */
class CloudAuthRepository private constructor(
    dbProvider: () -> FirebaseFirestore,
    authProvider: () -> FirebaseAuth
) {
    private val db: FirebaseFirestore by lazy(dbProvider)
    private val auth: FirebaseAuth by lazy(authProvider)

    constructor(
        db: FirebaseFirestore,
        auth: FirebaseAuth = Firebase.auth
    ) : this(
        dbProvider = { db },
        authProvider = { auth }
    )

    constructor(context: Context) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        },
        authProvider = { Firebase.auth }
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "testasd609@gmail.com"
        const val PRIMARY_ADMIN_USERNAME = "brvterminal_admin"
        private const val COL_ADMINS = "admins"
        private const val COL_ACCOUNTS = "terminal_accounts"
        private const val COL_REQUESTS = "access_requests"
        private const val COL_USERS = "users"
        private const val COL_LEADERBOARD = "leaderboard"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun normalizeDocId(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return cleaned.take(64).ifBlank { "account_${System.currentTimeMillis()}" }
    }

    private fun configuredAdminSecret(): String {
        val raw = BuildConfig.BRAVEXO_ADMIN_PASSWORD.trim()
        return if (raw.length >= 8 && raw != "SET_IN_SECRETS_PANEL") raw else ""
    }

    /**
     * Checks whether the currently authenticated Google user holds global Admin privileges
     * (either the verified owner email or an entry in /admins/{uid}).
     */
    suspend fun checkIsCloudAdmin(): Boolean = withContext(Dispatchers.IO) {
        val user = auth.currentUser ?: return@withContext false
        val verifiedEmail = user.email?.trim()?.lowercase().orEmpty()
        if (user.isEmailVerified && verifiedEmail == BOOTSTRAPPED_ADMIN_EMAIL) {
            return@withContext true
        }
        val path = "$COL_ADMINS/${user.uid}"
        try {
            db.collection(COL_ADMINS).document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    /**
     * Ensures the verified global admin (brvterminal_admin) exists in Firestore if configured
     * via Secrets panel (BuildConfig.BRAVEXO_ADMIN_PASSWORD) or returns existing record.
     */
    suspend fun ensureAdminCloudProfile(): Result<CloudTerminalAccount?> = withContext(Dispatchers.IO) {
        val user = auth.currentUser ?: return@withContext Result.success(null)
        if (!checkIsCloudAdmin()) return@withContext Result.success(null)
        val docId = normalizeDocId(PRIMARY_ADMIN_USERNAME)
        val path = "$COL_ACCOUNTS/$docId"
        try {
            val snap = db.collection(COL_ACCOUNTS).document(docId).get().await()
            if (snap.exists()) {
                val acc = snap.toObject(CloudTerminalAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                return@withContext Result.success(acc)
            }
            // If owner configured BRAVEXO_ADMIN_PASSWORD in AI Studio Secrets, hash & save globally once
            val secretPass = configuredAdminSecret()
            if (secretPass.isNotEmpty()) {
                val hashed = BravexoAuthSecurity.hashPassword(secretPass.toCharArray())
                val adminEmail = user.email?.trim()?.ifBlank { AccessRequestMailer.SUPPORT_EMAIL }
                    ?: AccessRequestMailer.SUPPORT_EMAIL
                val payload = mapOf(
                    "username" to PRIMARY_ADMIN_USERNAME,
                    "usernameLower" to PRIMARY_ADMIN_USERNAME.lowercase(),
                    "email" to adminEmail,
                    "emailLower" to adminEmail.lowercase(),
                    "role" to AccountRole.ADMIN.key,
                    "passwordHash" to hashed.hashBase64,
                    "passwordSalt" to hashed.saltBase64,
                    "ownerUid" to user.uid,
                    "createdByUid" to user.uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection(COL_ACCOUNTS).document(docId).set(payload).await()
                val seeded = db.collection(COL_ACCOUNTS).document(docId).get().await()
                    .toObject(CloudTerminalAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                return@withContext Result.success(seeded)
            }
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * One-tap direct admin entry for the verified global Admin Google account.
     */
    suspend fun signInAsVerifiedCloudAdmin(): CloudLoginOutcome {
        val user = auth.currentUser ?: return CloudLoginOutcome(false, null, "Zaloguj sie najpierw kontem Google.")
        if (!checkIsCloudAdmin()) {
            return CloudLoginOutcome(false, null, "To konto Google nie posiada uprawnien Administratora.")
        }
        val existing = ensureAdminCloudProfile().getOrNull()
        val email = user.email?.trim()?.ifBlank { AccessRequestMailer.SUPPORT_EMAIL }
            ?: AccessRequestMailer.SUPPORT_EMAIL
        val account = existing ?: CloudTerminalAccount(
            id = PRIMARY_ADMIN_USERNAME,
            username = PRIMARY_ADMIN_USERNAME,
            usernameLower = PRIMARY_ADMIN_USERNAME,
            email = email,
            emailLower = email.lowercase(),
            role = AccountRole.ADMIN.key,
            ownerUid = user.uid,
            createdByUid = user.uid
        )
        return CloudLoginOutcome(
            success = true,
            account = account,
            message = "Zalogowano jako Administrator (${account.username})"
        )
    }

    /**
     * Verifies terminal username/email + password against global Firestore /terminal_accounts.
     */
    suspend fun loginWithCredentials(identifier: String, password: String): CloudLoginOutcome = withContext(Dispatchers.IO) {
        val user = auth.currentUser
            ?: return@withContext CloudLoginOutcome(false, null, "Najpierw polacz konto Google z chmura Bravexo.")
        val cleanId = identifier.trim().lowercase()
        if (cleanId.isBlank() || password.isBlank()) {
            return@withContext CloudLoginOutcome(false, null, "Podaj nazwe konta lub email oraz haslo.")
        }

        val isCloudAdmin = checkIsCloudAdmin()
        try {
            // 1. Fetch candidate accounts permitted by Firestore security rules
            val candidates: List<CloudTerminalAccount> = if (isCloudAdmin) {
                ensureAdminCloudProfile()
                db.collection(COL_ACCOUNTS).get().await()
                    .toObjects(CloudTerminalAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                val userEmailLower = user.email?.trim()?.lowercase().orEmpty()
                val byEmail = if (user.isEmailVerified && userEmailLower.isNotBlank()) {
                    db.collection(COL_ACCOUNTS)
                        .whereEqualTo("emailLower", userEmailLower)
                        .get()
                        .await()
                        .toObjects(CloudTerminalAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else emptyList()
                val byUid = db.collection(COL_ACCOUNTS)
                    .whereEqualTo("ownerUid", user.uid)
                    .get()
                    .await()
                    .toObjects(CloudTerminalAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                (byEmail + byUid).distinctBy { it.id }
            }

            val matched = candidates.firstOrNull {
                it.usernameLower == cleanId || it.emailLower == cleanId
            }

            if (matched != null) {
                val valid = BravexoAuthSecurity.verifyPassword(
                    password = password.toCharArray(),
                    expectedHashBase64 = matched.passwordHash,
                    saltBase64 = matched.passwordSalt
                )
                if (!valid) {
                    return@withContext CloudLoginOutcome(false, null, "Nieprawidlowe haslo dla tego konta.")
                }

                // Bind ownerUid once for assigned non-admin users so cross-device UID lookups also succeed
                if (matched.ownerUid.isBlank() && matched.id.isNotBlank()) {
                    try {
                        db.collection(COL_ACCOUNTS).document(matched.id).update(
                            mapOf(
                                "ownerUid" to user.uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.UPDATE, "$COL_ACCOUNTS/${matched.id}")
                    }
                }

                return@withContext CloudLoginOutcome(
                    success = true,
                    account = matched.copy(ownerUid = matched.ownerUid.ifBlank { user.uid }),
                    message = "Zalogowano jako ${matched.username}"
                )
            }

            // 2. Fallback check if owner configured BRAVEXO_ADMIN_PASSWORD in AI Studio Secrets
            val configuredSecret = configuredAdminSecret()
            if (isCloudAdmin &&
                cleanId == PRIMARY_ADMIN_USERNAME &&
                configuredSecret.isNotEmpty() &&
                MessageDigest.isEqual(password.toByteArray(), configuredSecret.toByteArray())
            ) {
                val seeded = ensureAdminCloudProfile().getOrNull()
                if (seeded != null) {
                    return@withContext CloudLoginOutcome(
                        success = true,
                        account = seeded,
                        message = "Zalogowano jako Administrator (${seeded.username})"
                    )
                }
            }

            CloudLoginOutcome(
                success = false,
                account = null,
                message = "Nie znaleziono przypisanego konta Bravexo dla tego adresu. Zloz prosbe o dostep ponizej."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COL_ACCOUNTS)
            CloudLoginOutcome(
                success = false,
                account = null,
                message = "Nie udalo sie polaczyc z globalna baza kont: ${e.localizedMessage ?: "blad sieci"}"
            )
        }
    }

    /**
     * Real-time global list of all accounts (Admin only).
     */
    fun observeAllAccountsForAdmin(): Flow<List<CloudTerminalAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COL_ACCOUNTS)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudTerminalAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COL_ACCOUNTS)
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.IO)

    /**
     * Real-time global access requests (Admin sees all; regular users see only their own).
     */
    fun observeAccessRequests(isAdmin: Boolean): Flow<List<CloudAccessRequest>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection(COL_REQUESTS)
        } else {
            db.collection(COL_REQUESTS).whereEqualTo("requesterUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CloudAccessRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COL_REQUESTS)
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.IO)

    /**
     * Submits a global access request to Firebase Firestore (/access_requests) first,
     * then attempts secondary email forwarding to kontakt@bravexo.pl.
     */
    suspend fun submitGlobalAccessRequest(
        requestedUsername: String,
        email: String,
        note: String
    ): CloudAccessRequestOutcome = withContext(Dispatchers.IO) {
        val cleanUser = requestedUsername.trim()
        val cleanEmail = email.trim()
        val cleanNote = note.trim().take(400)

        if (!BravexoAuthSecurity.isValidUsername(cleanUser)) {
            return@withContext CloudAccessRequestOutcome(
                success = false,
                cloudSaved = false,
                emailDelivered = false,
                message = "Nazwa konta musi miec 3-32 znaki (litery, cyfry, ., _, -)."
            )
        }
        if (!BravexoAuthSecurity.isValidEmail(cleanEmail)) {
            return@withContext CloudAccessRequestOutcome(
                success = false,
                cloudSaved = false,
                emailDelivered = false,
                message = "Podaj poprawny adres email."
            )
        }

        val uid = try {
            requireUserId()
        } catch (_: Exception) {
            return@withContext CloudAccessRequestOutcome(
                success = false,
                cloudSaved = false,
                emailDelivered = false,
                message = "Najpierw polacz konto Google, aby wyslac wniosek globalnie."
            )
        }

        val docRef = db.collection(COL_REQUESTS).document()
        val path = docRef.path

        try {
            val payload = mapOf(
                "requesterUid" to uid,
                "requestedUsername" to cleanUser,
                "email" to cleanEmail,
                "note" to cleanNote,
                "status" to "PENDING",
                "deliveryStatus" to "Zapisano globalnie w panelu Bravexo",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            return@withContext CloudAccessRequestOutcome(
                success = false,
                cloudSaved = false,
                emailDelivered = false,
                message = "Blad zapisu wniosku w chmurze: ${e.localizedMessage ?: "sprobuj ponownie"}",
                requestedUsername = cleanUser,
                email = cleanEmail,
                note = cleanNote
            )
        }

        // Secondary email notification to kontakt@bravexo.pl
        val mailResult = AccessRequestMailer.sendAccessRequest(cleanUser, cleanEmail, cleanNote)
        val finalStatus = if (mailResult.deliveredAutomatically) {
            "Chmura Bravexo + email kontakt@bravexo.pl"
        } else {
            "Zapisano globalnie w panelu Administratora Bravexo"
        }

        try {
            docRef.update(
                mapOf(
                    "deliveryStatus" to finalStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }

        CloudAccessRequestOutcome(
            success = true,
            cloudSaved = true,
            emailDelivered = mailResult.deliveredAutomatically,
            message = mailResult.message,
            requestedUsername = cleanUser,
            email = cleanEmail,
            note = cleanNote
        )
    }

    /**
     * Admin-only global account creation (saved in Firestore /terminal_accounts).
     * Password is hashed with PBKDF2WithHmacSHA256 + random 16-byte salt before upload.
     */
    suspend fun adminCreateGlobalAccount(
        username: String,
        email: String,
        password: String,
        role: AccountRole,
        approveRequest: CloudAccessRequest? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        val cleanEmail = email.trim()
        if (!BravexoAuthSecurity.isValidUsername(cleanUser)) {
            return@withContext Result.failure(IllegalArgumentException("Nazwa konta musi miec 3-32 znaki (litery, cyfry, ., _, -)."))
        }
        if (!BravexoAuthSecurity.isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Podaj poprawny adres email."))
        }
        if (!BravexoAuthSecurity.isValidPassword(password)) {
            return@withContext Result.failure(IllegalArgumentException("Haslo musi miec co najmniej 8 znakow."))
        }

        val adminUid = try {
            requireUserId()
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }
        if (!checkIsCloudAdmin()) {
            return@withContext Result.failure(IllegalStateException("Brak uprawnien administratora."))
        }

        val docId = normalizeDocId(cleanUser)
        val path = "$COL_ACCOUNTS/$docId"
        try {
            val hashed = BravexoAuthSecurity.hashPassword(password.toCharArray())
            val boundUid = approveRequest?.requesterUid.orEmpty()
            val payload = mapOf(
                "username" to cleanUser,
                "usernameLower" to cleanUser.lowercase(),
                "email" to cleanEmail,
                "emailLower" to cleanEmail.lowercase(),
                "role" to role.key,
                "passwordHash" to hashed.hashBase64,
                "passwordSalt" to hashed.saltBase64,
                "ownerUid" to boundUid,
                "createdByUid" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existingDoc = db.collection(COL_ACCOUNTS).document(docId).get().await()
            if (existingDoc.exists()) {
                db.collection(COL_ACCOUNTS).document(docId).update(
                    mapOf(
                        "email" to cleanEmail,
                        "emailLower" to cleanEmail.lowercase(),
                        "role" to role.key,
                        "passwordHash" to hashed.hashBase64,
                        "passwordSalt" to hashed.saltBase64,
                        "ownerUid" to boundUid.ifBlank { existingDoc.getString("ownerUid").orEmpty() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection(COL_ACCOUNTS).document(docId).set(payload).await()
            }

            // If approving a request, mark it APPROVED globally in Firestore
            if (approveRequest != null && approveRequest.id.isNotBlank()) {
                db.collection(COL_REQUESTS).document(approveRequest.id).update(
                    mapOf(
                        "status" to "APPROVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // If granting ADMIN role and requesterUid is known, also register in /admins/{uid}
            if (role == AccountRole.ADMIN && boundUid.isNotBlank()) {
                db.collection(COL_ADMINS).document(boundUid).set(
                    mapOf(
                        "uid" to boundUid,
                        "email" to cleanEmail,
                        "username" to cleanUser,
                        "grantedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success("Zapisano globalne konto $cleanUser (${role.label})")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only password setup/rotation for the global brvterminal_admin account in Firestore.
     */
    suspend fun adminSetPrimaryAdminPassword(newPassword: String): Result<String> {
        if (!BravexoAuthSecurity.isValidPassword(newPassword)) {
            return Result.failure(IllegalArgumentException("Haslo musi miec co najmniej 8 znakow."))
        }
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Wymagane logowanie Google."))
        val email = user.email?.trim()?.ifBlank { AccessRequestMailer.SUPPORT_EMAIL }
            ?: AccessRequestMailer.SUPPORT_EMAIL
        return adminCreateGlobalAccount(
            username = PRIMARY_ADMIN_USERNAME,
            email = email,
            password = newPassword,
            role = AccountRole.ADMIN,
            approveRequest = null
        )
    }

    /**
     * Fetches the authenticated user's persisted profile & handle cooldown from /users/{uid}.
     */
    suspend fun fetchUserProfileFromCloud(): CloudUserProfileSync? = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext null
        val path = "$COL_USERS/$uid"
        try {
            val snap = db.collection(COL_USERS).document(uid).get().await()
            if (!snap.exists()) return@withContext null
            snap.toObject(CloudUserProfileSync::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    /**
     * Syncs trader profile & virtual balances globally under /users/{uid}.
     */
    suspend fun syncUserProfileToCloud(
        displayName: String,
        handle: String,
        bio: String,
        displayCurrency: String,
        solBalance: Double,
        usdcBalance: Double,
        xp: Long,
        lastHandleChangeMillis: Long = 0L
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext Result.success(Unit)
        val path = "$COL_USERS/$uid"
        try {
            val docRef = db.collection(COL_USERS).document(uid)
            val snap = docRef.get().await()
            val cleanName = displayName.trim().take(60).ifBlank { "Bravexo Trader" }
            val cleanHandle = handle.trim().take(40).ifBlank { "@bravexo" }
            val cleanBio = bio.trim().take(240)
            val cleanCurrency = if (displayCurrency.equals("USD", ignoreCase = true)) "USD" else "SOL"
            val safeSol = solBalance.coerceIn(0.0, 100_000_000.0)
            val safeUsdc = usdcBalance.coerceIn(0.0, 10_000_000_000.0)
            val safeXp = xp.coerceIn(0L, 100_000_000L)
            val safeLastHandleChange = lastHandleChangeMillis.coerceIn(0L, 9_999_999_999_999L)

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "displayCurrency" to cleanCurrency,
                        "solBalance" to safeSol,
                        "usdcBalance" to safeUsdc,
                        "xp" to safeXp,
                        "lastHandleChangeMillis" to safeLastHandleChange,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "displayCurrency" to cleanCurrency,
                        "solBalance" to safeSol,
                        "usdcBalance" to safeUsdc,
                        "xp" to safeXp,
                        "lastHandleChangeMillis" to safeLastHandleChange,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Real-time global earnings leaderboard stream from Firestore (/leaderboard).
     * 100% real data synced from actual app users; sorted descending by total PnL (USD).
     */
    fun observeGlobalLeaderboard(): Flow<List<CloudLeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COL_LEADERBOARD)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<CloudLeaderboardEntry> { it.totalPnlUsd }
                            .thenByDescending { it.realizedPnlSol }
                            .thenByDescending { it.closedTrades }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COL_LEADERBOARD)
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.IO)

    /**
     * Syncs the authenticated user's real paper-trading earnings to /leaderboard/{uid}.
     */
    suspend fun syncLeaderboardStats(
        username: String,
        displayName: String,
        handle: String,
        realizedPnlSol: Double,
        totalPnlSol: Double,
        totalPnlUsd: Double,
        winRatePercent: Double,
        closedTrades: Int,
        totalPortfolioSol: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext Result.success(Unit)
        val path = "$COL_LEADERBOARD/$uid"
        try {
            val cleanUser = username.trim().take(40).ifBlank { "trader_${uid.take(6)}" }
            val cleanName = displayName.trim().take(60).ifBlank { cleanUser }
            val cleanHandle = handle.trim().take(40).ifBlank { "@${cleanUser.lowercase()}" }
            val safeRealized = if (realizedPnlSol.isFinite()) realizedPnlSol.coerceIn(-100_000_000.0, 100_000_000.0) else 0.0
            val safeTotalSol = if (totalPnlSol.isFinite()) totalPnlSol.coerceIn(-100_000_000.0, 100_000_000.0) else 0.0
            val safeTotalUsd = if (totalPnlUsd.isFinite()) totalPnlUsd.coerceIn(-10_000_000_000.0, 10_000_000_000.0) else 0.0
            val safeWinRate = if (winRatePercent.isFinite()) winRatePercent.coerceIn(0.0, 100.0) else 0.0
            val safeClosed = closedTrades.coerceIn(0, 1_000_000)
            val safePortfolio = if (totalPortfolioSol.isFinite()) totalPortfolioSol.coerceIn(0.0, 100_000_000.0) else 0.0

            val payload = mapOf(
                "userId" to uid,
                "username" to cleanUser,
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "realizedPnlSol" to safeRealized,
                "totalPnlSol" to safeTotalSol,
                "totalPnlUsd" to safeTotalUsd,
                "winRatePercent" to safeWinRate,
                "closedTrades" to safeClosed,
                "totalPortfolioSol" to safePortfolio,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COL_LEADERBOARD).document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only: reject an incoming global access request.
     */
    suspend fun adminRejectAccessRequest(requestId: String): Result<String> = withContext(Dispatchers.IO) {
        if (requestId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nieprawidlowe ID wniosku."))
        }
        if (!checkIsCloudAdmin()) {
            return@withContext Result.failure(IllegalStateException("Brak uprawnien administratora."))
        }
        val path = "$COL_REQUESTS/$requestId"
        try {
            db.collection(COL_REQUESTS).document(requestId).update(
                mapOf(
                    "status" to "REJECTED",
                    "deliveryStatus" to "Odrzucony przez Administratora",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Odrzucono wniosek o dostep")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only: permanently delete an access request from Firestore.
     */
    suspend fun adminDeleteAccessRequest(requestId: String): Result<String> = withContext(Dispatchers.IO) {
        if (requestId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nieprawidlowe ID wniosku."))
        }
        if (!checkIsCloudAdmin()) {
            return@withContext Result.failure(IllegalStateException("Brak uprawnien administratora."))
        }
        val path = "$COL_REQUESTS/$requestId"
        try {
            db.collection(COL_REQUESTS).document(requestId).delete().await()
            Result.success("Usunieto wniosek z chmury")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only: delete a global terminal account and revoke its /admins and /leaderboard records if bound.
     */
    suspend fun adminDeleteGlobalAccount(account: CloudTerminalAccount): Result<String> = withContext(Dispatchers.IO) {
        if (account.id.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nieprawidlowe ID konta."))
        }
        if (account.usernameLower == PRIMARY_ADMIN_USERNAME.lowercase()) {
            return@withContext Result.failure(IllegalArgumentException("Nie mozna usunac glownego konta $PRIMARY_ADMIN_USERNAME."))
        }
        if (!checkIsCloudAdmin()) {
            return@withContext Result.failure(IllegalStateException("Brak uprawnien administratora."))
        }
        val path = "$COL_ACCOUNTS/${account.id}"
        try {
            db.collection(COL_ACCOUNTS).document(account.id).delete().await()
            if (account.ownerUid.isNotBlank()) {
                try {
                    db.collection(COL_ADMINS).document(account.ownerUid).delete().await()
                } catch (_: Exception) {
                    // May not exist for non-admin accounts
                }
                try {
                    db.collection(COL_LEADERBOARD).document(account.ownerUid).delete().await()
                } catch (_: Exception) {
                    // May not exist if user never synced leaderboard
                }
            }
            Result.success("Usunieto globalne konto ${account.username}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only: update a global account's role between USER and ADMIN.
     */
    suspend fun adminUpdateAccountRole(
        account: CloudTerminalAccount,
        newRole: AccountRole
    ): Result<String> = withContext(Dispatchers.IO) {
        if (account.id.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nieprawidlowe ID konta."))
        }
        if (account.usernameLower == PRIMARY_ADMIN_USERNAME.lowercase() && newRole != AccountRole.ADMIN) {
            return@withContext Result.failure(IllegalArgumentException("Glowne konto $PRIMARY_ADMIN_USERNAME musi posiadac role ADMIN."))
        }
        if (!checkIsCloudAdmin()) {
            return@withContext Result.failure(IllegalStateException("Brak uprawnien administratora."))
        }
        val path = "$COL_ACCOUNTS/${account.id}"
        try {
            db.collection(COL_ACCOUNTS).document(account.id).update(
                mapOf(
                    "role" to newRole.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (account.ownerUid.isNotBlank()) {
                if (newRole == AccountRole.ADMIN) {
                    db.collection(COL_ADMINS).document(account.ownerUid).set(
                        mapOf(
                            "uid" to account.ownerUid,
                            "email" to account.email,
                            "username" to account.username,
                            "grantedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    try {
                        db.collection(COL_ADMINS).document(account.ownerUid).delete().await()
                    } catch (_: Exception) {
                        // Ignore if not present
                    }
                }
            }
            Result.success("Zmieniono role ${account.username} na ${newRole.label}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
