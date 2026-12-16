package com.example.treenikalenteri.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * Seurojen omat värit. Samaa väriä käytetään seuramerkissä listassa ja
 * tietonäkymässä. Valkoisen tekstin kontrasti molempiin on yli 4.5:1 (WCAG AA).
 */
val TkaVari = Color(0xFF1F5FA8)     // sininen
val TamtkdVari = Color(0xFFB3261E)  // punainen

fun seuranVari(seura: String): Color = when (seura) {
    "TKA" -> TkaVari
    "TamTKD" -> TamtkdVari
    else -> Color.DarkGray
}

// Neutraali harmaansininen paletti. Material 3:n oletus on violettisävyinen,
// joten pinnat ja reunaviivat määritellään itse.
private val VaaleaVarit = lightColorScheme(
    primary = Color(0xFF2E3A47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E3F1),
    onPrimaryContainer = Color(0xFF0F1B27),
    secondaryContainer = Color(0xFFDCE3EB),
    onSecondaryContainer = Color(0xFF161C22),
    tertiaryContainer = Color(0xFFFFE9C7),    // varoituslaatikko (keltainen)
    onTertiaryContainer = Color(0xFF3D2A00),
    background = Color(0xFFF4F6F8),
    onBackground = Color(0xFF181C20),
    surface = Color(0xFFF4F6F8),
    onSurface = Color(0xFF181C20),
    onSurfaceVariant = Color(0xFF46505A),
    surfaceContainerHighest = Color.White,     // korttien tausta
    surfaceContainerHigh = Color(0xFFEAEEF2),
    surfaceContainer = Color(0xFFEFF2F5),
    outline = Color(0xFF747E88),
    outlineVariant = Color(0xFFC3CAD2),
)

private val TummatVarit = darkColorScheme(
    primary = Color(0xFFB8C8DA),
    onPrimary = Color(0xFF15202B),
    primaryContainer = Color(0xFF2E3A47),
    onPrimaryContainer = Color(0xFFD7E3F1),
    secondaryContainer = Color(0xFF39434E),
    onSecondaryContainer = Color(0xFFDCE3EB),
    tertiaryContainer = Color(0xFF5A4300),
    onTertiaryContainer = Color(0xFFFFE9C7),
    background = Color(0xFF111418),
    surface = Color(0xFF111418),
    surfaceContainerHighest = Color(0xFF232A31),
    outlineVariant = Color(0xFF3F4852),
)

/**
 * Sovelluksen teema. Dynaamiset (taustakuvasta johdetut) värit on jätetty pois,
 * jotta seurojen värit erottuvat aina samalla tavalla.
 */
@Composable
fun TreenikalenteriTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) TummatVarit else VaaleaVarit,
        content = content
    )
}
