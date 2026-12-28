package com.michele.eurocoins.photos

import android.content.Context
import coil3.EventListener
import coil3.Extras
import coil3.ImageLoader
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import coil3.toUri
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
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.io.File
import java.io.IOException

/** Quante foto scaricare insieme dallo stesso sito. Con 10 non si guadagna niente (provato sul telefono il 2026-12-26). */
private const val PARALLEL_DOWNLOADS = 5

/** Dai siti che non sono la BCE (BCL, CFN: una decina di file in tutto) uno alla volta: sono siti piccoli e non c'è fretta. */
private const val PARALLEL_DOWNLOADS_ELSEWHERE = 1

/** Segna le richieste di [PhotoDownloader]: nessuno le sta aspettando, le altre passano davanti. */
val BackgroundPhoto = Extras.Key(default = false)

fun ImageRequest.Builder.inBackground(background: Boolean): ImageRequest.Builder = apply { extras[BackgroundPhoto] = background }

/** Tetto della cache di Coil quando tutte le foto sono già salvate: ci passano solo foto fuori catalogo (mappe, finiture, stella greca). */
private const val SMALL_CACHE_BYTES = 10L * 1024 * 1024

/** La cartella predefinita di Coil: va tenuta la stessa, dentro ci sono gli originali di chi aveva già l'app. */
private const val COIL_CACHE_DIR = "coil3_disk_cache"

/**
 * Le foto delle monete: il caricatore di Coil dell'app, le miniature pronte e le foto grandi. L'originale scaricato passa
 * dalla cache di Coil e ci resta solo finché [keepLarge] non ne ha fatto la foto grande.
 */
class CoinPhotos(private val context: Context) {
    val thumbnails = ThumbnailStore(File(context.noBackupFilesDir, "thumbnails"))
    val large = LargePhotoStore(File(context.noBackupFilesDir, "photos"))
    private val prefs = context.getSharedPreferences("photos", Context.MODE_PRIVATE)

    /** Impronta dell'ultimo giro finito: tutte le foto di quel catalogo sono sul telefono. */
    var prepared: String?
        get() = prefs.getString("prepared", null)
        set(value) = prefs.edit().putString("prepared", value).remove("downloaded").apply()

    private val waitedFor = MutableStateFlow(0)

    /** Aspetta che non ci sia nessuna foto in arrivo per una schermata. */
    suspend fun awaitIdle() {
        waitedFor.first { it == 0 }
    }

    // Tutto il resto è quello predefinito di Coil. Finché le foto non sono tutte pronte la sua cache su disco resta grande
    // (il 2% del disco, tra 10 e 250 MB): in chi aggiorna contiene gli originali, e un tetto basso li butterebbe via subito.
    val imageLoader: ImageLoader = ImageLoader.Builder(context)
        .components {
            add(DownloadQueue(OkHttpNetworkFetcherFactory(), large))
            add(CoinThumbnailFetcher.Factory(thumbnails))
        }
        .apply { if (prepared != null) diskCache(::smallCache) }
        .eventListenerFactory { request -> if (request.extras[BackgroundPhoto] == true) EventListener.NONE else WaitedFor() }
        .build()

    private fun smallCache(): DiskCache = DiskCache.Builder()
        .directory(File(context.cacheDir, COIL_CACHE_DIR).toOkioPath())
        .maxSizeBytes(SMALL_CACHE_BYTES)
        .build()

    /** L'originale di [url] è ancora nella cache di Coil. */
    fun hasOriginal(url: String): Boolean = imageLoader.diskCache.holds(fileUrlOf(url))

    /**
     * Fa la foto grande dall'originale già scaricato e poi lo toglie. Mai dalla rete. Falso se non è riuscita: se il disco non
     * scrive l'originale resta, se è l'originale a essere rovinato si toglie e si riscarica.
     */
    suspend fun keepLarge(url: String): Boolean {
        if (large.find(url) == null) {
            val request = ImageRequest.Builder(context).data(url)
                .size(LARGE_PHOTO_PX).precision(Precision.INEXACT) // INEXACT: le più piccole restano della loro misura
                .allowHardware(false)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .networkCachePolicy(CachePolicy.DISABLED)
                .inBackground(true)
                .build()
            when (val original = imageLoader.execute(request)) {
                // Una moneta tagliata da una foto di gruppo ([cutCoins]) a questo punto è già salvata.
                is SuccessResult -> if (large.find(url) == null && !large.write(url, original.image.toBitmap())) return false
                is ErrorResult -> {
                    imageLoader.diskCache?.remove(url)
                    return false
                }
            }
        }
        imageLoader.diskCache?.remove(url)
        return true
    }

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
 *
 * Una foto già salvata in [large] non arriva mai alla rete, e nemmeno alla cache di Coil. Le monete che stanno in una sola foto
 * di gruppo ([boxOf]) aspettano tutte lo stesso file: la prima lo scarica e le taglia tutte, le altre trovano la loro pronta.
 */
private class DownloadQueue(private val network: Fetcher.Factory<Uri>, private val large: LargePhotoStore) : Fetcher.Factory<Uri> {
    private val locks = KeyedLocks()
    private val ecbSlots = Semaphore(PARALLEL_DOWNLOADS)
    private val otherSlots = Semaphore(PARALLEL_DOWNLOADS_ELSEWHERE)

    override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
        val url = data.toString()
        val inGroup = boxOf(url) != null
        val fileUrl = if (inGroup) fileUrlOf(url) else url
        val fetcher = network.create(if (inGroup) fileUrl.toUri() else data, options, imageLoader) ?: return null
        val background = options.extras[BackgroundPhoto] == true
        val slots = if (siteOf(url) == ECB_SITE) ecbSlots else otherSlots
        return Fetcher {
            large.find(url)?.let { return@Fetcher it.asFetchResult() }
            // Già sul telefono: niente fila, nemmeno dietro a chi legge la stessa foto (all'avvio la Home perdeva 30 ms).
            if (!inGroup && imageLoader.diskCache.holds(url)) return@Fetcher fetcher.fetch()
            locks.withLock(fileUrl) {
                large.find(url)?.let { return@withLock it.asFetchResult() }
                val file = when {
                    imageLoader.diskCache.holds(fileUrl) -> fetcher.fetch()
                    background -> slots.withPermit { fetcher.fetch() }
                    else -> slots.withPermit { fetchToTheEnd(fetcher) }
                }
                if (inGroup) cutFrom(file, url, fileUrl, imageLoader.diskCache) else file
            }
        }
    }

    /** Salvate le monete, la foto di gruppo si butta; resta solo se il disco non scrive, o se non è più quella di prima. */
    private fun cutFrom(downloaded: FetchResult?, url: String, fileUrl: String, cache: DiskCache?): FetchResult {
        val source = (downloaded as? SourceFetchResult)?.source ?: throw IOException("Foto di gruppo non scaricata")
        val coins = coinsInSameFile(url)
        try {
            source.use { cutCoins(it.file().toFile(), coins, large) }
        } catch (e: IOException) {
            cache?.remove(fileUrl) // rovinata: la prossima volta si riscarica
            throw e
        }
        if (coins.all { large.find(it) != null }) cache?.remove(fileUrl)
        return large.find(url)?.asFetchResult() ?: throw IOException("Moneta non salvata")
    }

    private fun File.asFetchResult() = SourceFetchResult(ImageSource(toOkioPath(), FileSystem.SYSTEM), "image/webp", DataSource.DISK)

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
