package com.michele.eurocoins.photos

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

internal const val ECB_SITE = "www.ecb.europa.eu"

/** Il sito di una foto: `https://www.cfn.va/…` -> `www.cfn.va`. */
internal fun siteOf(url: String): String = url.substringAfter("://").substringBefore('/').lowercase()

/** Poche insieme: è il sito della BCE, e nessuno sta aspettando queste foto. */
internal const val PARALLEL_AHEAD = 2

/** La rete di adesso, per quel che serve a decidere se scaricare in anticipo. */
data class NetworkState(val notMetered: Boolean, val cellular: Boolean, val validated: Boolean)

/** Sotto 1 GB libero niente scaricamento in anticipo: attorno ai 500 MB Android comincia a svuotare le cache da solo. */
internal const val MIN_FREE_BYTES = 1024L * 1024 * 1024

/** Quanti errori di fila prima di smettere fino alla prossima apertura dell'app. */
internal const val MAX_FAILURES_IN_A_ROW = 4

/**
 * Solo con una rete che funziona e non è a consumo. I dati mobili mai, nemmeno quando l'operatore li dichiara illimitati
 * (`NOT_METERED` c'è anche lì): è la promessa fatta al proprietario.
 */
fun mayDownloadAhead(network: NetworkState?): Boolean =
    network != null && network.validated && network.notMetered && !network.cellular

/** Com'è andata una foto dello scaricamento in anticipo. */
enum class PhotoOutcome {
    READY,

    /** La foto non esiste (404, 410): riprovare non serve e il sito sta bene. */
    MISSING,

    /** Rete assente, risposta lenta, errore del sito. */
    FAILED,

    /** Il sito chiede di smettere (429, 503) o rifiuta l'app (403). */
    REFUSED,
}

fun outcomeOfHttpError(code: Int?): PhotoOutcome = when (code) {
    404, 410 -> PhotoOutcome.MISSING
    403, 429, 503 -> PhotoOutcome.REFUSED
    else -> PhotoOutcome.FAILED
}

/** Tiene il conto degli errori di fila e dice quando fermarsi. Usato da più scaricamenti insieme. */
class FailureGuard(private val maxInARow: Int = MAX_FAILURES_IN_A_ROW) {
    private var inARow = 0

    /** Almeno una foto non è arrivata: la prossima volta si riparte da quelle che mancano. */
    @get:Synchronized
    var incomplete = false
        private set

    @get:Synchronized
    var stopped = false
        private set

    /** Ci si ferma per un altro motivo (poco spazio): le foto che mancano restano da fare. */
    @Synchronized
    fun stop() {
        incomplete = true
        stopped = true
    }

    @Synchronized
    fun record(outcome: PhotoOutcome) {
        when (outcome) {
            PhotoOutcome.READY -> inARow = 0
            PhotoOutcome.MISSING -> Unit
            PhotoOutcome.FAILED -> {
                incomplete = true
                if (++inARow >= maxInARow) stopped = true
            }
            PhotoOutcome.REFUSED -> stop()
        }
    }
}

/**
 * Passa [items] in ordine e scarica quelli non ancora pronti, [PARALLEL_AHEAD] insieme. Prima di ognuno [mayGoOn] può
 * aspettare o dire basta. Vero se alla fine non manca niente (tranne le foto che non esistono): non serve più riprovare.
 * Errori e rifiuti si contano per [site]: se il CFN rifiuta l'app si lasciano le sue foto, non le quasi 900 della BCE.
 */
internal suspend fun <T> downloadEach(
    items: List<T>,
    isReady: (T) -> Boolean,
    mayGoOn: suspend () -> Boolean,
    site: (T) -> String = { "" },
    download: suspend (T) -> PhotoOutcome,
): Boolean {
    val guards = items.map(site).distinct().associateWith { FailureGuard() }
    val all = FailureGuard()
    val next = AtomicInteger(0)
    coroutineScope {
        repeat(PARALLEL_AHEAD) {
            launch {
                while (!all.stopped) {
                    val item = items.getOrNull(next.getAndIncrement()) ?: break
                    val guard = guards.getValue(site(item))
                    if (guard.stopped || isReady(item)) continue
                    if (mayGoOn()) guard.record(download(item)) else all.stop()
                }
            }
        }
    }
    return !all.incomplete && guards.values.none { it.incomplete }
}

/** Impronta di tutte le foto da avere, miniature e grandi: se è quella dell'ultimo giro finito non c'è niente da fare. */
fun fingerprint(thumbnails: List<CoinThumbnail>): String =
    MessageDigest.getInstance("SHA-256").digest((thumbnails.map { it.key }.sorted() + LargePhotoStore.ID).joinToString("\n").toByteArray())
        .joinToString("") { "%02x".format(it) }
