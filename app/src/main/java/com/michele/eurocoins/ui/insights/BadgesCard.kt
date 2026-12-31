package com.michele.eurocoins.ui.insights

import com.michele.eurocoins.ui.components.TapHint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Badge
import com.michele.eurocoins.data.BadgeId
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.badgeProgress
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.BarMemory
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.LocalQuickAdd
import com.michele.eurocoins.ui.components.PageWave
import com.michele.eurocoins.ui.components.SIMPLE_MODE_DETAILS_NOTE
import com.michele.eurocoins.ui.components.ShrinkingText
import com.michele.eurocoins.ui.components.WaveBar
import com.michele.eurocoins.ui.components.rememberBarTab
import com.michele.eurocoins.ui.detail.DetailCard
import com.michele.eurocoins.ui.detail.sansTitleMedium
import com.michele.eurocoins.ui.theme.Motion
import kotlinx.coroutines.delay

/** Quante medaglie per riga della griglia. */
private const val BADGES_PER_ROW = 4

private val MedalSize = 52.dp

/** Le lettere di una parola che sta di sicuro in una cella. */
private const val LONGEST_WORD = 11

/** Quanto può crescere il testo delle etichette sotto le medaglie (la cella ha una larghezza fissa): oltre, le parole si spezzano. */
private const val MAX_LABEL_FONT_SCALE = 1.15f

/** Nome, spiegazione e simbolo (icona Material o disegno [BadgeArt]) di una medaglia: i testi sono nostri, i numeri arrivano dal dato. */
private class BadgeCopy(val name: String, val how: String, val icon: ImageVector? = null, val art: BadgeArt? = null)

private fun BadgeId.copy(): BadgeCopy = when (this) {
    // Le monete si impilano: una moneta, una colonna, due, tre (2026-11-01, "poca differenza tra 250 e 500"). Niente numeri nei simboli.
    BadgeId.FIRST_COIN -> BadgeCopy(str(R.string.badge_first_coin), str(R.string.badge_first_coin_text), art = BadgeArt.COIN)
    BadgeId.COINS_100 -> BadgeCopy(str(R.string.badge_commemorative, 100), str(R.string.badge_own_text, 100), art = BadgeArt.STACK_100)
    BadgeId.COINS_250 -> BadgeCopy(str(R.string.badge_commemorative, 250), str(R.string.badge_own_text, 250), art = BadgeArt.STACK_250)
    BadgeId.COINS_500 -> BadgeCopy(str(R.string.badge_commemorative, 500), str(R.string.badge_own_text, 500), art = BadgeArt.STACK_500)
    BadgeId.FIRST_BU -> BadgeCopy(str(R.string.badge_first_bu), str(R.string.badge_first_bu_text), Icons.Outlined.Diamond)
    BadgeId.FIRST_PROOF -> BadgeCopy(str(R.string.badge_first_proof), str(R.string.badge_first_proof_text), Icons.Outlined.AutoAwesome)
    BadgeId.JOINT_ISSUE -> BadgeCopy(str(R.string.joint_issue), str(R.string.badge_joint_text), art = BadgeArt.EU_STARS)
    BadgeId.FAVORITE_COUNTRY -> BadgeCopy(str(R.string.badge_favorite_country), str(R.string.badge_favorite_country_text), Icons.Outlined.Flag)
    BadgeId.EUROPE_TOUR -> BadgeCopy(str(R.string.badge_europe_tour), str(R.string.badge_europe_tour_text), Icons.Outlined.Map)
    BadgeId.FIRST_SERIES -> BadgeCopy(str(R.string.badge_first_series), str(R.string.badge_first_series_text), Icons.Outlined.Extension)
    BadgeId.TEN_SERIES -> BadgeCopy(str(R.string.badge_ten_series), str(R.string.badge_ten_series_text), Icons.Outlined.EmojiEvents)
    BadgeId.FIRST_DECADE -> BadgeCopy(str(R.string.badge_first_decade), str(R.string.badge_first_decade_text), Icons.Outlined.CalendarMonth)
    BadgeId.TEN_SPARES -> BadgeCopy(str(R.string.badge_ten_spares), str(R.string.badge_ten_spares_text), Icons.Outlined.ContentCopy)
    BadgeId.DIARY -> BadgeCopy(str(R.string.badge_diary), str(R.string.badge_diary_text), Icons.Outlined.EditNote)
    BadgeId.SAME_MINT -> BadgeCopy(str(R.string.badge_same_mint), str(R.string.badge_same_mint_text), Icons.Outlined.LocationCity)
    BadgeId.FIVE_MINTS -> BadgeCopy(str(R.string.badge_five_mints), str(R.string.badge_five_mints_text), Icons.Outlined.Factory)
    BadgeId.BIG_SPENDER -> BadgeCopy(str(R.string.badge_big_spender), str(R.string.badge_big_spender_text), Icons.Outlined.Payments)
    BadgeId.TRIPLE_THREAT -> BadgeCopy(str(R.string.badge_triple), str(R.string.badge_triple_text), Icons.Outlined.Layers)
    BadgeId.SMALL_CHANGE -> BadgeCopy(str(R.string.badge_small_change), str(R.string.badge_small_change_text), Icons.Outlined.Savings)
    // ΕΥΡΩ = "euro" in greco (lettere greche maiuscole), e il tempio è la Grecia: la serie EFS è greca.
    BadgeId.LETTER_HUNTER -> BadgeCopy(
        str(R.string.badge_hunter),
        str(R.string.badge_hunter_text),
        Icons.Outlined.AccountBalance,
    )
}

/** Il nome di una medaglia, per l'avviso. */
internal val BadgeId.title: String get() = copy().name

/**
 * Il contenuto della pagina Medaglie ([BadgesScreen]; fino al 2026-12-31 una card di Statistics, solo Pro): venti medaglie in cinque righe
 * per tema (monete commemorative, set commemorativi, Regular, finiture e soldi, Pro), di cui quattro "just for fun" a quadrato morbido
 * (il cerchio dice "soglia", il quadrato "battuta"). Le conquistate sono piene, le altre spente con il progresso sotto; il
 * tocco apre sotto la riga il perché e, se non conquistata, la barra e un tasto verso ciò che manca.
 *
 * Le quattro del Pro sono in fondo, una riga come le altre (niente titolo né filetto: sembrava un reparto chiuso). Senza Pro hanno
 * un piccolo lucchetto, non si contano e non dicono a che punto si è; ottenute sono d'oro.
 */
@Composable
internal fun BadgesCard(badges: List<Badge>, isPro: Boolean, barMemory: BarMemory, onGo: (BadgeTarget) -> Unit) {
    if (badges.isEmpty()) return
    // Collezione vuota: "Prima moneta" è già aperta, con il suo tasto. Una pagina tutta spenta non direbbe da dove cominciare.
    val startsOpen = badges.none { it.earned }
    // L'ultima medaglia toccata resta in memoria anche a dettaglio chiuso: serve a farlo richiudere con la sua animazione.
    var selectedName by rememberSaveable { mutableStateOf(if (startsOpen) BadgeId.FIRST_COIN.name else null) }
    var open by rememberSaveable { mutableStateOf(startsOpen) }
    val selected = badges.firstOrNull { it.id.name == selectedName }
    val progress = badges.badgeProgress(isPro)
    DetailCard {
        Text(
            str(R.string.badges_earned, progress.owned, progress.total),
            style = sansTitleMedium(),
            modifier = Modifier.semantics { heading() },
        )
        TapHint(str(R.string.tap_badge), Modifier.padding(top = 4.dp))
        BadgeGrid(
            isPro = isPro,
            badges = badges,
            selected = selected,
            open = open,
            barMemory = barMemory,
            onGo = onGo,
            modifier = Modifier.padding(top = 14.dp),
        ) { tapped ->
            if (open && selected?.id == tapped.id) {
                open = false
            } else {
                selectedName = tapped.id.name
                open = true
            }
        }
    }
}

/**
 * La griglia, quattro per riga. Il dettaglio di una medaglia si apre SUBITO SOTTO la sua riga (prima stava sotto tutta la griglia,
 * quattro righe più in basso e spesso fuori schermo), con la stessa apertura dall'alto della History ([Reveal]).
 */
@Composable
private fun BadgeGrid(
    isPro: Boolean,
    badges: List<Badge>,
    selected: Badge?,
    open: Boolean,
    barMemory: BarMemory,
    onGo: (BadgeTarget) -> Unit,
    modifier: Modifier = Modifier,
    onTap: (Badge) -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        badges.chunked(BADGES_PER_ROW).forEach { row ->
            // Riga e dettaglio sono UN elemento: con lo spazio tra gli elementi un dettaglio chiuso (altezza zero) lascerebbe 10 dp in più.
            Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { badge ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            BadgeCell(badge, badge.isLocked(isPro), open && badge.id == selected?.id, reserveProgress = row.any { !it.earned }, onTap = onTap)
                        }
                    }
                    // Una riga corta lascia lo spazio delle medaglie che mancano, così le colonne restano allineate.
                    repeat(BADGES_PER_ROW - row.size) { Box(modifier = Modifier.weight(1f)) }
                }
                if (selected != null) {
                    val here = open && row.any { it.id == selected.id }
                    Reveal(visible = here) {
                        // Il dettaglio dell'ultima riga si aprirebbe sotto il bordo dello schermo.
                        ScrollIntoView(selected.id, active = here) { BadgeDetail(selected, selected.isLocked(isPro), barMemory, onGo) }
                    }
                }
            }
        }
    }
}

private fun Badge.isLocked(isPro: Boolean) = id.isPro && !isPro

/**
 * Finita l'apertura, scorre la pagina quanto basta perché [content] si veda tutto, con un po' d'aria sotto. Non se è
 * [active] falso: il dettaglio che si sta chiudendo in un'altra riga riporterebbe indietro la pagina.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScrollIntoView(key: Any, active: Boolean, content: @Composable () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val below = with(LocalDensity.current) { 24.dp.toPx() } + WindowInsets.navigationBars.getBottom(LocalDensity.current)
    LaunchedEffect(key, active) {
        if (!active) return@LaunchedEffect
        delay(Motion.NORMAL.toLong())
        requester.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + below))
    }
    Box(modifier = Modifier.onSizeChanged { size = it }.bringIntoViewRequester(requester)) { content() }
}

@Composable
private fun BadgeCell(badge: Badge, locked: Boolean, selected: Boolean, reserveProgress: Boolean, onTap: (Badge) -> Unit) {
    val copy = badge.id.copy()
    val earned = badge.earned && !locked
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent)
            .clickable { onTap(badge) }
            .semantics {
                role = Role.Button
                this.selected = selected
                contentDescription = copy.name + ", " + when {
                    locked -> str(R.string.badges_only_pro)
                    badge.earned -> str(R.string.badge_cell_earned)
                    else -> str(R.string.badge_cell_not_yet, cellProgress(badge))
                }
            }
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Box {
            Medal(badge.id, earned = earned)
            if (locked) LockMark(selected, Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 3.dp))
        }
        // La cella ha una larghezza fissa (un quarto della card): con il font al 130% "countries" non ci stava e si spezzava a metà parola
        // ("countrie" / "s"). Qui il testo cresce al massimo del 115%, come la pillola "Joint" in Browse; il resto della pagina segue il font.
        val capped = LocalDensity.current.let { Density(it.density, fontScale = it.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE)) }
        CompositionLocalProvider(LocalDensity provides capped) {
        val nameStyle = MaterialTheme.typography.bodySmall.copy(
            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (copy.name.split(' ').any { it.length > LONGEST_WORD }) {
            // "100 commemorative": la parola è più larga della cella e si spezzerebbe. Una riga per parola, che si stringe.
            Column(Modifier.padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                for (word in copy.name.split(' ')) ShrinkingText(word, nameStyle)
            }
        } else if (' ' in copy.name) {
            // Larghezza massima: "Big spender" e "Triple threat" riempivano la cella e si toccavano; così vanno a capo con un po' d'aria.
            Text(copy.name, style = nameStyle, maxLines = 2, modifier = Modifier.padding(top = 6.dp).widthIn(max = 68.dp))
        } else {
            // Una parola sola non ha dove andare a capo: "Spendaccione" si spezzava in "Spendaccio" / "ne".
            ShrinkingText(copy.name, nameStyle, Modifier.padding(top = 6.dp))
        }
        // La riga del progresso c'è anche per le conquistate, ma solo se nella riga c'è almeno una medaglia da fare: una riga
        // tutta conquistata non lascia uno spazio vuoto sotto le etichette.
        if (!locked && (!badge.earned || reserveProgress)) {
            Text(
                text = if (badge.earned) " " else cellProgress(badge),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
    }
}

/**
 * Il lucchetto di una medaglia del Pro, sul bordo del disco: l'anello del colore della card lo stacca dal tratteggio. Ha i colori
 * della pillola "Pro" ([com.michele.eurocoins.ui.components.ProPill]); in oro (provato il 2026-12-31) sembrava un avviso, che nell'app
 * vuol dire "dato incerto".
 */
@Composable
private fun LockMark(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val behind = if (selected) colors.onSurface.copy(alpha = 0.08f).compositeOver(colors.surface) else colors.surface
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(22.dp).background(behind, CircleShape).padding(2.dp).background(colors.secondaryContainer, CircleShape),
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(12.dp))
    }
}

/** "37 / 40"; per i soldi la percentuale (64% di €100), perché "€64.00 / €100.00" non sta sotto una medaglia. */
private fun cellProgress(b: Badge): String =
    if (b.id == BadgeId.BIG_SPENDER) "${b.progress * 100 / b.target}%" else "${b.progress} / ${b.target}"

/** Il disco di una medaglia: pieno se ottenuta (verde, oro per quelle del Pro), altrimenti solo il bordo tratteggiato. */
@Composable
internal fun Medal(id: BadgeId, earned: Boolean, size: Dp = MedalSize) {
    val copy = id.copy()
    val colors = MaterialTheme.colorScheme
    val scale = size / MedalSize
    val shape: Shape = if (id.isFun) RoundedCornerShape(14.dp * scale) else CircleShape
    val fill = if (id.isPro) colors.secondary else colors.primary
    val dash = colors.onSurfaceVariant.copy(alpha = 0.55f)
    val radius = if (id.isFun) 14.dp * scale else size / 2
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .then(
                if (earned) {
                    Modifier.clip(shape).background(fill)
                } else {
                    // Bordo tratteggiato = "ancora da conquistare", senza colore di stato: il pieno è l'unico segnale forte.
                    Modifier.drawBehind {
                        val stroke = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                        )
                        val inset = stroke.width / 2
                        drawRoundRect(
                            color = dash,
                            topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                            size = Size(this.size.width - stroke.width, this.size.height - stroke.width),
                            cornerRadius = CornerRadius(radius.toPx()),
                            style = stroke,
                        )
                    }
                },
            ),
    ) {
        val tint = when {
            !earned -> colors.onSurfaceVariant.copy(alpha = 0.7f)
            id.isPro -> colors.onSecondary
            else -> colors.onPrimary
        }
        if (copy.art != null) {
            Canvas(modifier = Modifier.size(30.dp * scale)) { drawBadgeArt(copy.art, tint) }
        } else if (copy.icon != null) {
            Icon(imageVector = copy.icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp * scale))
        }
    }
}

/**
 * Il perché di una medaglia: conquistata con la sua riga, altrimenti barra, progresso e il tasto verso ciò che manca. Una del
 * Pro, per chi non ce l'ha ([locked]), dice cosa chiede e porta al Pro.
 */
@Composable
private fun BadgeDetail(badge: Badge, locked: Boolean, barMemory: BarMemory, onGo: (BadgeTarget) -> Unit) {
    val copy = badge.id.copy()
    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(copy.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Hint(if (locked) str(R.string.badges_only_pro) else if (badge.earned) str(R.string.badge_earned) else str(R.string.badge_not_yet))
        }
        Hint(copy.how, Modifier.padding(top = 4.dp))
        if (locked) {
            val pro = LocalProAccess.current
            DetailButton(str(R.string.go_pro), pro.onGoPro)
        } else if (badge.earned) {
            if (badge.note != null) {
                Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(badge.note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 6.dp))
                }
            }
        } else {
            // Sale la prima volta che si apre quella medaglia, poi è già ferma.
            val bars = rememberBarTab(barMemory, "badge-${badge.id.name}", active = true, loaded = true)
            WaveBar(Progress(badge.progress, badge.target).fraction, bars, key = "bar", Modifier.padding(top = 8.dp), wave = PageWave)
            val line = listOfNotNull(
                if (badge.id == BadgeId.BIG_SPENDER) null else cellProgress(badge),
                badge.note,
            ).joinToString(" · ")
            if (line.isNotEmpty()) Hint(line, Modifier.padding(top = 6.dp))
            // Con la Simple mode accesa finiture, prezzi, copie e note non si possono scrivere: la medaglia sembrerebbe rotta.
            if (badge.id.needsDetails && LocalQuickAdd.current) Hint(SIMPLE_MODE_DETAILS_NOTE, Modifier.padding(top = 6.dp))
            if (badge.go != null && badge.goLabel != null) DetailButton(badge.goLabel) { onGo(badge.go) }
        }
    }
}

@Composable
private fun DetailButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) { Text(text, maxLines = 1) }
}
