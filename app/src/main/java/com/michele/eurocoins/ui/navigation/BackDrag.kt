package com.michele.eurocoins.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.navigation.NavBackStackEntry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleOwner
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.michele.eurocoins.ui.theme.Motion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/** Quanto è avanzato il gesto "indietro": 0 = nessun gesto, 1 = tutto. */
@Stable
internal class BackDrag {
    val progress = Animatable(0f)
}

private const val BACK_DRAG_SHRINK = 0.08f
private const val BACK_DRAG_CORNER_DP = 28f

/** La pagina si rimpicciolisce un poco sotto il dito, con gli angoli arrotondati: dice che lasciandola se ne va. */
internal fun Modifier.backDrag(drag: BackDrag): Modifier = graphicsLayer {
    val p = drag.progress.value
    if (p > 0f) {
        scaleX = 1f - BACK_DRAG_SHRINK * p
        scaleY = scaleX
        shape = RoundedCornerShape((BACK_DRAG_CORNER_DP * p).dp)
        clip = true
    }
}

/**
 * Chi nella pagina vuole "indietro" per sé prima che la pagina se ne vada: la ricerca scritta, che si svuota.
 *
 * Non un `BackHandler` nella pagina: tra due gestori accesi risponde l'ultimo registrato, e quando l'app torna dallo sfondo
 * si registrano tutti di nuovo in un ordine che non si decide. Qui [BackDragHandler] resta l'unico, e chiede.
 */
@Stable
internal class BackInterceptors {
    private class Entry(val owner: LifecycleOwner, val onBack: () -> Unit)

    private val entries = mutableStateListOf<Entry>()

    fun add(owner: LifecycleOwner, onBack: () -> Unit): () -> Unit {
        val entry = Entry(owner, onBack)
        entries.add(entry)
        return { entries.remove(entry) }
    }

    /** Vale solo quello della pagina [current]: durante la dissolvenza c'è ancora anche la pagina che se ne va. */
    fun of(current: NavBackStackEntry?): (() -> Unit)? =
        entries.lastOrNull { (it.owner as? NavBackStackEntry)?.id == current?.id }?.onBack
}

internal val LocalBackInterceptors = staticCompositionLocalOf { BackInterceptors() }

/** Finché [enabled], il tasto e il gesto "indietro" chiamano [onBack] e la pagina resta. */
@Composable
internal fun InterceptBack(enabled: Boolean, onBack: () -> Unit) {
    val interceptors = LocalBackInterceptors.current
    val owner = LocalLifecycleOwner.current
    val current by rememberUpdatedState(onBack)
    if (enabled) {
        DisposableEffect(interceptors, owner) {
            val remove = interceptors.add(owner) { current() }
            onDispose { remove() }
        }
    }
}

/**
 * Il gesto "indietro" tra le pagine. Navigation da solo fa scorrere la dissolvenza sotto il dito: la nostra toglie la pagina
 * nel primo quarto e fa comparire l'altra dopo, quindi un gesto tenuto a metà lasciava lo schermo quasi vuoto. Qui la pagina
 * resta intera finché il dito non si stacca, e solo allora parte la dissolvenza di sempre, la stessa della freccia.
 *
 * Va messo DOPO il NavHost: tra due gestori accesi risponde l'ultimo arrivato.
 */
@Composable
internal fun BackDragHandler(navController: NavHostController, drag: BackDrag) {
    val scope = rememberCoroutineScope()
    val interceptors = LocalBackInterceptors.current
    val entry by navController.currentBackStackEntryAsState()
    val settle = { scope.launch { drag.progress.animateTo(0f, tween(Motion.NORMAL, easing = Motion.Standard)) } }
    PredictiveBackHandler(enabled = entry != null && navController.previousBackStackEntry != null) { events ->
        val inPage = interceptors.of(navController.currentBackStackEntry)
        if (inPage != null) {
            // La pagina resta: non si rimpicciolisce sotto il dito. Annullato il gesto, `collect` lancia e non succede niente.
            events.collect { }
            inPage()
            return@PredictiveBackHandler
        }
        try {
            events.collect { drag.progress.snapTo(it.progress) }
            // Due gesti svelti: il secondo può arrivare quando si è già in Home, che non va tolta.
            if (navController.previousBackStackEntry != null) navController.popBackStack()
            settle()
        } catch (e: CancellationException) {
            settle()
            throw e
        }
    }
}
