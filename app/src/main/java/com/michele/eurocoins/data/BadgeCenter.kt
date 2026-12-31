package com.michele.eurocoins.data

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Decide quando annunciare una medaglia appena ottenuta (2026-12-31). Le medaglie si derivano dalla collezione ([badgesOf]):
 * qui si salva solo l'elenco di quelle già viste, che può solo crescere, in un file di preferenze tutto suo. Non è nella
 * collezione e non va nel backup.
 *
 * Si annuncia solo ciò che arriva da un salvataggio a mano ([onHandSave]). Un ripristino da Drive, un aggiornamento con dati già
 * presenti, i microstati nascosti o mostrati e l'acquisto del Pro possono portare molte medaglie insieme: entrano
 * nell'elenco in silenzio. Una moneta tolta e rimessa non riannuncia niente.
 */
class BadgeCenter internal constructor(
    saved: String?,
    private val save: (String) -> Unit,
    private val clock: () -> Long,
) {
    /** I nomi di [BadgeId] già visti; `null` = l'elenco non è mai esistito, quindi ciò che si trova c'era già. */
    private var seen: Set<String>? = saved?.split(",")?.filter { it.isNotEmpty() }?.toSet()
    private var earned: Set<BadgeId> = emptySet()
    private var handSaveAt: Long? = null

    /** Dopo "Azzera" possono ancora arrivare conti fatti sulla collezione di prima: si ignorano finché non è vuota. */
    private var waitingForEmpty = false

    private val _notice = MutableStateFlow<List<BadgeId>>(emptyList())

    /** Le medaglie da annunciare adesso, tutte in un avviso solo; vuoto = nessun avviso. */
    val notice: StateFlow<List<BadgeId>> = _notice.asStateFlow()

    fun noticeShown() {
        _notice.value = emptyList()
    }

    /** L'utente sta salvando una moneta. Si chiama PRIMA di scrivere: i conti nuovi arrivano appena il database risponde. */
    @Synchronized
    fun onHandSave() {
        handSaveAt = clock()
    }

    /** "Azzera": si riparte da zero, medaglie già viste comprese. Si chiama PRIMA di cancellare. */
    @Synchronized
    fun onReset() {
        waitingForEmpty = earned.isNotEmpty()
        handSaveAt = null
        _notice.value = emptyList()
        remember(emptySet())
    }

    /** I conti rifatti. Senza Pro le sue medaglie non si guardano: si annunciano (o si segnano) quando il Pro c'è. */
    @Synchronized
    fun onBadges(badges: List<Badge>, isPro: Boolean) {
        if (badges.isEmpty()) return
        val now = badges.filter { it.earned && (isPro || !it.id.isPro) }.map { it.id }.toSet()
        earned = now
        if (waitingForEmpty) {
            if (now.isNotEmpty()) return
            waitingForEmpty = false
        }
        val before = seen
        val fresh = if (before == null) emptyList() else now.filter { it.name !in before }
        val byHand = handSaveAt?.let { clock() - it <= HAND_SAVE_WINDOW_MS } == true
        if (byHand && fresh.isNotEmpty()) _notice.value = (_notice.value + fresh).distinct()
        val next = before.orEmpty() + now.map { it.name }
        if (next != before) remember(next)
    }

    private fun remember(names: Set<String>) {
        seen = names
        save(names.joinToString(","))
    }

    companion object {
        /**
         * Quanto dopo un salvataggio a mano una medaglia nuova è ancora merito suo. Il conto arriva in decimi di secondo; un
         * ripristino vuole più passaggi e la rete, e in questo tempo non ci sta.
         */
        internal const val HAND_SAVE_WINDOW_MS = 5_000L
        private const val KEY_SEEN = "seen"

        fun create(context: Context): BadgeCenter {
            val prefs = context.applicationContext.getSharedPreferences("badges", Context.MODE_PRIVATE)
            return BadgeCenter(
                saved = prefs.getString(KEY_SEEN, null),
                save = { prefs.edit().putString(KEY_SEEN, it).apply() },
                clock = SystemClock::elapsedRealtime,
            )
        }
    }
}
