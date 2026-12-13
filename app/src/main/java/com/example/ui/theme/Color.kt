package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.domain.model.LaunchpadFilter

// Bravexo Obsidian Cyber-Glass Palette (Official bravexo.pl colors + cosmic neon accents)
val BravexoBgDeep = Color(0xFF030712)
val BravexoBgSurface = Color(0xFF050B1C)
val BravexoGlassFill = Color(0xC4091226)
val BravexoGlassFillElevated = Color(0xE60D1933)
val BravexoGlassBorder = Color(0x3D7DD3FC)
val BravexoGlassBorderBright = Color(0x8063AAEC)

// Official bravexo.pl signature brand spectrum
val BravexoBrandBlue = Color(0xFF63AAEC)
val BravexoBrandTeal = Color(0xFF6FD4D5)
val BravexoMist = Color(0xFFB2D9DF)
val BravexoNeonCyan = Color(0xFF22D3EE)
val BravexoAuroraViolet = Color(0xFF818CF8)
val BravexoPlasmaPurple = Color(0xFFA855F7)

val BravexoIceLight = Color(0xFF7DD3FC)
val BravexoIcePrimary = Color(0xFF38BDF8)
val BravexoCobalt = Color(0xFF1D4ED8)
val BravexoSapphire = Color(0xFF0F2B66)
val BravexoMidnight = Color(0xFF07132C)

val BravexoBuyGreen = Color(0xFF34D399)
val BravexoBuyGreenBright = Color(0xFF10B981)
val BravexoBuyGreenDim = Color(0x2B34D399)
val BravexoSellRose = Color(0xFFFB7185)
val BravexoSellRoseDim = Color(0x2BFB7185)
val BravexoWarnAmber = Color(0xFFFBBF24)
val BravexoWarnAmberDim = Color(0x2BFBBF24)

val BravexoTextPrimary = Color(0xFFF8FAFC)
val BravexoTextSecondary = Color(0xFF94A3B8)
val BravexoTextMuted = Color(0xFF64748B)

// Signature Launchpad Accent Colors
val LaunchpadPumpColor = Color(0xFF34D399)
val LaunchpadBonkColor = Color(0xFFFB923C)
val LaunchpadLabColor = Color(0xFF38BDF8)
val LaunchpadMeteoraColor = Color(0xFFF472B6)
val LaunchpadMoonshotColor = Color(0xFFA855F7)
val LaunchpadBelieveColor = Color(0xFF63AAEC)
val LaunchpadBoopColor = Color(0xFFFBBF24)
val LaunchpadDexColor = Color(0xFF94A3B8)

fun launchpadAccentColor(launchpadKey: String): Color = when (LaunchpadFilter.fromKey(launchpadKey)) {
    LaunchpadFilter.PUMP_FUN -> LaunchpadPumpColor
    LaunchpadFilter.LETSBONK -> LaunchpadBonkColor
    LaunchpadFilter.LAUNCHLAB -> LaunchpadLabColor
    LaunchpadFilter.METEORA_DBC -> LaunchpadMeteoraColor
    LaunchpadFilter.MOONSHOT -> LaunchpadMoonshotColor
    LaunchpadFilter.BELIEVE -> LaunchpadBelieveColor
    LaunchpadFilter.BOOP -> LaunchpadBoopColor
    LaunchpadFilter.DEX, LaunchpadFilter.ALL -> LaunchpadDexColor
}
