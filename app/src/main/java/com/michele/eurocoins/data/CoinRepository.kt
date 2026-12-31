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
 * Espone le monete dal database locale, e si occupa di popolarlo la prima
 * volta leggendo `assets/coins.json` (esportato dalla pipeline dati — vedi
 * repo euro-coins-data-pipeline, `data/processed/ecb_coins.jsonl`).
 *
 * Le immagini NON sono incluse nell'asset: vengono caricate on-demand da
 * `Coin.urlImmagineFonte` (gli URL originali della fonte) con Coil, che le
 * mette in cache su disco dopo il primo caricamento.
 */
class CoinRepository(
    private val context: Context,
    private val dao: CoinDao,
    private val collectionDao: CollectionDao,
    hideMicrostates: Flow<Boolean>,
    /** Chiamato appena l'utente salva una moneta a mano, prima di scrivere: vedi [BadgeCenter.onHandSave]. */
    private val onHandSave: () -> Unit = {},
) {
    // Catalogo e collezione sono "caldi" (letti da subito e con l'ultimo valore in replay): quando si apre
    // Browse o un elenco i dati ci sono già e la prima schermata si costruisce senza aspettare Room.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Catalogo visibile: senza i microstati quando l'utente li ha nascosti dalle Impostazioni. Si ricalcola se cambia la
     * lingua: l'ordine è quello dei nomi dei paesi mostrati.
     */
    val coins: SharedFlow<List<Coin>> = combine(dao.observeAll(), hideMicrostates, CoinTexts.ready) { all, hide, _ ->
        (if (hide) all.filterNot { it.isMicrostate } else all).inCatalogOrder()
    }.shareIn(scope, SharingStarted.Eagerly, replay = 1)

    /** Tutte le voci di collezione dell'utente (una per moneta+qualità). */
    val collectionItems: SharedFlow<List<CollectionItem>> = collectionDao.observeAll()
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    /** Le note dell'utente, per chiave della moneta. */
    val notes: SharedFlow<Map<String, String>> = collectionDao.observeNotes()
        .map { notes -> notes.associate { it.coinKey to it.note } }
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    /** Ultime note lette, vuote se Room non ha ancora risposto. */
    val notesNow: Map<String, String> get() = notes.replayCache.firstOrNull().orEmpty()

    /** Chiavi delle monete possedute in almeno una qualità. */
    val ownedKeys: Flow<Set<String>> = collectionItems.map { items -> items.map { it.coinKey }.toSet() }

    /** Ultimo catalogo già letto, o null se Room non ha ancora risposto: serve a calcolare uno stato iniziale senza attendere. */
    val coinsNow: List<Coin>? get() = coins.replayCache.firstOrNull()

    /** Stesso discorso per le voci di collezione. */
    val collectionNow: List<CollectionItem>? get() = collectionItems.replayCache.firstOrNull()

    /** Quante monete distinte sono possedute (per il messaggio di conferma del reset). */
    val ownedCount: Flow<Int> = ownedKeys.map { it.size }

    /**
     * Catalogo INTERO e collezione letti ora dal database, per l'export CSV: anche i microstati nascosti dalle
     * Impostazioni, perché le loro voci restano della collezione e il file le deve nominare.
     */
    suspend fun exportSnapshot(): Pair<List<Coin>, List<CollectionItem>> =
        dao.observeAll().first().inCatalogOrder() to collectionDao.getAll()

    /** Le note lette ora dal database, per l'export CSV. */
    suspend fun exportNotes(): Map<String, String> = collectionDao.getAllNotes().associate { it.coinKey to it.note }

    /** Svuota la collezione dell'utente, note comprese; il catalogo `coins` non viene toccato. */
    suspend fun resetCollection() = collectionDao.deleteAll()

    /**
     * Salva in blocco le finiture possedute di una moneta ([entries]: (zecca, qualità) -> prezzo e data di
     * acquisto di QUELLA finitura di QUELLA zecca, ciascuno facoltativo); quelle non presenti vengono rimosse.
     * Conserva la data di aggiunta delle voci già esistenti.
     *
     * [editableMints]: le zecche che il pannello può cambiare (`null` = tutte); le voci delle altre restano
     * com'erano. Vedi [planCommemorativeSave] per il perché: un pannello che vede solo "No mint" non deve
     * cancellare le voci con zecca.
     *
     * [note]: la nota della moneta; `null` = resta com'è (senza Pro), vuota = si toglie.
     */
    suspend fun saveCollection(
        coin: Coin,
        entries: Map<MintFinish, FinishEntry>,
        editableMints: Set<String>? = null,
        note: String? = null,
    ) {
        onHandSave()
        val key = coin.stableKey
        collectionDao.replaceForCoin(
            key,
            planCommemorativeSave(
                existing = collectionDao.itemsFor(key),
                entries = entries,
                editableMints = editableMints,
                coinKey = key,
                anno = coin.anno,
                paese = coin.paese,
                tema = coin.tema,
                now = System.currentTimeMillis(),
            ),
            note?.let(::cleanNote),
        )
    }

    /**
     * Tocco con Quick add su una commemorativa ([QuickTap], deciso da [quickTapFor] su [items], le voci della
     * moneta): aggiunge "No finish" senza prezzo né data, o la toglie. [QuickTap.CONFIRM_REMOVE] non fa niente: lo
     * gestisce la schermata mostrando la conferma di rimozione.
     */
    suspend fun quickToggle(coin: Coin, items: List<CollectionItem>) {
        when (quickTapFor(items, hasNote = collectionDao.noteFor(coin.stableKey) != null)) {
            QuickTap.ADD -> saveCollection(
                coin,
                mapOf(MintFinish(NO_MINT, CoinQuality.NO_FINISH) to FinishEntry(priceCents = null, purchasedOn = null)),
            )
            QuickTap.REMOVE -> saveCollection(coin, emptyMap())
            QuickTap.CONFIRM_REMOVE -> Unit
        }
    }

    // Il seeding parte dalla schermata d'ingresso ma qualunque ViewModel può
    // chiamarlo: senza il mutex due chiamate concorrenti al primo avvio
    // vedrebbero entrambe un database da popolare e inserirebbero le monete
    // due volte.
    private val seedMutex = Mutex()
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Allinea il database a `assets/coins.json`: lo popola al primo avvio e lo
     * RIPOPOLA quando l'asset cambia (nuova versione dell'app con un dataset
     * aggiornato dalla pipeline). Prima si popolava solo a database vuoto,
     * quindi un telefono che aveva già seminato una versione precedente
     * continuava a mostrare per sempre i dati vecchi (visto con la frase
     * "Issue date" già rimossa dal dataset ma ancora in descrizione).
     *
     * Cambio rilevato con l'hash SHA-256 dell'asset, non con un numero di
     * versione da ricordarsi di incrementare a mano.
     *
     * NOTA per la futura collezione utente ("posseduta", qualità, prezzo):
     * gli id delle monete vengono rigenerati a ogni ripopolamento, quindi i
     * dati dell'utente NON vanno agganciati a `Coin.id` ma a una chiave
     * naturale stabile della moneta, in una tabella separata.
     */
    suspend fun ensureSeeded() = seedMutex.withLock {
        withContext(Dispatchers.IO) {
            val bytes = context.assets.open(ASSET_FILE_NAME).use { it.readBytes() }
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            // Hash dell'asset + versione dello schema dei dati letti: una migrazione che aggiunge una
            // colonna da riempire (v8: numistaId) non cambia coins.json, ma deve comunque ripopolare.
            val seedKey = "$hash:v$SEED_VERSION"
            if (prefs.getString(KEY_ASSET_HASH, null) == seedKey && dao.count() > 0) return@withContext

            val parsed = jsonFormat.decodeFromString<List<CoinJson>>(bytes.decodeToString())
            dao.replaceAll(parsed.map { it.toEntity() })
            prefs.edit().putString(KEY_ASSET_HASH, seedKey).apply()
        }
    }

    suspend fun getById(id: Long): Coin? = dao.getById(id)

    companion object {
        private const val ASSET_FILE_NAME = "coins.json"
        // internal: UserSettings legge se l'hash c'è già per riconoscere un'installazione esistente (Welcome).
        internal const val PREFS_NAME = "dataset"
        internal const val KEY_ASSET_HASH = "coins_asset_sha256"

        /** Da incrementare quando una migrazione aggiunge colonne di `coins` che il JSON già contiene. 2 = numistaId. */
        private const val SEED_VERSION = 2
        private val jsonFormat = Json { ignoreUnknownKeys = true }
    }
}
