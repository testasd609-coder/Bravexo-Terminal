package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AccessRequestDispatchResult(
    val deliveredAutomatically: Boolean,
    val statusCode: Int,
    val message: String
)

/**
 * Secondary email notification forwarder to kontakt@bravexo.pl over HTTPS.
 * Primary storage & delivery happens globally via Firebase Firestore (/access_requests).
 */
object AccessRequestMailer {
    const val SUPPORT_EMAIL = "kontakt@bravexo.pl"
    private const val ENDPOINT_URL = "https://formsubmit.co/ajax/kontakt@bravexo.pl"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun sendAccessRequest(
        requestedUsername: String,
        email: String,
        note: String
    ): AccessRequestDispatchResult = withContext(Dispatchers.IO) {
        try {
            val cleanUser = requestedUsername.trim().take(48)
            val cleanEmail = email.trim().take(120)
            val cleanNote = note.trim().take(400).ifBlank { "Brak dodatkowej notatki" }

            val formBody = FormBody.Builder()
                .add("Nazwa konta", cleanUser)
                .add("Email", cleanEmail)
                .add("Notatka", cleanNote)
                .add("Aplikacja", "Bravexo Terminal Android")
                .add("_replyto", cleanEmail)
                .add("_subject", "Bravexo Terminal - Nowa prosba o dostep ($cleanUser)")
                .add("_template", "table")
                .add("_captcha", "false")
                .build()

            val request = Request.Builder()
                .url(ENDPOINT_URL)
                .header("Accept", "application/json")
                .header("Referer", "https://bravexo.pl/")
                .header("Origin", "https://bravexo.pl")
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .post(formBody)
                .build()

            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val ok = resp.isSuccessful && (body.contains("true", ignoreCase = true) || resp.code in 200..299)
                if (ok) {
                    AccessRequestDispatchResult(
                        deliveredAutomatically = true,
                        statusCode = resp.code,
                        message = "Wniosek wyslano globalnie do panelu Bravexo oraz na $SUPPORT_EMAIL."
                    )
                } else {
                    AccessRequestDispatchResult(
                        deliveredAutomatically = false,
                        statusCode = resp.code,
                        message = "Wniosek zapisano globalnie w panelu Administratora Bravexo. Mozesz tez wyslac kopie emailem na $SUPPORT_EMAIL."
                    )
                }
            }
        } catch (_: Exception) {
            AccessRequestDispatchResult(
                deliveredAutomatically = false,
                statusCode = -1,
                message = "Wniosek zapisano globalnie w panelu Administratora Bravexo. Mozesz tez wyslac kopie emailem na $SUPPORT_EMAIL."
            )
        }
    }
}
