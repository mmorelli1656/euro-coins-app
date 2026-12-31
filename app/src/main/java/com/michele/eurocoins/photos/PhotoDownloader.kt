package com.michele.eurocoins.photos

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import coil3.network.HttpException
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.ui.components.thumbnailRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext

/** L'app appena aperta ha di meglio da fare. */
private const val START_DELAY_MS = 4_000L

/**
 * Prepara miniatura e foto grande di tutto il catalogo, mentre l'app è aperta. Prima, con qualunque rete o senza, quelle il
 * cui originale è già sul telefono (chi aveva l'app di prima, le foto viste con i dati mobili); poi, solo con una rete non a
 * consumo, scarica le altre. Non tiene un segno di dove è arrivato: ciò che è pronto si salta, quindi riprende da solo.
 * Le foto che una schermata aspetta passano davanti ([CoinPhotos.awaitIdle] prima di ognuna).
 */
class PhotoDownloader(
    private val context: Context,
    private val photos: CoinPhotos,
    private val coins: Flow<List<Coin>>,
    private val series: Flow<List<RegularIssueSeries>>,
    /** Foto che non sono di una moneta del catalogo (le mappe di Insights): solo la grande, senza miniatura. */
    private val extraPhotos: List<String>,
    /** I due cataloghi interi: [coins] e [series] non hanno i microstati quando l'utente li nasconde. */
    private val wholeCatalog: suspend () -> Pair<List<Coin>, List<RegularIssueSeries>>,
) {
    /** Va chiamata mentre l'app è in primo piano: annullarla ferma tutto, un cambio di rete anche. */
    suspend fun run(thumbnailPx: Int) = withContext(Dispatchers.IO) {
        delay(START_DELAY_MS)
        // Tutti e due i cataloghi: con uno solo il giro sembrerebbe finito.
        val wanted = combine(coins, series) { c, s -> if (c.isEmpty() || s.isEmpty()) emptyList() else catalogThumbnails(c, s, thumbnailPx) }
            .filter { it.isNotEmpty() }
            .distinctUntilChanged()
            .onEach { tidy(thumbnailPx) }
        combine(wanted, context.networkStates().map(::mayDownloadAhead)) { all, allowed -> all to allowed }
            .distinctUntilChanged()
            .collectLatest { (all, allowed) -> prepareAll(all, allowed) }
    }

    /** Sul catalogo intero: chi nasconde i microstati e poi li rimostra deve ritrovarne le foto. */
    private suspend fun tidy(thumbnailPx: Int) {
        val (allCoins, allSeries) = wholeCatalog()
        if (allCoins.isEmpty() || allSeries.isEmpty()) return
        val all = catalogThumbnails(allCoins, allSeries, thumbnailPx)
        photos.thumbnails.tidy(all)
        photos.large.tidy(all.map { it.url } + extraPhotos)
    }

    private suspend fun prepareAll(all: List<CoinThumbnail>, mayDownload: Boolean) {
        prepareExtras(mayDownload)
        val target = fingerprint(all)
        if (photos.prepared == target) return
        downloadEach(
            items = all.filter { photos.hasOriginal(it.url) || (!isReady(it) && photos.large.find(it.url) != null) },
            isReady = { false },
            mayGoOn = {
                photos.awaitIdle()
                true
            },
            download = { prepare(it, network = false) },
        )
        if (!mayDownload) return
        val complete = downloadEach(
            items = all,
            isReady = ::isReady,
            mayGoOn = {
                photos.awaitIdle()
                context.cacheDir.usableSpace >= MIN_FREE_BYTES
            },
            site = { siteOf(it.url) },
            download = { prepare(it, network = true) },
        )
        if (complete) photos.prepared = target
    }

    /** Prima del catalogo: sono poche e piccole (130 KB in tutto), e in fondo a 900 monete arriverebbero dopo minuti. */
    private suspend fun prepareExtras(mayDownload: Boolean) {
        downloadEach(
            items = extraPhotos.filter { mayDownload || photos.hasOriginal(it) },
            isReady = { photos.large.find(it) != null },
            mayGoOn = {
                photos.awaitIdle()
                context.cacheDir.usableSpace >= MIN_FREE_BYTES
            },
            download = { url ->
                val original = ImageRequest.Builder(context).data(url).size(LARGE_PHOTO_PX).takeIf { !photos.hasOriginal(url) }
                download(original, url, network = mayDownload)
            },
        )
    }

    private fun isReady(thumbnail: CoinThumbnail): Boolean =
        photos.thumbnails.has(thumbnail) && photos.large.find(thumbnail.url) != null

    /** Miniatura e foto grande da un solo scaricamento (o da nessuno), senza occupare la memoria. */
    private suspend fun prepare(thumbnail: CoinThumbnail, network: Boolean): PhotoOutcome {
        val request = when {
            !photos.thumbnails.has(thumbnail) -> thumbnailRequest(context, thumbnail).newBuilder(context)
            photos.large.find(thumbnail.url) != null || photos.hasOriginal(thumbnail.url) -> null
            else -> ImageRequest.Builder(context).data(thumbnail.url).size(thumbnail.sizePx)
        }
        return download(request, thumbnail.url, network)
    }

    /** Esegue [request] (`null` = l'originale c'è già) e ne fa la foto grande di [url]. */
    private suspend fun download(request: ImageRequest.Builder?, url: String, network: Boolean): PhotoOutcome {
        if (request != null) {
            val result = photos.imageLoader.execute(
                request.memoryCachePolicy(CachePolicy.DISABLED)
                    .networkCachePolicy(if (network) CachePolicy.ENABLED else CachePolicy.DISABLED)
                    .inBackground(true).build(),
            )
            val error = (result as? ErrorResult)?.throwable
            if (error != null) return outcomeOfHttpError((error as? HttpException)?.response?.code)
        }
        return if (photos.keepLarge(url)) PhotoOutcome.READY else PhotoOutcome.FAILED
    }
}

/** Una miniatura per foto diversa: prima le commemorative, nell'ordine dell'elenco, poi le Regular Issues. */
fun catalogThumbnails(coins: List<Coin>, series: List<RegularIssueSeries>, sizePx: Int): List<CoinThumbnail> {
    val commemorative = coins.filter { !it.immaginePlaceholder }.mapNotNull { it.urlImmagineFonte }
        .map { CoinThumbnail(it, sizePx, ThumbnailStyle.COMMEMORATIVE) }
    val regular = series.flatMap { it.immagini }.mapNotNull { it.urlImmagineFonte }
        .map { CoinThumbnail(it, sizePx, ThumbnailStyle.REGULAR) }
    return (commemorative + regular).distinct()
}

/** La rete in uso, a ogni cambiamento; `null` = nessuna rete. */
private fun Context.networkStates(): Flow<NetworkState?> = callbackFlow {
    val manager = getSystemService(ConnectivityManager::class.java)
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(
                NetworkState(
                    notMetered = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                    cellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                    validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                ),
            )
        }

        override fun onLost(network: Network) {
            trySend(null)
        }
    }
    // Senza nessuna rete il sistema non chiama mai: va detto subito, o chi aspetta di saperlo non parte.
    if (manager.activeNetwork == null) trySend(null)
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()
