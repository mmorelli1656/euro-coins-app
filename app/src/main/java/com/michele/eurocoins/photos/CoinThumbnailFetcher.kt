package com.michele.eurocoins.photos

import android.graphics.Bitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import coil3.request.transformations
import coil3.size.Size
import coil3.toBitmap
import com.michele.eurocoins.data.isCfnPhoto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Risolve un [CoinThumbnail]: la copia pronta sul telefono se c'è, altrimenti la foto ([LargePhotoStore], cache di Coil
 * o rete) ridotta e resa nitida, salvata per la prossima volta.
 */
class CoinThumbnailFetcher(
    private val thumbnail: CoinThumbnail,
    private val options: Options,
    private val imageLoader: ImageLoader,
    private val store: ThumbnailStore,
    private val locks: KeyedLocks,
) : Fetcher {

    // Una alla volta per foto: la riga che arriva mentre il precaricamento sta già scaricando la sua foto aspetta quella,
    // invece di scaricarla di nuovo.
    override suspend fun fetch(): FetchResult = locks.withLock(thumbnail.key) {
        store.read(thumbnail)?.let { result(it, DataSource.DISK) } ?: run {
            val request = originalRequest(options, thumbnail)
            when (val original = imageLoader.execute(request)) {
                is SuccessResult -> {
                    val bitmap = original.image.toBitmap()
                    store.write(thumbnail, bitmap)
                    result(bitmap, original.dataSource)
                }
                is ErrorResult -> throw original.throwable
            }
        }
    }

    private fun result(bitmap: Bitmap, source: DataSource): FetchResult {
        bitmap.prepareToDraw()
        // `isSampled` falso anche se è ridotta: vero farebbe rifiutare a Coil, a ogni comparsa, la copia in memoria delle
        // foto più piccole del cerchio (alcune sono 62 px). La misura è già nella chiave.
        return ImageFetchResult(bitmap.asImage(), isSampled = false, dataSource = source)
    }

    class Factory(private val store: ThumbnailStore) : Fetcher.Factory<CoinThumbnail> {
        private val locks = KeyedLocks()

        override fun create(data: CoinThumbnail, options: Options, imageLoader: ImageLoader): Fetcher =
            CoinThumbnailFetcher(data, options, imageLoader, store, locks)
    }
}

/** La foto intera con le trasformazioni della miniatura; in memoria va solo la miniatura, non due volte la stessa cosa. */
private fun originalRequest(options: Options, thumbnail: CoinThumbnail): ImageRequest =
    ImageRequest.Builder(options.context)
        .data(thumbnail.url)
        .size(if (isCfnPhoto(thumbnail.url)) Size.ORIGINAL else Size(thumbnail.sizePx, thumbnail.sizePx))
        .transformations(thumbnail.transformations)
        .memoryCachePolicy(CachePolicy.DISABLED)
        .networkCachePolicy(options.networkCachePolicy)
        .inBackground(options.extras[BackgroundPhoto] ?: false)
        .build()

/** Un lucchetto per chiave, tenuto solo finché qualcuno lo usa. */
class KeyedLocks {
    private class Entry(val mutex: Mutex = Mutex(), var users: Int = 0)

    private val entries = HashMap<String, Entry>()

    internal val size: Int get() = synchronized(entries) { entries.size }

    suspend fun <T> withLock(key: String, block: suspend () -> T): T {
        val entry = synchronized(entries) { entries.getOrPut(key) { Entry() }.also { it.users++ } }
        try {
            return entry.mutex.withLock { block() }
        } finally {
            synchronized(entries) { if (--entry.users == 0) entries.remove(key) }
        }
    }
}
