package com.michele.eurocoins.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/**
 * Espone le serie divisionali (1 cent - 2 euro) dal database locale, e si
 * occupa di popolarlo la prima volta leggendo `assets/regular_issues.json`
 * (esportato dalla pipeline dati — vedi repo euro-coins-data-pipeline,
 * `data/processed/ec_national_sides.jsonl`). Stesso meccanismo di
 * [CoinRepository] (hash dell'asset per ripopolare, mutex per evitare
 * doppio seeding), ma dataset separato: nessuna collezione utente qui.
 */
class RegularIssueRepository(
    private val context: Context,
    private val dao: RegularIssueDao,
    private val collectionDao: RegularCollectionDao,
    hideMicrostates: Flow<Boolean>,
    /** Come in [CoinRepository]. */
    private val onHandSave: () -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Tutte le serie, senza i microstati quando l'utente li ha nascosti dalle Impostazioni, e con le
     * foto del Lussemburgo 2026 al posto dei vecchi disegni ([withUsableImages]): applicato in lettura e non al seeding perché
     * l'asset non cambia, quindi non ripopolerebbe un database già seminato.
     */
    val series: SharedFlow<List<RegularIssueSeries>> = combine(dao.observeAll(), hideMicrostates, CoinTexts.ready) { all, hide, _ ->
        (if (hide) all.filterNot { it.paese in MICROSTATE_PAESI } else all).map { it.withUsableImages() }
    }.shareIn(scope, SharingStarted.Eagerly, replay = 1)

    /** Ultimo dataset già letto, o null se Room non ha ancora risposto: come `CoinRepository.coinsNow`. */
    val seriesNow: List<RegularIssueSeries>? get() = series.replayCache.firstOrNull()

    /** Tutte le voci di collezione dell'utente sulle monete circolanti (una per taglio+anno+qualità). */
    val collectionItems: SharedFlow<List<RegularCollectionItem>> = collectionDao.observeAll()
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    /** Le note dell'utente sulle monete circolanti (una per serie, taglio, anno e varietà). */
    val notes: SharedFlow<List<RegularCollectionNote>> = collectionDao.observeNotes()
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    /** Ultime note lette, vuote se Room non ha ancora risposto. */
    val notesNow: List<RegularCollectionNote> get() = notes.replayCache.firstOrNull().orEmpty()

    /** Stesso discorso di [seriesNow] per la collezione. */
    val collectionNow: List<RegularCollectionItem>? get() = collectionItems.replayCache.firstOrNull()

    /**
     * Tagli distinti posseduti (in qualsiasi serie, anno e qualità): quelli che il reset toglie.
     * Non è il conteggio della barra della Home, che conta le righe dentro le finestre delle serie.
     */
    val ownedCount: Flow<Int> = collectionItems.map { items -> items.map { it.seriesKey to it.taglio }.toSet().size }

    /**
     * Tutte le serie (anche i microstati nascosti) e la collezione letti ora, per l'export CSV e per la pulizia delle
     * foto (che cancella quelle non elencate qui: gli indirizzi devono essere quelli di [series]). Vedi `CoinRepository.exportSnapshot`.
     */
    suspend fun exportSnapshot(): Pair<List<RegularIssueSeries>, List<RegularCollectionItem>> =
        dao.observeAll().first().map { it.withUsableImages() } to collectionDao.getAll()

    /** Le note lette ora dal database, per l'export CSV. */
    suspend fun exportNotes(): List<RegularCollectionNote> = collectionDao.getAllNotes()

    /** Svuota la collezione Regular dell'utente, note comprese; il catalogo `regular_issue_series` non viene toccato. */
    suspend fun resetCollection() = collectionDao.deleteAll()

    /**
     * Salva in blocco le annate/qualità possedute di un taglio ([entries]): quelle non presenti
     * vengono rimosse. Conserva la data di aggiunta delle voci già esistenti (stessa (anno,
     * qualità, varietà, zecca)). Stesso pattern di `CoinRepository.saveCollection`, ma qui la chiave include
     * anche l'anno perché più annate dello stesso taglio possono coesistere.
     *
     * [window]: la serie guardata mostra (e quindi può cambiare) solo gli anni della sua finestra di
     * tempo (vedi [denominationsOf]); un taglio rimasto invariato è la stessa moneta in più serie, e
     * salvare dalla serie 2 non deve cancellare le annate della serie 1. Le voci FUORI finestra
     * restano com'erano; senza finestra si sostituisce tutto, come prima.
     *
     * [editableMints]: le zecche che il pannello può cambiare (`null` = tutte), vedi [planRegularSave]. La
     * chiave di una voce è (anno, qualità, varietà, zecca).
     *
     * [notes]: le note per anno (e varietà); un anno assente resta com'è (senza Pro la mappa è vuota), un testo vuoto
     * toglie la nota.
     */
    suspend fun saveCollection(
        seriesKey: String,
        taglio: String,
        paese: String,
        entries: List<RegularCollectionEntry>,
        window: SeriesDenomination? = null,
        editableMints: Set<String>? = null,
        notes: Map<YearOption, String> = emptyMap(),
    ) {
        onHandSave()
        // La logica (finestra, voci senza anno, zecche modificabili) sta in [planRegularSave], pura e provata;
        // qui solo la lettura delle voci esistenti e le scritture.
        val viewedKey = window?.viewed?.stableKey ?: seriesKey
        val sameKey = viewedKey == seriesKey
        val writes = planRegularSave(
            seriesKey = seriesKey,
            viewedKey = viewedKey,
            taglio = taglio,
            paese = paese,
            entries = entries,
            atOrigin = collectionDao.itemsFor(seriesKey, taglio),
            atViewed = if (sameKey) emptyList() else collectionDao.itemsFor(viewedKey, taglio),
            inWindow = window?.let { w -> { year: Int -> w.contains(year) } },
            editableMints = editableMints,
            now = System.currentTimeMillis(),
        )
        collectionDao.save(taglio, writes, planRegularNotes(seriesKey, viewedKey, taglio, notes))
    }

    /**
     * Tocco con Quick add su una riga ([QuickTap], deciso da [quickTapForRegular] su [items], le voci della riga):
     * aggiunge la voce senza anno o la toglie. [QuickTap.CONFIRM_REMOVE] non fa niente: lo gestisce la schermata
     * mostrando la conferma di rimozione.
     */
    suspend fun quickToggle(window: SeriesDenomination, items: List<RegularCollectionItem>) {
        val saved = collectionDao.getAllNotes()
        val hasNote = items.any { item -> saved.any { item.hasNote(it) } }
        val entries = when (quickTapForRegular(items, hasNote)) {
            QuickTap.ADD -> listOf(RegularCollectionEntry(anno = NO_YEAR, quality = CoinQuality.NO_FINISH, priceCents = null))
            QuickTap.REMOVE -> emptyList()
            QuickTap.CONFIRM_REMOVE -> return
        }
        saveCollection(window.series.stableKey, window.image.taglio, window.series.paese, entries, window)
    }

    private val seedMutex = Mutex()
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Allinea il database a `assets/regular_issues.json`, come `CoinRepository.ensureSeeded()`. */
    suspend fun ensureSeeded() = seedMutex.withLock {
        withContext(Dispatchers.IO) {
            val bytes = context.assets.open(ASSET_FILE_NAME).use { it.readBytes() }
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            if (prefs.getString(KEY_ASSET_HASH, null) == hash && dao.count() > 0) return@withContext

            val parsed = jsonFormat.decodeFromString<List<RegularIssueSeriesJson>>(bytes.decodeToString())
            dao.replaceAll(parsed.map { it.toEntity() })
            prefs.edit().putString(KEY_ASSET_HASH, hash).apply()
        }
    }

    companion object {
        private const val ASSET_FILE_NAME = "regular_issues.json"
        private const val PREFS_NAME = "regular_issues_dataset"
        private const val KEY_ASSET_HASH = "regular_issues_asset_sha256"
        private val jsonFormat = Json { ignoreUnknownKeys = true }
    }
}
