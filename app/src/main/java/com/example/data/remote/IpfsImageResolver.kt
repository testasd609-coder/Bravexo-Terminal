package com.example.data.remote

/**
 * Resolves Pump.fun, IPFS, Pinata, Cloudflare, and Arweave URIs to fast, reliable HTTPS image URLs
 * with ordered fallback gateways so real Pump.fun token avatars load cleanly.
 */
object IpfsImageResolver {
    private val ipfsGateways = listOf(
        "https://pump.mypinata.cloud/ipfs/",
        "https://ipfs.io/ipfs/",
        "https://dweb.link/ipfs/",
        "https://gateway.pinata.cloud/ipfs/"
    )

    fun normalizeUrl(rawUrl: String?): String {
        val url = rawUrl?.trim().orEmpty()
        if (url.isEmpty()) return ""

        if (url.startsWith("ipfs://", ignoreCase = true)) {
            val cidPath = url.removePrefix("ipfs://").removePrefix("ipfs/").trimStart('/')
            return "${ipfsGateways.first()}$cidPath"
        }

        if (url.startsWith("ar://", ignoreCase = true)) {
            val tx = url.removePrefix("ar://").trimStart('/')
            return "https://arweave.net/$tx"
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

        return url
    }

    fun fallbackCandidates(rawUrl: String?): List<String> {
        val url = rawUrl?.trim().orEmpty()
        if (url.isEmpty()) return emptyList()

        val cidPath = extractCidPath(url)
        if (cidPath != null) {
            return ipfsGateways.map { "$it$cidPath" }
        }

        val normalized = normalizeUrl(url)
        return if (normalized.isNotEmpty()) listOf(normalized) else emptyList()
    }

    private fun extractCidPath(url: String): String? {
        if (url.startsWith("ipfs://", ignoreCase = true)) {
            return url.removePrefix("ipfs://").removePrefix("ipfs/").trimStart('/')
        }
        val marker = "/ipfs/"
        val idx = url.indexOf(marker, ignoreCase = true)
        if (idx >= 0) {
            return url.substring(idx + marker.length).trimStart('/').takeIf { it.isNotEmpty() }
        }
        return null
    }
}
