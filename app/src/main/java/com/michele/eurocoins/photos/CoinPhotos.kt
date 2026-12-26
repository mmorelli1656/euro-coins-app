package com.michele.eurocoins.photos

import android.content.Context
import coil3.EventListener
import coil3.Extras
import coil3.ImageLoader
import coil3.Uri
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import java.io.File

/** Quante foto scaricare insieme dallo stesso sito. Con 10 non si guadagna niente (provato sul telefono il 2026-12-26). */
private const val PARALLEL_DOWNLOADS = 5

/** Dai siti che non sono la BCE (BCL, CFN: 12 foto in tutto) una alla volta: sono piccoli e non c'è fretta. */
private const val PARALLEL_DOWNLOADS_ELSEWHERE = 1

/** Segna le richieste di [PhotoDownloader]: nessuno le sta aspettando, le altre passano davanti. */
val BackgroundPhoto = Extras.Key(default = false)

fun ImageRequest.Builder.inBackground(background: Boolean): ImageRequest.Builder = apply { extras[BackgroundPhoto] = background }

/** Le foto delle monete: il caricatore di Coil dell'app e le miniature pronte. */
class CoinPhotos(context: Context) {
    val thumbnails = ThumbnailStore(File(context.noBackupFilesDir, "thumbnails"))

    private val waitedFor = MutableStateFlow(0)

    /** Aspetta che non ci sia nessuna foto in arrivo per una schermata. */
    suspend fun awaitIdle() {
        waitedFor.first { it == 0 }
    }

    // Tutto il resto è quello predefinito di Coil. La cache su disco delle foto originali è il 2% del disco, tra 10 e
    // 250 MB: le 909 foto di oggi pesano 159 MB (contate il 2026-12-26) e ci stanno.
    val imageLoader: ImageLoader = ImageLoader.Builder(context)
        .components {
            add(DownloadQueue(OkHttpNetworkFetcherFactory()))
            add(CoinThumbnailFetcher.Factory(thumbnails))
        }
        .eventListenerFactory { request -> if (request.extras[BackgroundPhoto] == true) EventListener.NONE else WaitedFor() }
        .build()

    /** Conta la sua richiesta tra quelle aspettate da una schermata, dall'inizio alla fine (comunque finisca). */
    private inner class WaitedFor : EventListener() {
        private var counted = false

        override fun onStart(request: ImageRequest) {
            counted = true
            waitedFor.update { it + 1 }
        }

        override fun onSuccess(request: ImageRequest, result: SuccessResult) = done()
        override fun onError(request: ImageRequest, result: ErrorResult) = done()
        override fun onCancel(request: ImageRequest) = done()

        private fun done() {
            if (counted) waitedFor.update { it - 1 }
            counted = false
        }
    }
}

/**
 * Mette in fila gli scaricamenti: [PARALLEL_DOWNLOADS] alla volta dalla BCE, [PARALLEL_DOWNLOADS_ELSEWHERE] dagli altri
 * siti, nell'ordine in cui sono chiesti.
 * - La stessa foto chiesta due volte insieme (precaricamento e schermata) si scarica una volta sola: la seconda richiesta
 *   aspetta e la trova nella cache su disco. Coil 3.1 la scaricherebbe due volte, metà del traffico della prima Home.
 * - Chi è ancora in fila si può annullare (le righe saltate scorrendo), chi ha iniziato finisce: a metà si butterebbe via
 *   anche la connessione, e rifarla costa più della foto. Lo scaricamento in anticipo invece si interrompe sempre: un
 *   passaggio ai dati mobili non deve lasciargli finire niente.
 */
private class DownloadQueue(private val network: Fetcher.Factory<Uri>) : Fetcher.Factory<Uri> {
    private val locks = KeyedLocks()
    private val ecbSlots = Semaphore(PARALLEL_DOWNLOADS)
    private val otherSlots = Semaphore(PARALLEL_DOWNLOADS_ELSEWHERE)

    override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
        val fetcher = network.create(data, options, imageLoader) ?: return null
        val url = data.toString()
        val background = options.extras[BackgroundPhoto] == true
        val slots = if (siteOf(url) == ECB_SITE) ecbSlots else otherSlots
        return Fetcher {
            // Già sul telefono: niente fila, nemmeno dietro a chi legge la stessa foto (all'avvio la Home perdeva 30 ms).
            if (imageLoader.diskCache.holds(url)) return@Fetcher fetcher.fetch()
            locks.withLock(url) {
                when {
                    imageLoader.diskCache.holds(url) -> fetcher.fetch()
                    background -> slots.withPermit { fetcher.fetch() }
                    else -> slots.withPermit { fetchToTheEnd(fetcher) }
                }
            }
        }
    }

    private suspend fun fetchToTheEnd(fetcher: Fetcher): FetchResult? {
        val result = withContext(NonCancellable) { fetcher.fetch() }
        if (!currentCoroutineContext().isActive) {
            // Nessuno la aspetta più: è già nella cache su disco, si lascia solo andare il file aperto.
            (result as? SourceFetchResult)?.source?.close()
            currentCoroutineContext().ensureActive()
        }
        return result
    }
}

internal fun DiskCache?.holds(url: String): Boolean = this?.openSnapshot(url)?.use { true } ?: false
