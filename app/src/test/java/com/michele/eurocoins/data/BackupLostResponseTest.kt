package com.michele.eurocoins.data

import android.content.SharedPreferences
import com.michele.eurocoins.data.backup.BackupException
import com.michele.eurocoins.data.backup.BackupFile
import com.michele.eurocoins.data.backup.BackupService
import com.michele.eurocoins.data.backup.BackupSnapshotStore
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.data.backup.DriveBackupClient
import com.michele.eurocoins.data.backup.DriveTransport
import com.michele.eurocoins.data.backup.needsBackupReminder
import com.michele.eurocoins.data.backup.shouldAutoBackup
import com.michele.eurocoins.text.WithTexts
import java.io.IOException
import java.lang.reflect.Proxy
import java.net.URLDecoder
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Il backup quando la rete cade a metà: Drive può aver ricevuto il file anche se l'app legge un errore (successo il
 * 2026-12-25: monete di prova arrivate su Drive, tolte dall'app, e l'app diceva "Up to date"). La regola: "Up to date" si
 * dice solo se è vero qualunque cosa sia arrivata a Drive.
 */
class BackupLostResponseTest : WithTexts() {

    @get:Rule
    val folder = TemporaryFolder()

    private val drive = FakeDrive()
    private val coins = FakeCollectionDao()
    private val regulars = FakeRegularDao()

    /** Un servizio nuovo sulla stessa cartella = l'app riaperta dopo che il processo è stato chiuso. */
    private fun openApp() =
        BackupService(coins, regulars, GoalStore(emptyPreferences()), DriveBackupClient(drive), BackupSnapshotStore(folder.root))

    private fun coin(key: String) =
        CollectionItem(coinKey = key, quality = CoinQuality.STANDARD, anno = 2010, paese = "Italia", tema = "T", addedAt = 1L)

    private fun regular(taglio: String) =
        RegularCollectionItem(seriesKey = "Italia|1", taglio = taglio, anno = 2010, quality = CoinQuality.STANDARD, paese = "Italia", addedAt = 1L)

    private suspend fun BackupService.backupFails() {
        try {
            backup(TOKEN)
        } catch (e: BackupException) {
            return
        }
        fail("Il backup doveva fallire")
    }

    /** La storia del 2026-12-25: "a" è salvata, "test" arriva su Drive senza risposta, poi si toglie dall'app. */
    private suspend fun BackupService.loseTheResponseThenUndo() {
        coins.items.value = listOf(coin("a"))
        backup(TOKEN)
        coins.items.value = listOf(coin("a"), coin("test"))
        drive.failure = Failure.AFTER_WRITE
        backupFails()
        drive.failure = null
        assertEquals("il file era arrivato", listOf("a", "test"), drive.savedCoins())
        coins.items.value = listOf(coin("a"))
    }

    @Test
    fun neverUpToDateWhenDriveHasSomethingElse() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        assertEquals(BackupStatus.Pending(1), app.currentStatus())
        assertEquals(BackupStatus.Pending(1), app.observeStatus().first())
    }

    @Test
    fun theDoubtSurvivesAClosedApp() = runBlocking {
        openApp().loseTheResponseThenUndo()
        assertEquals(BackupStatus.Pending(1), openApp().currentStatus())
    }

    @Test
    fun theAutomaticBackupTriesAgainAndSettlesIt() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        assertTrue(
            shouldAutoBackup(
                enabled = true, signedIn = true, localEmpty = app.isLocalEmpty(), status = app.currentStatus(),
                lastAttemptAt = 0L, now = System.currentTimeMillis(),
            ),
        )
        app.backup(TOKEN)
        assertEquals(listOf("a"), drive.savedCoins())
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
        assertEquals(BackupStatus.UpToDate, openApp().currentStatus())
    }

    @Test
    fun aSecondFailedAttemptDoesNotHideTheFirst() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        // Il nuovo tentativo ha lo stesso contenuto dell'ultimo backup riuscito, ma non arriva: su Drive c'è ancora "test".
        drive.failure = Failure.BEFORE_WRITE
        app.backupFails()
        assertEquals(listOf("a", "test"), drive.savedCoins())
        assertEquals(BackupStatus.Pending(1), app.currentStatus())
    }

    @Test
    fun aHarmlessFailedAttemptGivesWayToOneThatMatters() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        app.backup(TOKEN)
        // Rifatto a mano senza modifiche: qualunque cosa sia arrivata, Drive ha la stessa collezione.
        drive.failure = Failure.BEFORE_WRITE
        app.backupFails()
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
        // Il tentativo dopo invece porta una moneta in più, e arriva.
        coins.items.value = listOf(coin("a"), coin("test"))
        drive.failure = Failure.AFTER_WRITE
        app.backupFails()
        coins.items.value = listOf(coin("a"))
        assertEquals(BackupStatus.Pending(1), app.currentStatus())
    }

    @Test
    fun stillPendingWhenTheCoinStays() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        coins.items.value = listOf(coin("a"), coin("test"))
        assertEquals(BackupStatus.Pending(1), app.currentStatus())
    }

    @Test
    fun noFalseAlarmWhenNothingCouldLeaveThePhone() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        app.backup(TOKEN)
        coins.items.value = listOf(coin("a"), coin("b"))
        // Senza rete già la prima domanda a Drive fallisce: il file non è mai partito.
        drive.failure = Failure.OFFLINE
        app.backupFails()
        coins.items.value = listOf(coin("a"))
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
    }

    @Test
    fun noFalseAlarmWhenOnlyThePreviousCopyWasWritten() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        app.backup(TOKEN)
        coins.items.value = listOf(coin("a"), coin("b"))
        drive.failure = Failure.AFTER_PREVIOUS_WRITE
        app.backupFails()
        assertEquals(listOf("a"), drive.savedCoins())
        coins.items.value = listOf(coin("a"))
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
    }

    @Test
    fun aLostFirstBackupIsNotUpToDate() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        drive.failure = Failure.AFTER_WRITE
        app.backupFails()
        assertEquals(BackupStatus.Unknown, app.currentStatus())
    }

    @Test
    fun tryingAgainKeepsTheGoodPreviousCopy() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"), coin("b"))
        app.backup(TOKEN)
        drive.age(DriveBackupClient.FILE_NAME, Duration.ofDays(3))
        // La copia buona di tre giorni fa diventa la precedente, poi il file arriva senza risposta.
        coins.items.value = listOf(coin("test"))
        drive.failure = Failure.AFTER_WRITE
        app.backupFails()
        assertEquals(listOf("a", "b"), drive.savedCoins(DriveBackupClient.PREVIOUS_FILE_NAME))
        // Il nuovo tentativo sovrascrive il file incerto, non la precedente.
        drive.failure = null
        coins.items.value = listOf(coin("a"))
        app.backup(TOKEN)
        assertEquals(listOf("a"), drive.savedCoins())
        assertEquals(listOf("a", "b"), drive.savedCoins(DriveBackupClient.PREVIOUS_FILE_NAME))
    }

    @Test
    fun leavingTheScreenDuringTheUploadStillRecordsTheBackup() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        app.backup(TOKEN)
        coins.items.value = listOf(coin("a"), coin("test"))
        // Il ViewModel del backup muore con la schermata Impostazioni: "indietro" a upload in corso annulla la coroutine.
        val hold = Hold()
        drive.hold = hold
        val job = launch(Dispatchers.IO) { app.backup(TOKEN) }
        assertTrue(hold.reached.await(10, TimeUnit.SECONDS))
        job.cancel()
        hold.release.countDown()
        job.join()
        assertEquals(listOf("a", "test"), drive.savedCoins())
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
        coins.items.value = listOf(coin("a"))
        assertEquals(BackupStatus.Pending(1), app.currentStatus())
    }

    @Test
    fun restoringTheLatestSettlesTheDoubt() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        app.restore(TOKEN)
        assertEquals(listOf("a", "test"), coins.items.value.map { it.coinKey })
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
        assertEquals(BackupStatus.UpToDate, openApp().currentStatus())
    }

    @Test
    fun aRestoreCutShortIsNeitherUpToDateNorUploadedInSilence() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        regulars.items.value = listOf(regular("1 cent"))
        app.backup(TOKEN)
        // Un altro telefono ha salvato le stesse commemorative e un taglio in più.
        BackupService(coins, FakeRegularDao(regular("1 cent"), regular("2 euro")), GoalStore(emptyPreferences()), DriveBackupClient(drive), BackupSnapshotStore(folder.newFolder()))
            .backup(TOKEN)
        // Il ripristino si ferma dopo le commemorative: il telefono è come prima, Drive no.
        regulars.failOnReplace = true
        try {
            app.restore(TOKEN)
            fail("Il ripristino doveva fermarsi")
        } catch (e: IllegalStateException) {
            // atteso
        }
        assertEquals(BackupStatus.Unknown, app.currentStatus())
    }

    @Test
    fun signingOutForgetsTheDoubtToo() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        app.forgetSnapshot()
        assertEquals(BackupStatus.Unknown, app.currentStatus())
        assertEquals(BackupStatus.Unknown, openApp().currentStatus())
        // Resta solo il segno "un backup c'è stato", vuoto: non dice niente della collezione.
        assertEquals(listOf("backup_ever_saved"), folder.root.list().orEmpty().toList())
        assertEquals(0L, folder.root.resolve("backup_ever_saved").length())
    }

    @Test
    fun signingOutWaitsForARunningBackup() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        val hold = Hold()
        drive.hold = hold
        val backup = launch(Dispatchers.IO) { app.backup(TOKEN) }
        assertTrue(hold.reached.await(10, TimeUnit.SECONDS))
        // Undispatched: arriva fino all'attesa del backup prima di lasciar passare la risposta.
        val signOut = launch(start = CoroutineStart.UNDISPATCHED) { app.forgetSnapshot() }
        hold.release.countDown()
        backup.join()
        signOut.join()
        assertEquals(BackupStatus.Unknown, app.currentStatus())
    }

    // ---- Il backup automatico sovrascrive solo un backup di questo telefono (2026-12-27)

    /** Un secondo telefono con lo stesso account: la sua collezione, la stessa Drive. */
    private fun otherPhone(items: FakeCollectionDao) =
        BackupService(items, FakeRegularDao(), GoalStore(emptyPreferences()), DriveBackupClient(drive), BackupSnapshotStore(folder.newFolder()))

    private suspend fun BackupService.automaticBackupRefuses() {
        try {
            backup(TOKEN, onlyOverOwn = true)
        } catch (e: BackupException) {
            return
        }
        fail("Il backup automatico doveva fermarsi")
    }

    @Test
    fun theOldPhoneDoesNotOverwriteTheBackupOfTheNewOne() = runBlocking {
        val old = openApp()
        coins.items.value = listOf(coin("a"))
        old.backup(TOKEN)
        drive.age(DriveBackupClient.FILE_NAME, Duration.ofDays(2))
        val newCoins = FakeCollectionDao()
        val new = otherPhone(newCoins)
        new.restore(TOKEN)
        newCoins.items.value += (1..50).map { coin("n$it") }
        new.backup(TOKEN, onlyOverOwn = true)
        assertEquals("il ripristino rende suo il backup", 51, drive.savedCoins().size)
        // Sul vecchio si cambia una moneta: non tocca né il backup né la copia precedente.
        coins.items.value = listOf(coin("a"), coin("b"))
        val previous = drive.savedCoins(DriveBackupClient.PREVIOUS_FILE_NAME)
        old.automaticBackupRefuses()
        assertEquals(51, drive.savedCoins().size)
        assertEquals(previous, drive.savedCoins(DriveBackupClient.PREVIOUS_FILE_NAME))
        assertEquals("resta da salvare", BackupStatus.Pending(1), old.currentStatus())
        // A mano, dopo la conferma, l'utente può sempre; e da lì il backup è di nuovo suo.
        old.backup(TOKEN)
        assertEquals(listOf("a", "b"), drive.savedCoins())
        coins.items.value = listOf(coin("a"))
        old.backup(TOKEN, onlyOverOwn = true)
        assertEquals(listOf("a"), drive.savedCoins())
    }

    @Test
    fun aLostResponseIsNotMistakenForAnotherPhone() = runBlocking {
        val app = openApp()
        app.loseTheResponseThenUndo()
        app.backup(TOKEN, onlyOverOwn = true)
        assertEquals(listOf("a"), drive.savedCoins())
        // Due risposte perse di fila, con il secondo tentativo uguale all'ultimo riuscito: su Drive c'è il secondo.
        coins.items.value = listOf(coin("a"), coin("b"))
        drive.failure = Failure.AFTER_WRITE
        app.backupFails()
        coins.items.value = listOf(coin("a"))
        app.backupFails()
        drive.failure = null
        coins.items.value = listOf(coin("a"), coin("c"))
        openApp().backup(TOKEN, onlyOverOwn = true)
        assertEquals(listOf("a", "c"), drive.savedCoins())
    }

    @Test
    fun afterAResetTheAutomaticBackupWaitsForTheUser() = runBlocking {
        val app = openApp()
        coins.items.value = (1..300).map { coin("c$it") }
        app.backup(TOKEN)
        // Ciò che fa "Azzera la collezione", e poi la prima moneta nuova.
        app.forgetSnapshot()
        coins.items.value = listOf(coin("new"))
        assertFalse(
            shouldAutoBackup(
                enabled = true, signedIn = true, localEmpty = false, status = app.currentStatus(),
                lastAttemptAt = 0L, now = System.currentTimeMillis(),
            ),
        )
        // Anche se fosse già partito, si ferma davanti al file.
        app.automaticBackupRefuses()
        assertEquals(300, drive.savedCoins().size)
        app.restore(TOKEN)
        assertEquals(300, coins.items.value.size)
        assertEquals(BackupStatus.UpToDate, app.currentStatus())
    }

    @Test
    fun anUnreadableBackupIsNotOverwrittenInSilence() = runBlocking {
        val app = openApp()
        coins.items.value = listOf(coin("a"))
        app.backup(TOKEN)
        drive.replace(DriveBackupClient.FILE_NAME, """{"version":99}""")
        app.automaticBackupRefuses()
        assertEquals("""{"version":99}""", drive.content(DriveBackupClient.FILE_NAME))
    }

    // ---- Promemoria di backup nella Home (2026-12-27): a chi ha già un backup non si mostra

    private suspend fun BackupService.reminds() =
        needsBackupReminder(observeCoinCount().first(), snapshots.everSaved.value, dismissed = false, available = true)

    @Test
    fun theReminderStopsOnlyWhenTheBackupReallyWorks() = runBlocking {
        val app = openApp()
        coins.items.value = (1..15).map { coin("c$it") }
        regulars.items.value = listOf("1 cent", "2 cent", "5 cent", "10 cent").map(::regular)
        assertFalse(app.reminds())
        // La stessa moneta in un'altra finitura, o in un altro anno, non è una moneta in più.
        coins.items.value += coin("c1").copy(quality = CoinQuality.PROOF)
        regulars.items.value += regular("1 cent").copy(anno = 2011)
        assertFalse(app.reminds())
        regulars.items.value += regular("20 cent")
        assertTrue(app.reminds())
        // "Salva" e poi rete assente: le monete sono ancora solo qui.
        drive.failure = Failure.BEFORE_WRITE
        app.backupFails()
        assertTrue(app.reminds())
        assertTrue(openApp().reminds())
        drive.failure = null
        app.backup(TOKEN)
        assertFalse(app.reminds())
        assertFalse(openApp().reminds())
    }

    @Test
    fun signingOutDoesNotBringTheReminderBackButAResetDoes() = runBlocking {
        val app = openApp()
        coins.items.value = (1..20).map { coin("c$it") }
        app.backup(TOKEN)
        app.forgetSnapshot()
        assertFalse(app.reminds())
        assertFalse(openApp().reminds())
        app.forgetSnapshot(newCollection = true)
        coins.items.value = emptyList()
        assertFalse(app.reminds())
        coins.items.value = (1..20).map { coin("n$it") }
        assertTrue(app.reminds())
        assertTrue(openApp().reminds())
    }

    @Test
    fun noReminderAfterARestoreNotEvenOfThePreviousVersion() = runBlocking {
        coins.items.value = (1..20).map { coin("c$it") }
        val old = openApp()
        old.backup(TOKEN)
        drive.age(DriveBackupClient.FILE_NAME, Duration.ofDays(2))
        coins.items.value += coin("c21")
        old.backup(TOKEN)
        for (previous in listOf(false, true)) {
            val new = otherPhone(FakeCollectionDao())
            new.restore(TOKEN, usePrevious = previous)
            assertTrue(new.observeCoinCount().first() >= 20)
            assertFalse(new.reminds())
        }
    }

    /** Chi aveva già un backup prima che esistesse il promemoria: c'è l'istantanea, non il segno. */
    @Test
    fun whoAlreadyHadABackupBeforeTheUpdateNeverSeesTheReminder() = runBlocking {
        coins.items.value = (1..20).map { coin("c$it") }
        openApp().backup(TOKEN)
        assertTrue(folder.root.resolve("backup_ever_saved").delete())
        val updated = openApp()
        assertFalse(updated.reminds())
        updated.forgetSnapshot()
        assertFalse("nemmeno uscendo dall'account", openApp().reminds())
    }

    private companion object {
        const val TOKEN = "token"
    }
}

private enum class Failure {
    /** Nessuna chiamata passa. */
    OFFLINE,

    /** Le letture passano, le scritture non arrivano. */
    BEFORE_WRITE,

    /** Il backup attuale arriva, la risposta no. */
    AFTER_WRITE,

    /** Si ferma prima: la risposta che manca è quella della copia "precedente", il backup attuale non parte. */
    AFTER_PREVIOUS_WRITE,
}

/** Trattiene la risposta al backup attuale: [reached] = Drive ha il file, [release] = la risposta può arrivare. */
private class Hold {
    val reached = CountDownLatch(1)
    val release = CountDownLatch(1)
}

/** Drive in memoria, con le sole quattro chiamate che fa [DriveBackupClient]. */
private class FakeDrive : DriveTransport {
    private class Stored(val name: String, var content: String, var modified: Instant)

    private val files = linkedMapOf<String, Stored>()

    @Volatile var failure: Failure? = null

    @Volatile var hold: Hold? = null

    fun savedCoins(name: String = DriveBackupClient.FILE_NAME): List<String> =
        BackupFile.decode(files.values.single { it.name == name }.content).items.map { it.coinKey }

    fun content(name: String): String = files.values.single { it.name == name }.content

    fun replace(name: String, content: String) {
        files.values.single { it.name == name }.content = content
    }

    fun age(name: String, by: Duration) {
        files.values.single { it.name == name }.apply { modified = modified.minus(by) }
    }

    override fun call(method: String, url: String, token: String, body: ByteArray?, contentType: String?): ByteArray {
        if (failure == Failure.OFFLINE) lost()
        if (method == "GET") return read(url).toByteArray()
        if (failure == Failure.BEFORE_WRITE) lost()
        val written = write(method, url, body!!.decodeToString())
        hold?.takeIf { written.name == DriveBackupClient.FILE_NAME }?.let {
            it.reached.countDown()
            it.release.await(10, TimeUnit.SECONDS)
        }
        if (failure == Failure.AFTER_WRITE && written.name == DriveBackupClient.FILE_NAME) lost()
        if (failure == Failure.AFTER_PREVIOUS_WRITE && written.name == DriveBackupClient.PREVIOUS_FILE_NAME) lost()
        return ByteArray(0)
    }

    private fun lost(): Nothing = throw BackupException("Network unavailable. Please check your connection.", IOException("timeout"))

    private fun read(url: String): String {
        if ("alt=media" in url) return files.getValue(fileId(url)).content
        val name = URLDecoder.decode(url.substringAfter("&q=").substringBefore("&"), "UTF-8").substringAfter("name = '").substringBefore("'")
        val found = files.entries.filter { it.value.name == name }.sortedByDescending { it.value.modified }
        return found.joinToString(",", """{"files":[""", "]}") { """{"id":"${it.key}","modifiedTime":"${it.value.modified}"}""" }
    }

    private fun write(method: String, url: String, body: String): Stored {
        if (method == "PATCH") {
            return files.getValue(fileId(url)).apply {
                content = body
                modified = Instant.now()
            }
        }
        val (metadata, content) = body.split("\r\n\r\n").drop(1).map { it.substringBefore("\r\n--") }
        return Stored(metadata.substringAfter("\"name\":\"").substringBefore("\""), content, Instant.now()).also { files["id${files.size}"] = it }
    }

    private fun fileId(url: String) = url.substringAfter("/files/").substringBefore("?")
}

/** Preferenze sempre vuote: a questi test degli obiettivi serve solo che ci siano. */
private fun emptyPreferences(): SharedPreferences =
    Proxy.newProxyInstance(SharedPreferences::class.java.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
        if (method.name == "getString") args[1] else error("Non previsto: ${method.name}")
    } as SharedPreferences

private class FakeCollectionDao : CollectionDao() {
    val items = MutableStateFlow(emptyList<CollectionItem>())
    private val notes = MutableStateFlow(emptyList<CollectionNote>())

    override fun observeAll(): Flow<List<CollectionItem>> = items
    override suspend fun itemsFor(coinKey: String) = items.value.filter { it.coinKey == coinKey }
    override suspend fun getAll() = items.value
    override fun observeNotes(): Flow<List<CollectionNote>> = notes
    override suspend fun getAllNotes() = notes.value
    override suspend fun noteFor(coinKey: String) = notes.value.firstOrNull { it.coinKey == coinKey }
    override suspend fun deleteAllItems() { items.value = emptyList() }
    override suspend fun deleteAllNotes() { notes.value = emptyList() }
    override suspend fun deleteNoteFor(coinKey: String) { notes.value = notes.value.filter { it.coinKey != coinKey } }
    override suspend fun deleteOrphanNotes() { notes.value = notes.value.filter { note -> items.value.any { it.coinKey == note.coinKey } } }
    override suspend fun insertNotes(notes: List<CollectionNote>) { this.notes.value += notes }
    override suspend fun insertAll(items: List<CollectionItem>) { this.items.value += items }
    override suspend fun deleteForCoin(coinKey: String) { items.value = items.value.filter { it.coinKey != coinKey } }
}

private class FakeRegularDao(vararg initial: RegularCollectionItem) : RegularCollectionDao() {
    val items = MutableStateFlow(initial.toList())
    private val notes = MutableStateFlow(emptyList<RegularCollectionNote>())
    var failOnReplace = false

    override fun observeAll(): Flow<List<RegularCollectionItem>> = items
    override suspend fun itemsFor(seriesKey: String, taglio: String) = items.value.filter { it.seriesKey == seriesKey && it.taglio == taglio }
    override suspend fun getAll() = items.value
    override fun observeNotes(): Flow<List<RegularCollectionNote>> = notes
    override suspend fun getAllNotes() = notes.value

    // Room annulla la transazione: le voci restano quelle di prima.
    override suspend fun replaceAll(items: List<RegularCollectionItem>, notes: List<RegularCollectionNote>?) {
        check(!failOnReplace) { "interrotto" }
        super.replaceAll(items, notes)
    }

    override suspend fun deleteAllItems() { items.value = emptyList() }
    override suspend fun deleteAllNotes() { notes.value = emptyList() }
    override suspend fun deleteNote(seriesKey: String, taglio: String, anno: Int, variety: String) {
        notes.value = notes.value.filterNot { it.seriesKey == seriesKey && it.taglio == taglio && it.anno == anno && it.variety == variety }
    }
    override suspend fun deleteOrphanNotes() { notes.value = notes.value.filter { note -> items.value.any { it.hasNote(note) } } }
    override suspend fun insertNotes(notes: List<RegularCollectionNote>) { this.notes.value += notes }
    override suspend fun insertAll(items: List<RegularCollectionItem>) { this.items.value += items }
    override suspend fun deleteForDenomination(seriesKey: String, taglio: String) {
        items.value = items.value.filterNot { it.seriesKey == seriesKey && it.taglio == taglio }
    }
}
