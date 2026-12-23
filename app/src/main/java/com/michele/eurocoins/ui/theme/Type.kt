package com.michele.eurocoins.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R

// Serif SOLO per l'identità "catalogo": titolo delle barre in alto (titleLarge), titoli delle due schede
// della Home e anni/tagli grandi di Years e Values (headlineMedium). Tutto il resto (titleMedium, corpo,
// etichette, contatori) è sans di sistema. I titleLarge che NON sono barre (invito backup, Filter & sort)
// passano da `.copy(fontFamily = FontFamily.Default)`.
//
// Il serif è Fraunces (SIL OFL 1.1, github.com/undercasetype/Fraunces), taglia ottica 9pt SemiBold:
// UN solo file statico in res/font (108 KB), scelto dal proprietario il 2026-12-20 dopo mockup contro
// Noto Serif di sistema, Newsreader, Source Serif 4, DM Serif Display, Instrument Serif e "tutto sans".
// Il 9pt ha meno contrasto del 72pt e regge meglio nel tema scuro e con il font al 130%. Il SemiBold
// di Fraunces ha già la presenza del Bold di Noto: gli stili chiedono SemiBold, così niente grassetto
// sintetico (la famiglia ha un solo peso).
val Fraunces = FontFamily(Font(R.font.fraunces_9pt_semibold, FontWeight.SemiBold))

val EuroCoinsTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)
