package com.michele.eurocoins.ui.insights

import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.key
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.michele.eurocoins.text.formatWholeEuro
import com.michele.eurocoins.ui.browse.CommonIssueBadge
import com.michele.eurocoins.ui.components.BarMemory
import com.michele.eurocoins.ui.components.BarTab
import com.michele.eurocoins.ui.components.PageWave
import com.michele.eurocoins.ui.components.ShrinkingText
import com.michele.eurocoins.ui.components.WaveBar
import com.michele.eurocoins.ui.components.rememberBarMemory
import com.michele.eurocoins.ui.components.rememberBarTab
import androidx.compose.ui.semantics.Role
import com.michele.eurocoins.ui.components.TapSignSize
import com.michele.eurocoins.ui.components.ExpandArrow
import com.michele.eurocoins.ui.components.OpensArrow
import com.michele.eurocoins.R
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.formatEuro
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion
import com.michele.eurocoins.ui.theme.VerdigrisDark
import com.michele.eurocoins.ui.theme.TileDark
import com.michele.eurocoins.ui.theme.OnVerdigrisDark
import com.michele.eurocoins.ui.theme.OnMintLight
import com.michele.eurocoins.ui.theme.MintLight
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.ButtonDefaults
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.ui.components.PillSegmented
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.CollectionStats
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.FinishCounts
import com.michele.eurocoins.data.Milestones
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.SpendingStats
import com.michele.eurocoins.data.SpentTarget
import com.michele.eurocoins.data.StatsCard
import com.michele.eurocoins.data.StatsLayout
import com.michele.eurocoins.data.flagEmojiForCountry
import com.michele.eurocoins.ui.detail.DetailCard
import com.michele.eurocoins.ui.detail.DetailCardShape
import com.michele.eurocoins.ui.detail.sansTitleMedium
import com.michele.eurocoins.ui.regular.DenominationCoin
import com.michele.eurocoins.ui.regular.coinScaleFor

/**
 * Il contenuto della pagina Statistics (Pro), dentro [StatisticsScreen]. Mockup approvato il 2026-10-25 (la mappa a tessere dei paesi è stata scartata
 * per un elenco, "Added over time" tolta perché le monete si registrano a gruppi e il grafico sarebbe a scalini):
 * Your collection, By country (con i due cataloghi), Milestones, By year, By finish e, solo se almeno una voce ha un
 * prezzo, Spending. Da Free si vede un'anteprima sfocata di "Your collection" con l'invito al Pro. Niente valore di
 * mercato né classifica di rarità (nessuna fonte affidabile: vedi STORIA.md § Insights).
 */
@Composable
internal fun StatisticsContent(
    stats: CollectionStats?,
    onCommemorativeCountry: (String) -> Unit,
    onRegularCountry: (String) -> Unit,
    onRegularSeries: (String, Int) -> Unit,
    onYear: (Int, Boolean) -> Unit,
    onValue: (String) -> Unit,
    onFinish: (CoinQuality) -> Unit,
    onSpentItem: (SpentTarget) -> Unit,
    onCommemorativeOwned: () -> Unit,
    onRegularOwned: () -> Unit,
    onDuplicates: () -> Unit,
    onBadgeGo: (BadgeTarget) -> Unit,
    layout: StatsLayout,
    onCustomize: () -> Unit,
    goals: GoalsUi,
) {
    // Room non ha ancora risposto: niente da mostrare.
    if (stats == null) return
    StatisticsCards(stats, onCommemorativeCountry, onRegularCountry, onRegularSeries, onYear, onValue, onFinish, onSpentItem, onCommemorativeOwned, onRegularOwned, onDuplicates, onBadgeGo, layout, onCustomize, goals)
    // In FONDO alla pagina e non in alto (2026-11-01): i comandi si tengono a portata di pollice, e arrivati in fondo il pollice è già
    // lì. Con tutte le card spente c'è già il pulsante nel messaggio, quindi qui non serve un secondo.
    if (layout.visible.isNotEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.OutlinedButton(onClick = onCustomize, shape = RoundedCornerShape(50)) {
                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(str(R.string.customize), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Le card della pagina, le stesse per il Pro e (sfocate) per chi non lo è. */
@Composable
private fun StatisticsCards(
    stats: CollectionStats,
    onCommemorativeCountry: (String) -> Unit,
    onRegularCountry: (String) -> Unit,
    onRegularSeries: (String, Int) -> Unit,
    onYear: (Int, Boolean) -> Unit,
    onValue: (String) -> Unit,
    onFinish: (CoinQuality) -> Unit,
    onSpentItem: (SpentTarget) -> Unit,
    onCommemorativeOwned: () -> Unit,
    onRegularOwned: () -> Unit,
    onDuplicates: () -> Unit,
    onBadgeGo: (BadgeTarget) -> Unit,
    layout: StatsLayout,
    onCustomize: () -> Unit,
    goals: GoalsUi,
) {
    // Ciò che le barre a onda hanno già mostrato: tornando da un elenco non ripartono da zero.
    val barMemory = rememberBarMemory()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Tutte spente (si può): la pagina lo dice e offre il pannello, invece di restare bianca.
        if (layout.visible.isEmpty()) NoCardsShown(onCustomize)
        // Nell'ordine scelto dall'utente (Pro), senza le card nascoste; Expenses esce comunque se non c'è nessun prezzo.
        layout.visible.forEach { card ->
            when (card) {
                StatsCard.COLLECTION -> YourCollectionCard(stats, barMemory, onCommemorativeOwned, onRegularOwned)
                StatsCard.DUPLICATES -> DuplicatesCard(stats.duplicates, onDuplicates)
                StatsCard.PROGRESS -> ProgressCard(stats, barMemory, onCommemorativeCountry, onRegularCountry, onYear, onValue)
                StatsCard.MILESTONES -> MilestonesCard(stats, goals, onBadgeGo)
                StatsCard.BADGES -> BadgesCard(stats.badges, barMemory, onBadgeGo)
                StatsCard.SHINE -> FinishCard(stats.finishes, stats.commemorative.owned, onFinish)
                StatsCard.EXPENSES -> stats.spending?.let { SpendingCard(it, onSpentItem) }
            }
        }
    }
}

/** Tutte le card sono spente: un messaggio e il modo di riaprire Customize, al posto di una pagina bianca. */
@Composable
private fun NoCardsShown(onCustomize: () -> Unit) {
    DetailCard {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(str(R.string.no_cards), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Hint(str(R.string.no_cards_text), Modifier.padding(top = 4.dp, bottom = 12.dp))
            androidx.compose.material3.OutlinedButton(onClick = onCustomize, shape = RoundedCornerShape(50)) { Text(str(R.string.customize)) }
        }
    }
}

/** Sfocatura del corpo delle card da Free: abbastanza forte da non far leggere nessun numero (richiesta del proprietario). */
private val LockedBlur = 12.dp

/** `true` mentre si disegna la pagina da Free: il corpo di ogni card ([CardBody]) è sfocato e i tocchi sono spenti. */
internal val LocalLockedStats = compositionLocalOf { false }

/**
 * Il corpo di una card (tutto tranne il titolo). Per il Pro è un semplice contenitore; da Free è sfocato a [LockedBlur] e
 * senza descrizione per TalkBack, mentre il titolo, fuori da qui, resta nitido: si legge cosa c'è dietro il lucchetto ma
 * nessun dato. Sotto Android 12 il blur non c'è: lì il corpo non si disegna, resta un riquadro spento (i numeri veri non
 * devono mai leggersi).
 */
@Composable
internal fun CardBody(content: @Composable ColumnScope.() -> Unit) {
    if (!LocalLockedStats.current) {
        Column(content = content)
        return
    }
    val tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(LockedBlur).alpha(0.85f)
    } else {
        Modifier.drawWithContent { drawRoundRect(tint, cornerRadius = CornerRadius(12.dp.toPx())) }
    }
    Column(modifier = modifier.clearAndSetSemantics {}, content = content)
}

/**
 * Una card della pagina: titolo sempre nitido e corpo che da Free si sfoca ([CardBody]). Davanti al titolo un simbolo a tratto
 * sottile in verdigris (2026-11-01, variante A dopo mockup; scartata la B, icona in un quadrato tinto: sei elementi colorati in più
 * sulla pagina): serve a riconoscere le card scorrendo e dà il tono "gioco". Resta nitido anche da Free, come il titolo.
 */
@Composable
internal fun StatCard(
    title: String,
    icon: ImageVector? = null,
    /** Per una card che si tocca tutta, titolo compreso; le altre hanno righe che si toccano da sole. */
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    DetailCard(modifier = if (onClick == null) Modifier else Modifier.clip(DetailCardShape).clickable(role = Role.Button, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 10.dp).size(24.dp),
                )
            }
            InsightsTitle(title)
        }
        CardBody(content)
    }
}

/**
 * Da Free (mockup del 2026-10-25): la pagina VERA del Pro, con i titoli nitidi e il corpo di ogni card sfocato, che scorre
 * sotto la card dell'invito, ferma al centro dello schermo. Tocchi spenti (callback vuote, "See all" disattivato). Prima
 * c'erano la sola prima card sfocata, poi una pila di tre card sotto l'invito: più vuota e meno onesta su cosa si sblocca.
 */
@Composable
internal fun StatisticsLocked(stats: CollectionStats, onGoPro: () -> Unit, modifier: Modifier = Modifier, bottom: Dp = 0.dp) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            CompositionLocalProvider(LocalLockedStats provides true) {
                StatisticsCards(
                    stats,
                    onCommemorativeCountry = {},
                    onRegularCountry = {},
                    onRegularSeries = { _, _ -> },
                    onYear = { _, _ -> },
                    onValue = {},
                    onFinish = {},
                    onSpentItem = {},
                    onCommemorativeOwned = {},
                    onRegularOwned = {},
                    onDuplicates = {},
                    onBadgeGo = {},
                    layout = StatsLayout(),
                    onCustomize = {},
                    goals = GoalsUi.Empty,
                )
            }
            Spacer(Modifier.height(bottom))
        }
        InviteCard(onGoPro, Modifier.align(Alignment.Center).padding(horizontal = 32.dp))
    }
}

/**
 * L'invito al Pro, verde pieno come le schede della Home (2026-12-25, variante B dopo mockup): con il fondo delle altre card
 * nel tema chiaro era bianco su bianco e non si staccava dalla pagina sfocata. Scartata la A, bianca con ombra e velo.
 */
@Composable
private fun InviteCard(onGoPro: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val shape = RoundedCornerShape(14.dp)
    // Compatta (la card sta ferma sopra la pagina: con il font ingrandito una più alta coprirebbe troppo).
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .background(if (dark) TileDark else colors.primary)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White)
        Text(
            text = str(R.string.stats_pro),
            style = sansTitleMedium(),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = str(R.string.stats_pro_text),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        Button(
            onClick = onGoPro,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (dark) VerdigrisDark else MintLight,
                contentColor = if (dark) OnVerdigrisDark else OnMintLight,
            ),
        ) { Text(str(R.string.go_pro)) }
    }
}

/** Barra dritta: una quota (le finiture di Shine). Ciò che va verso un completamento usa l'onda, [WaveBar]. */
@Composable
private fun StatBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** Un nome a sinistra e il suo numero a destra; se non ci stanno (caratteri grandi) il numero va sotto, intero. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameAndValue(modifier: Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) { content() }
}

private fun percent(p: Progress): String = String.format(Texts.locale, "%.1f%%", p.fraction * 100)

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun YourCollectionCard(stats: CollectionStats, barMemory: BarMemory, onCommemorativeOwned: () -> Unit, onRegularOwned: () -> Unit) {
    val bars = rememberBarTab(barMemory, "collection", active = true, loaded = true)
    StatCard(StatsCard.COLLECTION.title, StatsCard.COLLECTION.icon) {
        // Con i caratteri grandi le due parti non stanno in una riga: la seconda va sotto intera, invece di spezzarsi a metà.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(top = 6.dp),
        ) {
            Text(
                text = stats.total.owned.toString(),
                style = sansTitleMedium().copy(fontSize = 34.sp, fontWeight = FontWeight.Medium),
            )
            Text(
                text = str(R.string.stats_of_coins, stats.total.total, percent(stats.total)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        WaveBar(stats.total.fraction, bars, key = "total", Modifier.padding(top = 4.dp), wave = PageWave)
        CatalogRow(str(R.string.commemorative), stats.commemorative, bars, key = "commemorative", onCommemorativeOwned)
        CatalogRow(str(R.string.regular_issues_short), stats.regular, bars, key = "regular", onRegularOwned)
    }
}

/**
 * Una riga di catalogo di Your collection (2026-11-01, variante A dopo mockup): il tocco apre l'elenco di ciò che si possiede
 * in quel catalogo, già su Owned. Con niente di posseduto non c'è nulla da aprire: la riga non è cliccabile e la freccia
 * manca, ma il suo spazio resta, così i numeri non si spostano.
 */
@Composable
private fun CatalogRow(name: String, progress: Progress, bars: BarTab, key: String, onOpen: () -> Unit) {
    val enabled = progress.owned > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onOpen)
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NameAndValue(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.padding(end = 8.dp))
                // Conteggio e percentuale pesano uguale, separati dal puntino come nel totale qui sopra (scelta del proprietario).
                Text(
                    text = "${progress.owned} / ${progress.total} · ${percent(progress)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(modifier = Modifier.size(TapSignSize)) {
                if (enabled) OpensArrow()
            }
        }
        WaveBar(progress.fraction, bars, key, Modifier.padding(top = 2.dp), wave = PageWave)
    }
}

/** Quante righe mostra Progress prima di "Show all". */
private const val PROGRESS_SHOWN = 6

/**
 * Una riga della card Progress, qualunque sia la vista (paese, anno, valore): [lead] è ciò che sta a sinistra (bandiera o
 * moneta, niente per gli anni), [joint] aggiunge la pillola "Joint issue", [tieBreak] ordina a pari avanzamento (l'anno).
 */
private class ProgressItem(
    val title: String,
    val progress: Progress,
    val lead: @Composable (() -> Unit)? = null,
    val joint: Boolean = false,
    val tieBreak: Int = 0,
    val onClick: () -> Unit,
) {
    val complete: Boolean get() = progress.total > 0 && progress.owned == progress.total
}

/** Dalle più vicine al completamento (frazione più alta); le complete in fondo; a pari avanzamento il più recente, poi il nome. */
private val closestFirst = compareBy<ProgressItem>(
    { it.complete },
    { -it.progress.fraction },
    { -it.tieBreak },
    { it.joint },
    { it.title },
)

/**
 * La card Progress (2026-11-01, mockup approvato; fonde le vecchie By country e By year): i chip scelgono il catalogo e il
 * selettore l'asse, Country oppure Year (commemorative) / Value (Regular Issues: una riga non ha un anno, ha un taglio).
 * Sempre dalle più vicine al completamento, senza ordinamento da scegliere. Il tocco apre la lista già su "Missing".
 */
@Composable
private fun ProgressCard(
    stats: CollectionStats,
    barMemory: BarMemory,
    onCommemorativeCountry: (String) -> Unit,
    onRegularCountry: (String) -> Unit,
    onYear: (Int, Boolean) -> Unit,
    onValue: (String) -> Unit,
) {
    var regular by rememberSaveable { mutableStateOf(false) }
    var byOther by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }

    val items: List<ProgressItem> = when {
        !regular && !byOther -> stats.commemorativeCountries.map { c ->
            ProgressItem(c.name, c.progress, lead = { Text(flagEmojiForCountry(c.paese), fontSize = 22.sp) }) { onCommemorativeCountry(c.paese) }
        }
        !regular -> stats.yearRows.map { y ->
            ProgressItem(y.anno.toString(), y.progress, joint = y.joint, tieBreak = y.anno) { onYear(y.anno, y.joint) }
        }
        !byOther -> stats.regularCountries.map { c ->
            ProgressItem(c.name, c.progress, lead = { Text(flagEmojiForCountry(c.paese), fontSize = 22.sp) }) { onRegularCountry(c.paese) }
        }
        else -> stats.values.map { v ->
            ProgressItem(v.taglio, v.progress, lead = { ValueCoin(v.taglio) }) { onValue(v.taglio) }
        }
    }
    val sorted = items.sortedWith(closestFirst)
    // I tagli sono 8 e stanno tutti: "Show all" serve solo alle liste lunghe (paesi e anni).
    val isValues = regular && byOther
    val shown = if (isValues) sorted else sorted.take(PROGRESS_SHOWN)

    // Come le schede di Anni e Paesi: ogni vista sale la prima volta che si guarda, poi è già ferma. "Show all" trova le barre piene.
    val bars = rememberBarTab(barMemory, "progress-$regular-$byOther", active = true, loaded = true)

    StatCard(StatsCard.PROGRESS.title, StatsCard.PROGRESS.icon) {
        Hint(str(R.string.progress_hint), Modifier.padding(top = 4.dp))
        // Due selettori IDENTICI (2026-11-01, il proprietario non voleva chip da una parte e segmenti dall'altra): stesso componente,
        // stessa forma, stessa larghezza. Il primo sceglie il catalogo, il secondo l'asse.
        PillSegmented(
            options = listOf(false, true),
            selected = regular,
            label = { if (it) str(R.string.regular_issues_short) else str(R.string.commemorative) },
            onSelect = { regular = it; showAll = false },
            modifier = Modifier.padding(top = 12.dp),
        )
        PillSegmented(
            options = listOf(false, true),
            selected = byOther,
            label = { str(if (!it) R.string.country else if (regular) R.string.all_group_value else R.string.year) },
            onSelect = { byOther = it; showAll = false },
            modifier = Modifier.padding(top = 10.dp),
        )
        Column(modifier = Modifier.animateContentSize(tween(Motion.NORMAL, easing = Motion.Standard)).padding(top = 6.dp)) {
            shown.forEach { ProgressRow(it, bars) }
        }
        // Cambiando elenco si richiude senza movimento: le righe che sparirebbero sono già quelle dell'altro.
        key(regular, byOther) {
            Reveal(showAll && !isValues) { sorted.drop(PROGRESS_SHOWN).forEach { ProgressRow(it, bars) } }
        }
        if (!isValues && sorted.size > PROGRESS_SHOWN) {
            // Si allarga qui sotto: la freccia in giù, a differenza di "See all" della spesa che apre un pannello.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !LocalLockedStats.current, role = Role.Button) { showAll = !showAll }
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (showAll) str(R.string.show_fewer) else str(if (byOther) R.string.show_all_years else R.string.show_all_countries, sorted.size),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                )
                ExpandArrow(showAll, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ProgressRow(item: ProgressItem, bars: BarTab) {
    val p = item.progress
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = item.onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item.lead?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            NameAndValue(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Text(item.title, style = MaterialTheme.typography.bodyMedium)
                    if (item.joint) CommonIssueBadge()
                }
                Hint(if (item.complete) str(R.string.progress_complete, p.owned, p.total) else str(R.string.progress_missing, p.owned, p.total, p.total - p.owned))
            }
            // Un anno può avere due righe, la sua e quella dell'emissione comune.
            WaveBar(p.fraction, bars, key = "${item.title}-${item.joint}", Modifier.padding(top = 2.dp), wave = PageWave)
        }
        OpensArrow()
    }
}

/** La moneta disegnata in scala reale (la stessa della scheda Values del catalogo Regular) nel suo riquadro. */
@Composable
private fun ValueCoin(taglio: String) {
    Box(modifier = Modifier.size(VALUE_COIN_SIZE), contentAlignment = Alignment.Center) {
        DenominationCoin(
            taglio = taglio,
            maxSize = VALUE_COIN_SIZE,
            modifier = Modifier.width(VALUE_COIN_SIZE * (coinScaleFor(taglio) ?: 1f)),
        )
    }
}

private val VALUE_COIN_SIZE = 30.dp

/**
 * By finish (2026-11-01, mockup approvato): tre righe come in Progress, una per finitura, con il numero di commemorative
 * possedute in quella finitura, la quota sulle commemorative possedute ([ownedCoins]; una moneta può avere più finiture,
 * quindi le quote non sommano 100%) e la freccia. Il tocco apre l'elenco già su Owned in quella finitura. Una finitura a
 * zero non si tocca (non c'è niente da aprire) e dice "None yet".
 */
@Composable
private fun FinishCard(f: FinishCounts, ownedCoins: Int, onFinish: (CoinQuality) -> Unit) {
    StatCard(StatsCard.SHINE.title, StatsCard.SHINE.icon) {
        Hint(str(R.string.finishes_hint), Modifier.padding(top = 4.dp))
        Column(modifier = Modifier.padding(top = 6.dp)) {
            FinishRow(CoinQuality.STANDARD, f.standard, ownedCoins, onFinish)
            FinishRow(CoinQuality.BU, f.bu, ownedCoins, onFinish)
            FinishRow(CoinQuality.PROOF, f.proof, ownedCoins, onFinish)
        }
        Hint(str(R.string.finishes_note), Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

@Composable
private fun FinishRow(quality: CoinQuality, count: Int, ownedCoins: Int, onFinish: (CoinQuality) -> Unit) {
    val enabled = count > 0
    val share = if (ownedCoins > 0) count.toFloat() / ownedCoins else 0f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button) { onFinish(quality) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = count.toString(),
            style = sansTitleMedium().copy(fontSize = 26.sp, fontWeight = FontWeight.Medium),
            modifier = Modifier.width(48.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            NameAndValue(modifier = Modifier.fillMaxWidth()) {
                Text(quality.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
                Hint(if (enabled) str(R.string.finish_share, String.format(Texts.locale, "%.0f", share * 100), ownedCoins) else str(R.string.none_yet))
            }
            StatBar(share, Modifier.padding(top = 4.dp))
        }
        // La freccia c'è solo dove il tocco apre qualcosa; lo spazio resta, così le barre restano allineate.
        Box(modifier = Modifier.size(TapSignSize)) {
            if (enabled) OpensArrow()
        }
    }
}

internal fun euro(cents: Long): String = formatEuro(cents.coerceAtLeast(0L))

@Composable
private fun SpendingCard(s: SpendingStats, onSpentItem: (SpentTarget) -> Unit) {
    StatCard(StatsCard.EXPENSES.title, StatsCard.EXPENSES.icon) {
        Hint(
            if (s.itemsWithPrice < s.totalItems) {
                str(R.string.based_on_some, s.itemsWithPrice, s.totalItems)
            } else {
                str(R.string.based_on_all, s.totalItems)
            },
            Modifier.padding(top = 6.dp),
        )
        // IntrinsicSize.Min: con il font ingrandito "Average per item" va a capo e i due riquadri restano alti uguali.
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpendTile(str(R.string.total_spent), euro(s.totalCents), Modifier.weight(1f).fillMaxHeight())
            SpendTile(str(R.string.average_item), euro(s.averageCents), Modifier.weight(1f).fillMaxHeight())
        }
        MostExpensive(s.ranking, onSpentItem)
        if (s.byYear.size >= 2) {
            Hint(str(R.string.per_year, s.itemsInYears), Modifier.padding(top = 14.dp))
            SpendingByYear(s.byYear)
        }
    }
}

/** Quanto è larga almeno una colonna di [SpendingByYear]: ci stanno "€1235" e l'anno. */
private val YEAR_BAR_MIN = 44.dp
private val YEAR_BAR_GAP = 6.dp
private val YEAR_BAR_MAX = 90.dp

/**
 * Una colonna per anno, con sopra quanto si è speso (euro interi, che ci stanno sempre; TalkBack legge anche i centesimi) e
 * sotto l'anno. Con pochi anni riempiono la card; con molti scorrono di lato, partendo dai più recenti.
 */
@Composable
private fun SpendingByYear(byYear: List<Pair<Int, Long>>) {
    val max = byYear.maxOf { it.second }.coerceAtLeast(1L)
    val small = MaterialTheme.typography.bodySmall
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        val fair = (maxWidth - YEAR_BAR_GAP * (byYear.size - 1)) / byYear.size
        val barWidth = maxOf(fair, YEAR_BAR_MIN)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState(initial = Int.MAX_VALUE)),
            horizontalArrangement = Arrangement.spacedBy(YEAR_BAR_GAP),
            verticalAlignment = Alignment.Bottom,
        ) {
            byYear.forEach { (year, cents) ->
                Column(
                    modifier = Modifier.width(barWidth).clearAndSetSemantics { contentDescription = "$year, ${euro(cents)}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ShrinkingText(formatWholeEuro(cents), style = small.copy(color = MaterialTheme.colorScheme.onSurface))
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .fillMaxWidth()
                            .height(YEAR_BAR_MAX * (cents.toFloat() / max).coerceIn(0.02f, 1f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Hint(year.toString(), Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun SpendTile(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        // I valori stanno in basso in entrambi i riquadri: con "Average per item" su due righe il numero di sinistra restava più in alto.
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Hint(label)
        Text(value, style = sansTitleMedium().copy(fontSize = 20.sp, fontWeight = FontWeight.Medium))
    }
}
