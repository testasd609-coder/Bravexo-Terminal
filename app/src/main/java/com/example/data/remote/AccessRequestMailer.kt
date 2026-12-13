package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AccessRequestDispatchResult(
    val deliveredAutomatically: Boolean,
    val statusCode: Int,
    val message: String
)

/**
 * Automatically dispatches account access requests to kontakt@bravexo.pl over HTTPS.
 */
object AccessRequestMailer {
    const val SUPPORT_EMAIL = "kontakt@bravexo.pl"
    private const val ENDPOINT_URL = "https://formsubmit.co/ajax/kontakt@bravexo.pl"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendAccessRequest(
        requestedUsername: String,
        email: String,
        note: String
    ): AccessRequestDispatchResult = withContext(Dispatchers.IO) {
        try {
            val cleanUser = requestedUsername.trim().take(48)
            val cleanEmail = email.trim().take(120)
            val cleanNote = note.trim().take(400).ifBlank { "Brak dodatkowej notatki" }

            val payload = JSONObject().apply {
                put("Nazwa konta", cleanUser)
                put("Email", cleanEmail)
                put("Notatka", cleanNote)
                put("Aplikacja", "Bravexo Terminal Android")
                put("_replyto", cleanEmail)
                put("_subject", "Bravexo Terminal - Nowa prosba o dostep ($cleanUser)")
                put("_template", "table")
                put("_captcha", "false")
            }

            val request = Request.Builder()
                .url(ENDPOINT_URL)
                .header("Accept", "application/json")
                .header("Referer", "https://bravexo.pl/")
                .header("Origin", "https://bravexo.pl")
                .header("User-Agent", "BravexoTerminalAndroid/1.0")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val ok = resp.isSuccessful && (body.contains("true", ignoreCase = true) || resp.code in 200..299)
                if (ok) {
                    AccessRequestDispatchResult(
                        deliveredAutomatically = true,
                        statusCode = resp.code,
                        message = "Wniosek wyslany automatycznie na $SUPPORT_EMAIL"
                    )
                } else {
                    AccessRequestDispatchResult(
                        deliveredAutomatically = false,
                        statusCode = resp.code,
                        message = "Zapisano wniosek lokalnie (serwer pocztowy zwrocil HTTP ${resp.code}). Mozesz tez wyslac go aplikacja pocztowa."
                    )
                }
            }
        } catch (e: Exception) {
            AccessRequestDispatchResult(
                deliveredAutomatically = false,
                statusCode = -1,
                message = "Brak polaczenia z serwerem pocztowym — wniosek zapisano lokalnie. Mozesz wyslac go jednym kliknieciem przez poczte."
            )
        }
    }
}
