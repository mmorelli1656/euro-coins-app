package com.michele.eurocoins.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Una "serie" (sezione così come strutturata dalla fonte EC "National sides
 * of euro coins") delle monete divisionali (1 cent - 2 euro) di un paese,
 * così come vive nel database locale. Alcuni paesi hanno più serie (cambi
 * di ritratto/stemma): vedi `ordineCronologico`. Testo/struttura vengono
 * dalla fonte EC ([fonteDati]), le immagini quasi sempre dalla BCE — vedi
 * [RegularIssueImage.fonteDati], che può differire da questo.
 *
 * A differenza di `Coin`, [immagini] è una lista annidata (fino a 8, una per
 * taglio): non ha una tabella propria perché è sempre letta/scritta insieme
 * alla serie, mai interrogata da sola — vedi [RegularIssueConverters].
 */
@Entity(tableName = "regular_issue_series")
data class RegularIssueSeries(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paese: String,
    val zeccaEmittente: String,
    val zeccaRaw: String,
    val ordineCronologico: Int,
    val numeroSerieIpotesi: Int,
    val intestazioneRaw: String?,
    val descrizione: String,
    /** Anni a 4 cifre citati nel testo, NON affidabile come "anno di inizio" della serie — vedi NOTES.md della pipeline. */
    val anniCitati: List<Int>,
    val immagini: List<RegularIssueImage>,
    val possibileIncongruenza: Boolean,
    val fonteDati: String,
)

@Serializable
data class RegularIssueImage(
    val taglio: String,
    val taglioRaw: String,
    val urlImmagineFonte: String?,
    val licenzaImmagine: String,
    val attribuzioneImmagineRaw: String?,
    /**
     * Fonte di QUESTA immagine ("ecb" quasi sempre, "bcl" per il Lussemburgo): può differire dal
     * `fonteDati` della serie che la contiene. Default "" (non null: kotlinx.serialization ha
     * bisogno di un default, non basta renderlo nullable, per non fallire in decodifica) perché
     * [immagini] è salvata come blob JSON in Room (vedi [RegularIssueConverters]): senza,
     * l'aggiunta di questo campo mandava in crash all'avvio chi aveva già righe vecchie salvate,
     * lette prima che `ensureSeeded()` facesse in tempo a ripopolarle con l'asset nuovo.
     */
    val fonteDati: String = "",
    /**
     * Tirature per anno e qualità di QUESTO taglio in QUESTA serie (Numista, abbinate per anni, con le correzioni
     * da fonti ufficiali di [fontiTirature]: vedi `scripts/export-regular-issues.ps1`). Vuota dove Numista non ha il type (Bulgaria,
     * Lussemburgo 2026 2 euro...): la card MINTAGES mostra "—". Default lista vuota, non null:
     * stesso motivo di [fonteDati] sopra, un campo nuovo su un blob JSON Room deve avere un
     * default o kotlinx.serialization crasha leggendo righe già salvate col JSON vecchio — vale
     * per TUTTI i campi sotto.
     */
    val tirature: List<RegularIssueMintage> = emptyList(),
    /**
     * Descrizione del disegno nazionale di QUESTO taglio, in inglese: da Numista dove
     * c'è il type ([descrizioneFonte] = "numista"), altrimenti dalla pagina BCE del taglio ("ecb",
     * un unico testo per paese che a volte descrive più serie insieme), o scritta a mano dalla
     * pagina dell'emittente ("bcl" = Lussemburgo 2026). Null se nessuna fonte copre quella serie.
     */
    val descrizione: String? = null,
    val descrizioneFonte: String? = null,
    /** Pagina da cui viene [descrizione] (Numista o BCE): attribuzione sempre visibile nei crediti. */
    val fonteUrl: String? = null,
    /** N# del type Numista "principale" di questa serie+taglio (quello di [descrizione] e dei crediti sotto). */
    val numistaId: Int? = null,
    /** Zecche fisiche unite da "; " e già senza doppioni — si mostra con [displayMint]. */
    val zeccaFisicaRaw: String? = null,
    /** Lato nazionale (campo `obverse` di Numista: la convenzione è invertita, vedi NOTES.md della pipeline). */
    val incisoreRaw: String? = null,
    val disegnatoreRaw: String? = null,
    /**
     * True se [disegnatoreRaw] è un nome solo probabile (l'incisore Numista usato come ipotesi): l'interfaccia lo
     * mostra in corsivo con la nota «ruolo approssimativo». Default false, come ogni campo nuovo di questo blob.
     */
    val disegnatoreProbabile: Boolean = false,
    /**
     * Zecca per anno (un elemento per anno con tirature e almeno una zecca nota o probabile; un
     * anno senza elemento = zecca NON nota, mai "nessuna zecca"). Lista vuota di default come i
     * campi sopra, e vuota anche nell'asset committato (export `-ExcludeNumista`): niente
     * etichette nella tabella "by year". Vedi [yearMintLabels].
     */
    val zecchePerAnno: List<RegularIssueYearMint> = emptyList(),
    /**
     * Primo e ultimo anno di QUESTO taglio in QUESTA serie, per l'elenco di anni del pannello di
     * collezione (l'utente sceglie, non scrive): [annoInizio] è il primo anno datato (il 1999 per
     * Belgio/Francia/..., per la prima serie), [annoFine] null = serie ancora aperta. Non vengono da
     * Numista (intestazioni delle serie + anno d'ingresso nell'euro): ci sono anche nell'asset
     * committato. Null (default) = asset vecchio: il pannello ripiega su 2002 .. anno corrente.
     */
    val annoInizio: Int? = null,
    val annoFine: Int? = null,
    /**
     * Le fonti ufficiali da cui vengono i numeri corretti o aggiunti a mano (sigle come "gazzetta_ufficiale", vedi
     * [displaySourceName] e [mintageSourceUrl]), da quella che ne dà di più. Una scheda Numista ("numista:5028") c'è solo
     * dove [numistaId] manca ma il numero viene da lì: il credito a Numista non può mancare. Vuota = tutto da Numista.
     */
    val fontiTirature: List<String> = emptyList(),
    /** Gli anni in cui NON fu coniata, solo dove lo dice una fonte ufficiale. Servono alla tabella per anno ([mintageYearRows]), non ai riassunti. */
    val nonConiate: List<RegularIssueNotStruck> = emptyList(),
)

/**
 * Zecca di un anno di un taglio, con i due livelli di affidabilità della pipeline: [zecche]
 * certe (lettera, marchio, commento, fonte ufficiale o regola nazionale documentata) e
 * [probabili] (Wikipedia o inferenza dichiarata, usate solo dove non c'è nulla di certo).
 * Stringhe grezze di Numista ("Royal Dutch Mint"): si mostrano con [mintCountry]. Più zecche
 * nello stesso anno sono possibili (Germania: 5, Grecia 2002: due).
 *
 * [perZecca]: la divisione delle tirature dell'anno tra le zecche, SOLO dove la fonte la dà e le
 * zecche sono di paesi diversi (oggi Grecia 2002: zecca nazionale + Parigi/Madrid/Finlandia per i
 * pezzi aggiuntivi); vuota altrove — lo script di export la scrive solo in quel caso. Le tirature
 * dell'anno (`RegularIssueMintage`) restano il totale: [perZecca] è il dettaglio, non un di più.
 */
@Serializable
data class RegularIssueYearMint(
    val anno: Int,
    val zecche: List<String> = emptyList(),
    val probabili: List<String> = emptyList(),
    @SerialName("per_zecca") val perZecca: List<RegularIssueMintShare> = emptyList(),
)

/**
 * Quota di un anno battuta da una zecca (o da un gruppo di zecche): nomi grezzi e tirature per
 * qualità, nulle dove quella qualità non ha un dato per quel gruppo.
 */
@Serializable
data class RegularIssueMintShare(
    val zecche: List<String>,
    val standard: Long? = null,
    val bu: Long? = null,
    val proof: Long? = null,
)

/**
 * Una tiratura: un anno, una qualità, un numero — più di una per taglio quando la serie copre più
 * anni. `Long` e non `Int`: la Germania 2002 ha 4 miliardi di 1 cent standard, e la somma su tutti
 * gli anni sfora i 2,1 miliardi anche per tagli più modesti.
 */
@Serializable
data class RegularIssueMintage(
    val anno: Int,
    val quality: CoinQuality,
    val tiratura: Long,
)

/**
 * Una moneta non coniata in [anno]: in nessuna finitura, o solo in [quality] (le fonti che contano la sola circolazione).
 * [zecche] non vuota = solo quelle lettere (Germania 10 cent 2004: A e J), mentre le altre coniarono.
 */
@Serializable
data class RegularIssueNotStruck(
    val anno: Int,
    val quality: CoinQuality? = null,
    val zecche: List<String> = emptyList(),
) {
    fun covers(year: Int, finish: CoinQuality): Boolean = anno == year && (quality == null || quality == finish)
}

/** Serializza [RegularIssueSeries.anniCitati] e [RegularIssueSeries.immagini] a stringa JSON per Room. */
class RegularIssueConverters {
    @TypeConverter
    fun anniCitatiToString(value: List<Int>): String = json.encodeToString(value)

    @TypeConverter
    fun anniCitatiFromString(value: String): List<Int> = json.decodeFromString(value)

    @TypeConverter
    fun immaginiToString(value: List<RegularIssueImage>): String = json.encodeToString(value)

    @TypeConverter
    fun immaginiFromString(value: String): List<RegularIssueImage> = json.decodeFromString(value)

    companion object {
        private val json = Json
    }
}
