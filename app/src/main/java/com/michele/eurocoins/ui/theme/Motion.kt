package com.michele.eurocoins.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing

/**
 * Le durate (ms) e le curve dei movimenti dell'app: ogni valore nuovo si prende da qui. Prima ogni schermata aveva i suoi
 * (150, 180, 200, 220, qualche molla) e movimenti uguali non finivano insieme.
 *
 * Fuori da qui, apposta: la dissolvenza tra le pagine (`EuroCoinsNavHost`) e la salita delle barre a onda (2000 ms), tarate
 * a parte sul telefono.
 */
object Motion {
    /** Un colore o un bordo che cambia sotto il dito, una foto che compare. */
    const val SHORT = 120

    /** Qualcosa che si apre, si chiude o cambia misura sul posto. */
    const val NORMAL = 220

    /** Qualcosa che attraversa un pezzo di schermo (la barra di ricerca). */
    const val LARGE = 300

    /** I numeri e gli anelli che raccontano la collezione: da zero, o della sola differenza tornando indietro. */
    const val STORY_OPEN = 1600
    const val STORY_UPDATE = 1000

    /** Attesa prima di un racconto: lascia finire la dissolvenza tra le pagine, o comincerebbe senza essere visto. */
    const val STORY_DELAY = 200

    /** Cambi di misura e di valore. */
    val Standard: Easing = FastOutSlowInEasing

    /** Entrate e uscite dallo schermo: parte decisa e rallenta a lungo. */
    val Decisive: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}
