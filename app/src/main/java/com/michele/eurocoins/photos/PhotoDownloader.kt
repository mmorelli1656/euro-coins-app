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
import kotlinx.coroutines.withContext

/** L'app appena aperta ha di meglio da fare. */
private const val START_DELAY_MS = 4_000L

/**
 * Scarica una volta tutte le foto del catalogo e ne prepara le miniature, mentre l'app è aperta e il telefono è su una
 * rete non a consumo. Non tiene un segno di dove è arrivato: ciò che è già sul telefono si salta, quindi riprende da solo.
 * Le foto che una schermata aspetta passano davanti ([CoinPhotos.awaitIdle] prima di ognuna).
 */
class PhotoDownloader(
    private val context: Context,
    private val photos: CoinPhotos,
    private val coins: Flow<List<Coin>>,
    private val series: Flow<List<RegularIssueSeries>>,
) {
    private val prefs = context.getSharedPreferences("photos", Context.MODE_PRIVATE)

    /** Va chiamata mentre l'app è in primo piano: annullarla ferma tutto, un cambio di rete anche. */
    suspend fun run(thumbnailPx: Int) = withContext(Dispatchers.IO) {
        delay(START_DELAY_MS)
        photos.thumbnails.tidy()
        val wanted = combine(coins, series) { c, s -> catalogThumbnails(c, s, thumbnailPx) }.filter { it.isNotEmpty() }
        combine(wanted, context.networkStates().map(::mayDownloadAhead)) { all, allowed -> if (allowed) all else emptyList() }
            .distinctUntilChanged()
            .collectLatest { all -> if (all.isNotEmpty()) downloadMissing(all) }
    }

    private suspend fun downloadMissing(all: List<CoinThumbnail>) {
        val target = fingerprint(all)
        if (prefs.getString(KEY_DONE, null) == target) return
        val complete = downloadEach(
            items = all,
            isReady = ::isReady,
            mayGoOn = {
                photos.awaitIdle()
                context.cacheDir.usableSpace >= MIN_FREE_BYTES
            },
            site = { siteOf(it.url) },
            download = ::download,
        )
        if (complete) prefs.edit().putString(KEY_DONE, target).apply()
    }

    private fun isReady(thumbnail: CoinThumbnail): Boolean =
        photos.thumbnails.has(thumbnail) && photos.imageLoader.diskCache.holds(thumbnail.url)

    /** La foto grande nella cache di Coil (per il dettaglio) e la miniatura pronta, senza occupare la memoria. */
    private suspend fun download(thumbnail: CoinThumbnail): PhotoOutcome {
        val request = if (photos.thumbnails.has(thumbnail)) {
            ImageRequest.Builder(context).data(thumbnail.url).size(thumbnail.sizePx)
        } else {
            thumbnailRequest(context, thumbnail).newBuilder(context)
        }
        val result = photos.imageLoader.execute(request.memoryCachePolicy(CachePolicy.DISABLED).inBackground(true).build())
        val error = (result as? ErrorResult)?.throwable ?: return PhotoOutcome.READY
        return outcomeOfHttpError((error as? HttpException)?.response?.code)
    }

    private companion object {
        const val KEY_DONE = "downloaded"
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
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()
