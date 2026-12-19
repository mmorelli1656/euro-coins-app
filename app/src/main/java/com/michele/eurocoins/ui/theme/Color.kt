package com.michele.eurocoins.ui.theme

import androidx.compose.ui.graphics.Color

// Palette "moneta" (rifatta il 2026-12-19, mockup "ora / nuova" approvato): fondi quasi neutri, così il
// colore lo portano le foto delle monete; UN solo colore d'azione (verde-petrolio, erede del verdigris)
// in due intensità, piena per le azioni e tenue per le selezioni; oro "nordic gold" come accento
// decorativo (€ dei segnaposto, avviso del designer incerto); rosso solo per il distruttivo.
// Prima: fondo grigio-verde BEC8BB / nero oliva 0F110B, lilla per le selezioni, viola per il campo
// prezzo, bronzo per l'accento, e testo secondario uguale al testo (nessuna gerarchia).
val VerdigrisLight = Color(0xFF2F6B57)
val VerdigrisDark = Color(0xFF86D3B4)
val OnVerdigrisDark = Color(0xFF06281E)
val GoldLight = Color(0xFFA97A1F)
val GoldDark = Color(0xFFE2B95C)
val InkLight = Color(0xFF17201B)
val InkDark = Color(0xFFE6ECE8)
/** Testo secondario: ~6:1 sulle card e sul fondo, sempre leggibile ma un gradino sotto il testo. */
val InkMutedLight = Color(0xFF56635B)
val InkMutedDark = Color(0xFFA1AEA7)
// EEF1EC e non F3F5F1 (restyling A, 2026-12-19): senza contorni le card bianche devono staccarsi dal fondo solo per tono.
val BackgroundLight = Color(0xFFEEF1EC)
val BackgroundDark = Color(0xFF0E1211)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceDark = Color(0xFF1A201E)
// Contorni delle card e filetti: più chiari di prima (8A968A / 4A4F3A) perché non sembrino scatole, ma
// non troppo: molti filetti li usano al 20-40% e sparirebbero.
val OutlineLight = Color(0xFFA9B5AC)
val OutlineDark = Color(0xFF3D4945)
val OutlineVariantLight = Color(0xFFDDE3DD)
val OutlineVariantDark = Color(0xFF2A3330)

// Selezione (segmento attivo, chip scelti, segnaposto delle monete senza foto): verde menta tenue,
// al posto del lilla (chiaro) e del grigio-viola predefinito di Material (scuro), che stonavano col verde.
val MintLight = Color(0xFFD3E8DC)
val OnMintLight = Color(0xFF0E3B2D)
val MintDark = Color(0xFF24483C)
val OnMintDark = Color(0xFFCDEFE0)

// Campo prezzo del pannello "My collection" (bordo a riposo, e "€" + bordo in focus) e bordo della
// finitura spuntata: verde al posto del viola, così l'app ha un solo colore d'azione.
// Le varianti scure sono chiare, perché sul fondo scuro serve il contrario.
val PriceFieldLight = Color(0xFF3F7C67)
val PriceFieldFocusLight = Color(0xFF1E5443)
val PriceFieldDark = Color(0xFF6FBF9F)
val PriceFieldFocusDark = Color(0xFFBFEFDB)

// Tile della Home nel tema scuro: verde profondo con testo chiaro, al posto del primario (troppo
// luminoso a tutta tile). Nel chiaro resta primary.
val TileDark = Color(0xFF1E4A3C)

/** Fondo della pillola OWNED sulle superfici bianche fisse (Hero) e nel tema chiaro. */
val OwnedBadgeLight = Color(0xFF1E5443)
