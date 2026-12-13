package com.example.util

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LanguageState
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Zero-permission country & language detector for Bravexo Terminal.
 *
 * Startup priority when language is set to AUTO:
 * - On real physical devices:
 *   1. Immediate synchronous signal: persisted residential IP country -> SIM/Network ISO -> TimeZone -> Locale
 *   2. Background IP geolocation scan (ipwho.is with ipapi.co fallback), automatically ignoring
 *      cloud datacenter / hosting IPs (GCP, AWS, Azure, Hetzner, Cloudflare, etc.) so VPNs or
 *      cloud proxies never force an unexpected language.
 * - On Android emulators (including cloud-streamed emulators hosted in European/US datacenters):
 *   Uses device Locale & TimeZone directly instead of the hosting datacenter's IP address,
 *   preventing false German/other overrides when the emulator server sits in Frankfurt.
 */
class RegionLanguageManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(3500, TimeUnit.MILLISECONDS)
        .readTimeout(3500, TimeUnit.MILLISECONDS)
        .build()

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<LanguageState> = _state.asStateFlow()

    fun currentStrings(): AppStrings = stringsFor(_state.value.resolvedLanguage)

    fun selectLanguage(option: AppLanguage, scope: CoroutineScope) {
        prefs.edit().putString(KEY_SELECTED_LANG, option.code).apply()
        val current = _state.value
        val resolved = if (option == AppLanguage.AUTO) {
            mapCountryToLanguage(current.detectedCountryCode)
        } else {
            option
        }
        _state.value = current.copy(
            selectedOption = option,
            resolvedLanguage = resolved,
            detectionSource = if (option == AppLanguage.AUTO) current.detectionSource.ifBlank { "REGION" } else "MANUAL"
        )
        if (option == AppLanguage.AUTO) {
            scanRegionAsync(scope)
        }
    }

    fun scanRegionAsync(scope: CoroutineScope) {
        scope.launch {
            _state.update { it.copy(isScanningRegion = true) }

            // On emulators (e.g. cloud-hosted streaming emulators in Frankfurt/EU datacenters),
            // never let the server's datacenter IP override the device's actual Locale/TimeZone.
            if (isEmulatorDevice()) {
                val (iso, source) = detectDeviceCountrySync(isEmulator = true)
                val countryName = displayCountryName(iso)
                _state.update { prev ->
                    val resolved = if (prev.selectedOption == AppLanguage.AUTO) {
                        mapCountryToLanguage(iso)
                    } else {
                        prev.selectedOption
                    }
                    prev.copy(
                        resolvedLanguage = resolved,
                        detectedCountryCode = iso,
                        detectedCountryName = countryName,
                        detectionSource = if (prev.selectedOption == AppLanguage.AUTO) source else "MANUAL",
                        isScanningRegion = false
                    )
                }
                return@launch
            }

            val ipGeo = fetchCountryFromIp()
            if (ipGeo != null && ipGeo.isoCode.length == 2 && !ipGeo.isCloudDatacenter) {
                prefs.edit()
                    .putInt(KEY_CACHE_VERSION, CACHE_VERSION)
                    .putString(KEY_LAST_COUNTRY_CODE, ipGeo.isoCode)
                    .putString(KEY_LAST_COUNTRY_NAME, ipGeo.countryName)
                    .apply()
                _state.update { prev ->
                    val resolved = if (prev.selectedOption == AppLanguage.AUTO) {
                        mapCountryToLanguage(ipGeo.isoCode)
                    } else {
                        prev.selectedOption
                    }
                    prev.copy(
                        resolvedLanguage = resolved,
                        detectedCountryCode = ipGeo.isoCode,
                        detectedCountryName = ipGeo.countryName,
                        detectionSource = if (prev.selectedOption == AppLanguage.AUTO) "IP" else "MANUAL",
                        isScanningRegion = false
                    )
                }
            } else {
                // Cloud/VPN IP or offline -> fall back cleanly to device SIM/TimeZone/Locale
                val (iso, source) = detectDeviceCountrySync(isEmulator = false)
                val countryName = displayCountryName(iso)
                _state.update { prev ->
                    val resolved = if (prev.selectedOption == AppLanguage.AUTO) {
                        mapCountryToLanguage(iso)
                    } else {
                        prev.selectedOption
                    }
                    prev.copy(
                        resolvedLanguage = resolved,
                        detectedCountryCode = iso,
                        detectedCountryName = countryName,
                        detectionSource = if (prev.selectedOption == AppLanguage.AUTO) source else "MANUAL",
                        isScanningRegion = false
                    )
                }
            }
        }
    }

    private fun buildInitialState(): LanguageState {
        // Purge any stale cached datacenter IP country from v1 cache
        val cachedVersion = prefs.getInt(KEY_CACHE_VERSION, 0)
        if (cachedVersion < CACHE_VERSION) {
            prefs.edit()
                .remove(KEY_LAST_COUNTRY_CODE)
                .remove(KEY_LAST_COUNTRY_NAME)
                .putInt(KEY_CACHE_VERSION, CACHE_VERSION)
                .apply()
        }

        val emulator = isEmulatorDevice()
        val savedOption = AppLanguage.fromCode(prefs.getString(KEY_SELECTED_LANG, AppLanguage.AUTO.code))
        val cachedIso = if (emulator) {
            ""
        } else {
            prefs.getString(KEY_LAST_COUNTRY_CODE, "").orEmpty().uppercase(Locale.US)
        }
        val cachedName = if (emulator) {
            ""
        } else {
            prefs.getString(KEY_LAST_COUNTRY_NAME, "").orEmpty()
        }

        val (iso, source) = if (cachedIso.length == 2) {
            cachedIso to "IP"
        } else {
            detectDeviceCountrySync(isEmulator = emulator)
        }
        val countryName = cachedName.ifBlank { displayCountryName(iso) }
        val resolved = if (savedOption == AppLanguage.AUTO) {
            mapCountryToLanguage(iso)
        } else {
            savedOption
        }
        return LanguageState(
            selectedOption = savedOption,
            resolvedLanguage = resolved,
            detectedCountryCode = iso,
            detectedCountryName = countryName,
            detectionSource = if (savedOption == AppLanguage.AUTO) source else "MANUAL",
            isScanningRegion = false
        )
    }

    private fun detectDeviceCountrySync(isEmulator: Boolean): Pair<String, String> {
        if (!isEmulator) {
            try {
                val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                val netIso = tm?.networkCountryIso?.trim()?.uppercase(Locale.US).orEmpty()
                if (netIso.length == 2) return netIso to "NETWORK"
                val simIso = tm?.simCountryIso?.trim()?.uppercase(Locale.US).orEmpty()
                if (simIso.length == 2) return simIso to "SIM"
            } catch (_: Exception) {
                // Ignore on devices without telephony hardware
            }
        }

        // Check device language first on emulators so explicit pl/de/es locale always wins cleanly
        val localeLang = Locale.getDefault().language.lowercase(Locale.US)
        if (isEmulator) {
            when (localeLang) {
                "pl" -> return "PL" to "LOCALE"
                "de" -> return "DE" to "LOCALE"
                "es" -> return "ES" to "LOCALE"
            }
        }

        val tzId = TimeZone.getDefault().id
        val tzIso = mapTimeZoneToCountry(tzId)
        if (tzIso != null) return tzIso to "TIMEZONE"

        val localeCountry = Locale.getDefault().country.trim().uppercase(Locale.US)
        if (localeCountry.length == 2) return localeCountry to "LOCALE"

        return when (localeLang) {
            "pl" -> "PL" to "LOCALE"
            "de" -> "DE" to "LOCALE"
            "es" -> "ES" to "LOCALE"
            else -> "US" to "DEFAULT"
        }
    }

    private data class IpGeoResult(
        val isoCode: String,
        val countryName: String,
        val isCloudDatacenter: Boolean
    )

    private suspend fun fetchCountryFromIp(): IpGeoResult? = withContext(Dispatchers.IO) {
        // Primary: ipwho.is (returns country_code, country, and connection.org / connection.isp)
        try {
            val req = Request.Builder()
                .url("https://ipwho.is/?fields=success,country,country_code,connection")
                .header("Accept", "application/json")
                .header("User-Agent", "BravexoTerminal/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        if (json.optBoolean("success", true)) {
                            val iso = json.optString("country_code", "").trim().uppercase(Locale.US)
                            val country = json.optString("country", "").trim()
                            val conn = json.optJSONObject("connection")
                            val isp = conn?.optString("isp", "").orEmpty()
                            val org = conn?.optString("org", "").orEmpty()
                            if (iso.length == 2) {
                                return@withContext IpGeoResult(
                                    isoCode = iso,
                                    countryName = country.ifBlank { iso },
                                    isCloudDatacenter = isCloudDatacenterOrg(isp, org)
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Try fallback
        }

        // Secondary: ipapi.co
        try {
            val req = Request.Builder()
                .url("https://ipapi.co/json/")
                .header("Accept", "application/json")
                .header("User-Agent", "BravexoTerminal/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val iso = json.optString("country_code", "").trim().uppercase(Locale.US)
                        val country = json.optString("country_name", "").trim()
                        val org = json.optString("org", "").trim()
                        if (iso.length == 2) {
                            return@withContext IpGeoResult(
                                isoCode = iso,
                                countryName = country.ifBlank { iso },
                                isCloudDatacenter = isCloudDatacenterOrg(org, "")
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Network unavailable; keep sync fallback
        }

        null
    }

    private fun displayCountryName(iso: String): String =
        if (iso.length == 2) Locale("", iso).getDisplayCountry(Locale.ENGLISH).ifBlank { iso } else "Global"

    companion object {
        private const val PREFS_NAME = "bravexo_region_i18n"
        private const val KEY_SELECTED_LANG = "selected_language_code"
        private const val KEY_LAST_COUNTRY_CODE = "last_country_code"
        private const val KEY_LAST_COUNTRY_NAME = "last_country_name"
        private const val KEY_CACHE_VERSION = "region_cache_version"
        private const val CACHE_VERSION = 2

        private val GERMAN_COUNTRIES = setOf("DE", "AT", "CH", "LI")
        private val SPANISH_COUNTRIES = setOf(
            "ES", "MX", "AR", "CO", "CL", "PE", "VE", "EC", "GT",
            "CU", "BO", "DO", "HN", "PY", "SV", "NI", "CR", "PA", "UY"
        )
        private val CLOUD_DATACENTER_KEYWORDS = listOf(
            "google llc", "google cloud", "amazon.com", "amazon web services", "aws",
            "microsoft corporation", "azure", "digitalocean", "hetzner", "ovh",
            "cloudflare", "linode", "akamai", "vultr", "oracle cloud", "fastly", "datacamp"
        )

        fun isEmulatorDevice(): Boolean {
            val fp = Build.FINGERPRINT.lowercase(Locale.US)
            val model = Build.MODEL.lowercase(Locale.US)
            val brand = Build.BRAND.lowercase(Locale.US)
            val device = Build.DEVICE.lowercase(Locale.US)
            val product = Build.PRODUCT.lowercase(Locale.US)
            val hardware = Build.HARDWARE.lowercase(Locale.US)
            val manufacturer = Build.MANUFACTURER.lowercase(Locale.US)
            return fp.startsWith("generic") ||
                fp.contains("unknown") ||
                fp.contains("emulator") ||
                model.contains("google_sdk") ||
                model.contains("emulator") ||
                model.contains("android sdk built for") ||
                model.contains("cuttlefish") ||
                manufacturer.contains("genymotion") ||
                hardware.contains("goldfish") ||
                hardware.contains("ranchu") ||
                hardware.contains("cutf") ||
                product.contains("sdk") ||
                product.contains("emulator") ||
                product.contains("simulator") ||
                product.contains("cuttlefish") ||
                (brand.startsWith("generic") && device.startsWith("generic"))
        }

        private fun isCloudDatacenterOrg(isp: String, org: String): Boolean {
            val combined = "$isp $org".lowercase(Locale.US)
            if (combined.isBlank()) return false
            return CLOUD_DATACENTER_KEYWORDS.any { combined.contains(it) }
        }

        fun mapCountryToLanguage(isoCode: String): AppLanguage {
            val upper = isoCode.trim().uppercase(Locale.US)
            return when {
                upper == "PL" -> AppLanguage.PL
                upper in GERMAN_COUNTRIES -> AppLanguage.DE
                upper in SPANISH_COUNTRIES -> AppLanguage.ES
                else -> AppLanguage.EN
            }
        }

        private fun mapTimeZoneToCountry(tzId: String): String? = when (tzId) {
            "Europe/Warsaw", "Poland" -> "PL"
            "Europe/Berlin", "Europe/Busingen" -> "DE"
            "Europe/Vienna" -> "AT"
            "Europe/Zurich" -> "CH"
            "Europe/Madrid", "Atlantic/Canary" -> "ES"
            "America/Mexico_City", "America/Cancun", "America/Monterrey" -> "MX"
            "America/Argentina/Buenos_Aires" -> "AR"
            "America/Bogota" -> "CO"
            "America/Lima" -> "PE"
            "America/Santiago" -> "CL"
            else -> null
        }
    }
}
