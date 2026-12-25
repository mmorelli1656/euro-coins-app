package com.michele.eurocoins.ui.regular

import com.michele.eurocoins.ui.components.DuplicateBadge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.michele.eurocoins.data.RegularIssueImage
import com.michele.eurocoins.ui.components.CollectionControl
import com.michele.eurocoins.ui.components.returnHighlight
import com.michele.eurocoins.ui.components.CoinThumbnailRing
import com.michele.eurocoins.ui.components.ThumbnailColorFilter
import com.michele.eurocoins.ui.components.ThumbnailFilterQuality
import com.michele.eurocoins.ui.components.ThumbnailSharpen
import com.michele.eurocoins.ui.components.ListThumbnailSize
import com.michele.eurocoins.ui.components.ListRowHeight
import com.michele.eurocoins.ui.components.ListPlaceholderCircle
import com.michele.eurocoins.ui.components.ListEuroPlaceholder
import com.michele.eurocoins.ui.components.rememberThumbnailPx
import com.michele.eurocoins.ui.components.thumbnailRequest
import androidx.compose.runtime.remember
import coil3.transform.Transformation

/** Trasformazioni della miniatura, nello stesso ordine per la riga e per `PrefetchThumbnails` (stessa chiave di cache in memoria). */
internal val RegularThumbnailTransformations = listOf<Transformation>(RegularIssueImageTrim, ThumbnailSharpen)

/**
 * Una card per taglio, altezza fissa 80 dp: stessa struttura di `CoinRow` in `CoinListScreen.kt`.
 * Il tocco sulla riga apre il dettaglio del taglio ([onClick]); la casella a destra resta un bersaglio
 * separato per la collezione ([onEditCollection]). Usata dalla schermata del paese (stato = "Not owned" /
 * "N years owned", titolo = il taglio) e dall'elenco di un taglio (stato = "Series 2 · 2008 – 2013",
 * titolo = il paese): [status] è la riga piccola sopra il titolo, in verde grassetto se [statusHighlight].
 */
@Composable
internal fun RegularCoinRow(
    image: RegularIssueImage,
    status: String,
    statusHighlight: Boolean,
    title: String,
    owned: Boolean,
    onClick: () -> Unit,
    onEditCollection: () -> Unit,
    /** Il "×N" sull'angolo della foto, 0 = niente (vedi `duplicateCount`). */
    duplicates: Int,
    // Vero per un attimo se la lista è scorsa da sola fino a questa riga (ritorno dal dettaglio a pagine).
    highlighted: Boolean = false,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .height(ListRowHeight)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .returnHighlight(highlighted)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(ListThumbnailSize), contentAlignment = Alignment.Center) {
            DenominationThumbnail(image)
            DuplicateBadge(duplicates, Modifier.align(Alignment.BottomEnd))
        }
        Column(
            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 2.dp, bottom = 2.dp).weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                fontWeight = if (statusHighlight) FontWeight.Bold else FontWeight.Normal,
                color = if (statusHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CollectionControl(owned = owned, onClick = onEditCollection)
    }
}

@Composable
private fun DenominationThumbnail(image: RegularIssueImage) {
    if (image.urlImmagineFonte == null) {
        ListEuroPlaceholder()
    } else {
        val context = LocalContext.current
        val sizePx = rememberThumbnailPx()
        SubcomposeAsyncImage(
            // RegularIssueImageTrim: il margine attorno alla moneta non è uniforme da file a
            // file (vedi quella classe) — senza, la moneta appare più piccola del cerchio.
            model = remember(image.urlImmagineFonte, sizePx) {
                thumbnailRequest(context, image.urlImmagineFonte, sizePx, RegularThumbnailTransformations)
            },
            contentDescription = image.taglio,
            contentScale = ContentScale.Crop,
            filterQuality = ThumbnailFilterQuality,
            colorFilter = ThumbnailColorFilter,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
        ) {
            // MAI painter.state.value: e' uno StateFlow, .value non sottoscrive la ricomposizione
            // (vedi STORIA.md § Decisioni di prodotto, "Stato di SubcomposeAsyncImage").
            when (painter.state.collectAsState().value) {
                is AsyncImagePainter.State.Success -> {
                    SubcomposeAsyncImageContent()
                    CoinThumbnailRing()
                }
                is AsyncImagePainter.State.Error -> ListEuroPlaceholder()
                else -> ListPlaceholderCircle()
            }
        }
    }
}
