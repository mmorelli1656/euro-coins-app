package com.michele.eurocoins.data

import android.content.res.AssetManager
import com.michele.eurocoins.text.Texts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Titolo e storia di una commemorativa in un'altra lingua. [source]: "ecb" = pagina ufficiale BCE, "manual" = tradotto da noi. */
@Serializable
data class TranslatedCoin(val title: String, val notes: String? = null, val source: String)

/** La descrizione di una serie o di un taglio in un'altra lingua. */
@Serializable
data class TranslatedText(val text: String, val source: String)

/**
 * I testi delle monete in una lingua, da `assets/texts_<lingua>.json` (`scripts/export-texts.ps1`). Chiavi: [Coin.naturalKey] per
 * le commemorative, "paese|ordine" per le serie, "paese|ordine|taglio" per i tagli.
 */
@Serializable
data class TranslatedTexts(
    val coins: Map<String, TranslatedCoin> = emptyMap(),
    val series: Map<String, TranslatedText> = emptyMap(),
    val regularCoins: Map<String, TranslatedText> = emptyMap(),
)

/**
 * Le traduzioni dei testi delle monete. L'inglese resta nel catalogo (`coins.json`, `regular_issues.json`) e da lì viene la chiave
 * della collezione ([Coin.stableKey]): qui c'è solo ciò che si MOSTRA. Per questo non passano da Room: niente migrazione, niente
 * ripopolamento, e un testo che manca si vede in inglese.
 *
 * Si leggono in sottofondo all'avvio, qualunque sia la lingua: la ricerca trova una moneta anche con le parole dell'altra lingua.
 * Solo chi vede l'app tradotta aspetta che siano pronti ([ready]), così un titolo inglese non lampeggia prima di quello italiano.
 */
object CoinTexts {
    private val json = Json { ignoreUnknownKeys = true }

    /** `null` = non ancora letti. */
    private val loaded = MutableStateFlow<Map<String, TranslatedTexts>?>(null)

    /** La lingua dei testi quando si può mostrare: subito per l'inglese, a lettura finita per le altre. */
    val ready: Flow<String> = combine(Texts.language, loaded) { language, texts ->
        language.takeIf { it == Texts.ENGLISH || texts != null }
    }.filterNotNull().distinctUntilChanged()

    /** Un asset che manca o non si legge lascia i testi inglesi, senza errori. */
    fun load(assets: AssetManager) = install(
        TRANSLATED_LANGUAGES.associateWith { language ->
            runCatching { parse(assets.open("texts_$language.json").use { it.readBytes() }.decodeToString()) }
                .getOrDefault(TranslatedTexts())
        },
    )

    internal fun parse(text: String): TranslatedTexts = json.decodeFromString(text)

    internal fun install(texts: Map<String, TranslatedTexts>) {
        loaded.value = texts
    }

    private val current: TranslatedTexts? get() = loaded.value?.get(Texts.language.value)

    fun of(coin: Coin): TranslatedCoin? = current?.coins?.get(coin.naturalKey)

    fun of(series: RegularIssueSeries): TranslatedText? = current?.series?.get(series.textKey)

    fun of(series: RegularIssueSeries, taglio: String): TranslatedText? = current?.regularCoins?.get("${series.textKey}|$taglio")

    /** I titoli di [coin] in tutte le lingue lette, per la ricerca. */
    fun titlesOf(coin: Coin): List<String> {
        val key = coin.naturalKey
        return loaded.value.orEmpty().values.mapNotNull { it.coins[key]?.title }
    }

    /** Le storie di [coin] in tutte le lingue lette, per la ricerca nelle descrizioni. */
    fun notesOf(coin: Coin): List<String> {
        val key = coin.naturalKey
        return loaded.value.orEmpty().values.mapNotNull { it.coins[key]?.notes }
    }

    /** Lo stesso per un taglio di una serie. */
    fun descriptionsOf(series: RegularIssueSeries, taglio: String): List<String> =
        loaded.value.orEmpty().values.mapNotNull { it.regularCoins["${series.textKey}|$taglio"]?.text }

    /** Cambia quando i testi arrivano: chi ne ha ricavato qualcosa lo rifà. */
    internal val loadedTexts: Any? get() = loaded.value

    private val RegularIssueSeries.textKey: String get() = "$paese|$ordineCronologico"

    /** Le lingue con un file di testi delle monete, oltre all'inglese. Una lingua nuova si aggiunge qui e in [Texts]. */
    private val TRANSLATED_LANGUAGES = listOf(Texts.ITALIAN)
}
