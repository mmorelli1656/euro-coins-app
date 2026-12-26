package com.michele.eurocoins.data.pro

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/**
 * Stato del Pro come lo vede la UI. [isPro] viene dall'ultimo esito noto del Play Store (salvato in
 * locale: un utente Pro offline non deve perdere le funzioni Pro); [price] è il prezzo già formattato
 * da Play nella valuta dell'utente, vuoto finché il prodotto non è stato caricato; [message] è un
 * testo d'uso per l'utente (mai tecnico) dopo un acquisto o un ripristino. [pending] = Play ha un pagamento
 * ancora in attesa: a differenza di [message] non sparisce chiudendo il pannello, o si inviterebbe a pagare di nuovo.
 */
data class ProState(
    val isPro: Boolean = false,
    val price: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val pending: Boolean = false,
)

internal val PENDING_MESSAGE: String get() = str(R.string.pro_pending)

/** Cosa dire accanto all'acquisto: l'ultimo esito, o che un pagamento è in attesa. Con il Pro attivo niente. */
val ProState.note: String?
    get() = if (isPro) null else message ?: PENDING_MESSAGE.takeIf { pending }

/** Il pulsante d'acquisto è toccabile: non mentre si parla con Play, né con un pagamento già in attesa. */
val ProState.canUnlock: Boolean
    get() = !busy && !pending && !isPro

/** Il pulsante d'acquisto con il prezzo di Play; senza prezzo (offline) solo "Unlock", mai un prezzo scritto da noi. */
fun unlockLabel(price: String?): String = if (price.isNullOrBlank()) str(R.string.pro_unlock) else str(R.string.pro_unlock_for, price)

/** Un acquisto del Play Store ridotto a ciò che serve alla decisione, per poterla provare senza la libreria. */
data class PurchaseSnapshot(val productIds: List<String>, val purchased: Boolean, val pending: Boolean)

enum class Ownership { OWNED, PENDING, NONE }

/**
 * Il prodotto Pro è posseduto solo con un acquisto COMPLETATO; un pagamento in sospeso (contanti,
 * bonifico: Play lo conferma dopo) non sblocca niente finché non si completa. Se ci sono entrambi
 * vince il completato.
 */
internal fun resolveOwnership(purchases: List<PurchaseSnapshot>, productId: String): Ownership {
    val mine = purchases.filter { productId in it.productIds }
    return when {
        mine.any { it.purchased } -> Ownership.OWNED
        mine.any { it.pending } -> Ownership.PENDING
        else -> Ownership.NONE
    }
}

/**
 * Il valore da salvare in locale dopo una verifica con Play. Una verifica che FALLISCE (rete,
 * servizio non raggiungibile) non è un "no": non deve togliere il Pro a chi lo ha pagato, quindi
 * [ownership] nullo lascia il valore com'era. Un esito certo di "nessun acquisto" (rimborso) lo toglie.
 */
internal fun resolveCachedPro(previous: Boolean, ownership: Ownership?): Boolean = when (ownership) {
    null -> previous
    Ownership.OWNED -> true
    Ownership.PENDING, Ownership.NONE -> false
}

/**
 * Solo build di sviluppo (sezione Developer delle Impostazioni): da dove viene il Pro. [PLAY] = l'esito vero di Play
 * (come nella release), [PRO] = sempre Pro, [FREE] = mai Pro, anche se l'account ha comprato il Pro (serve a vedere
 * l'app gratuita con l'account del proprietario, che ha l'acquisto di prova).
 */
enum class DebugProMode { PLAY, PRO, FREE }

/** Il Pro che vede la UI: [playPro] è l'esito salvato di Play, [mode] l'override di sviluppo (null in release). */
internal fun effectivePro(playPro: Boolean, mode: DebugProMode?): Boolean = when (mode) {
    null, DebugProMode.PLAY -> playPro
    DebugProMode.PRO -> true
    DebugProMode.FREE -> false
}
