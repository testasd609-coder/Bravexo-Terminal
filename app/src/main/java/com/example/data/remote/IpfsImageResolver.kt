package com.example.data.remote

/**
 * Resolves Pump.fun, Jupiter CDN, GeckoTerminal CDN, DexScreener CDN, IPFS, Pinata, and Arweave URIs
 * into fast, reliable HTTPS image URLs with ordered fallback gateways.
 */
object IpfsImageResolver {
    private val ipfsGateways = listOf(
        "https://ipfs.io/ipfs/",
        "https://pump.mypinata.cloud/ipfs/",
        "https://dweb.link/ipfs/",
        "https://gateway.pinata.cloud/ipfs/"
    )

    fun normalizeUrl(rawUrl: String?): String {
        val url = rawUrl?.trim().orEmpty()
        if (url.isEmpty() || url.equals("missing.png", ignoreCase = true) || url.equals("null", ignoreCase = true)) {
            return ""
        }

        if (url.startsWith("ipfs://", ignoreCase = true)) {
            val cidPath = url.removePrefix("ipfs://").removePrefix("ipfs/").trimStart('/')
            return if (cidPath.isNotBlank()) "${ipfsGateways.first()}$cidPath" else ""
        }

        if (url.startsWith("ar://", ignoreCase = true)) {
            val tx = url.removePrefix("ar://").trimStart('/')
            return if (tx.isNotBlank()) "https://arweave.net/$tx" else ""
        }

        val ipfsMarker = "/ipfs/"
        val idx = url.indexOf(ipfsMarker, ignoreCase = true)
        if (idx >= 0) {
            val cidPath = url.substring(idx + ipfsMarker.length).trimStart('/')
            if (cidPath.isNotEmpty()) {
                return "${ipfsGateways.first()}$cidPath"
            }
        }

        if (url.startsWith("http://", ignoreCase = true)) {
            return "https://${url.removePrefix("http://")}"
        }

        return if (url.startsWith("https://", ignoreCase = true)) url else ""
    }

    fun fallbackCandidates(rawUrl: String?): List<String> {
        val url = rawUrl?.trim().orEmpty()
        if (url.isEmpty() || url.equals("missing.png", ignoreCase = true) || url.equals("null", ignoreCase = true)) {
            return emptyList()
        }

        val cidPath = extractCidPath(url)
        if (cidPath != null) {
            return ipfsGateways.map { "$it$cidPath" }
        }

        val normalized = normalizeUrl(url)
        return if (normalized.isNotEmpty()) listOf(normalized) else emptyList()
    }

    private fun extractCidPath(url: String): String? {
        if (url.startsWith("ipfs://", ignoreCase = true)) {
            return url.removePrefix("ipfs://").removePrefix("ipfs/").trimStart('/').takeIf { it.isNotEmpty() }
        }
        val marker = "/ipfs/"
        val idx = url.indexOf(marker, ignoreCase = true)
        if (idx >= 0) {
            return url.substring(idx + marker.length).trimStart('/').takeIf { it.isNotEmpty() }
        }
        return null
    }
}
