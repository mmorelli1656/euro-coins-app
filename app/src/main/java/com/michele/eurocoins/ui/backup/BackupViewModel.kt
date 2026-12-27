package com.michele.eurocoins.ui.backup

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.R
import com.michele.eurocoins.data.backup.AutoBackup
import com.michele.eurocoins.data.backup.BackupContents
import com.michele.eurocoins.data.backup.BackupException
import com.michele.eurocoins.data.backup.EMPTY_COLLECTION_MESSAGE
import com.michele.eurocoins.data.backup.BackupService
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.data.backup.DriveAuthorization
import com.michele.eurocoins.data.backup.GoogleAccount
import com.michele.eurocoins.data.backup.GoogleAccountManager
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BackupAction { BACKUP, RESTORE_PREVIEW, RESTORE, RESTORE_PREVIOUS, INFO }

/** Richiesta di conferma prima di sovrascrivere un backup già presente: sua data (se leggibile) e monete locali che lo sostituirebbero. */
data class OverwritePrompt(val date: String?, val coins: Int)

/**
 * Dialog di conferma del ripristino: l'ultimo backup su Drive (data e contenuto) e, se esiste, la versione precedente
 * (la copia di almeno un giorno prima, rete di sicurezza contro un backup sovrascritto da una collezione sbagliata).
 * Date già formattate per la UI.
 */
data class RestorePrompt(
    val latestDate: String?,
    val latest: BackupContents,
    val previousDate: String?,
    val previous: BackupContents?,
)

data class BackupUiState(
    val configured: Boolean,
    val account: GoogleAccount? = null,
    val busy: Boolean = false,
    /** Ultimo esito da mostrare all'utente (successo o errore). */
    val message: String? = null,
    /** [message] è un errore (rosso, con icona) e non un esito. Prima si capiva dalle prime parole inglesi del testo. */
    val messageIsError: Boolean = false,
    val lastBackup: String? = null,
    /** Collezione locale rispetto all'ultimo backup di questo telefono, calcolata in locale (vedi [BackupStatus]). */
    val localStatus: BackupStatus = BackupStatus.Unknown,
    /** true se non c'è nessuna moneta in collezione: non c'è niente da salvare e la card lo dice invece di invitare al backup. */
    val localEmpty: Boolean = false,
    /** Data dell'ultimo backup noto a questo telefono (formattata), anche se Drive non è stato interrogato. */
    val lastBackupLocal: String? = null,
    /** Interruttore del salvataggio automatico. */
    val autoBackup: Boolean = false,
    /** true se questo telefono ha già fatto un backup: senza, il salvataggio automatico non parte (vedi `AutoBackup`). */
    val hasSnapshot: Boolean = false,
    /** Ultimo errore del salvataggio automatico, solo se più recente dell'ultimo backup riuscito. */
    val autoError: String? = null,
    /** true quando Drive è stato davvero interrogato: senza, `lastBackup` null vuol dire "non so", non "nessun backup". */
    val backupChecked: Boolean = false,
    /** Non null = la UI deve chiedere conferma prima di sovrascrivere il backup esistente. */
    val overwritePrompt: OverwritePrompt? = null,
    /** Non null = la UI deve chiedere conferma prima di sostituire la collezione locale, dicendo cosa si ripristina. */
    val restorePrompt: RestorePrompt? = null,
    /** Schermata di consenso Drive da lanciare (one-shot: la UI la consuma con [BackupViewModel.consentLaunched]). */
    val consent: IntentSender? = null,
)

class BackupViewModel(
    private val service: BackupService,
    private val accounts: GoogleAccountManager,
    private val autoBackup: AutoBackup,
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState(configured = accounts.isConfigured, account = accounts.currentAccount()))
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    init {
        // Stato e interruttore del salvataggio automatico seguono la collezione e l'ultimo backup, senza chiamare Drive.
        viewModelScope.launch {
            combine(
                service.observeStatus(),
                service.observeIsEmpty(),
                service.snapshots.snapshot,
                autoBackup.enabled,
                autoBackup.error,
            ) { status, empty, snapshot, auto, error ->
                _state.update {
                    it.copy(
                        localStatus = status,
                        localEmpty = empty,
                        lastBackupLocal = formatEpoch(snapshot?.exportedAt),
                        hasSnapshot = snapshot != null,
                        autoBackup = auto,
                        autoError = error?.takeIf { e -> e.at > (snapshot?.exportedAt ?: 0L) }?.message,
                    )
                }
            }.collect { }
        }
    }

    fun setAutoBackup(value: Boolean) = autoBackup.setEnabled(value)

    /** Azione in attesa del consenso Drive, da riprendere quando l'utente risponde. */
    private var pendingAction: BackupAction? = null

    fun signIn(activity: Activity) = launchBusy {
        val account = accounts.signIn(activity) ?: return@launchBusy
        _state.update { it.copy(account = account, message = null) }
        runAction(BackupAction.INFO, activity)
    }

    fun signOut(activity: Activity) = launchBusy {
        accounts.signOut(activity)
        // L'ultimo backup noto era di quell'account: con un altro non direbbe niente di vero.
        service.forgetSnapshot()
        _state.update { it.copy(account = null, lastBackup = null, backupChecked = false, message = str(R.string.signed_out), messageIsError = false) }
    }

    /** Silenziosa per INFO: se il consenso Drive non è ancora stato dato non lo chiede solo per mostrare una data. */
    fun refreshInfo(activity: Activity) {
        if (_state.value.account != null) launchBusy { runAction(BackupAction.INFO, activity) }
    }

    fun backup(activity: Activity) = launchBusy { runAction(BackupAction.BACKUP, activity) }

    /** Tocco su "Restore": scarica i due backup per contarne il contenuto e apre il dialog di conferma. */
    fun requestRestore(activity: Activity) = launchBusy { runAction(BackupAction.RESTORE_PREVIEW, activity) }

    fun dismissRestore() = _state.update { it.copy(restorePrompt = null) }

    /** Confermato il dialog: sostituisce la collezione con l'ultimo backup. */
    fun restore(activity: Activity) = launchBusy {
        _state.update { it.copy(restorePrompt = null) }
        runAction(BackupAction.RESTORE, activity)
    }

    /** Confermato il dialog: ripristina la versione precedente del backup (la copia di almeno un giorno prima). */
    fun restorePrevious(activity: Activity) = launchBusy {
        _state.update { it.copy(restorePrompt = null) }
        runAction(BackupAction.RESTORE_PREVIOUS, activity)
    }

    /** L'utente ha confermato il dialog di sovrascrittura: rifà il backup saltando il controllo. */
    fun confirmOverwrite(activity: Activity) = launchBusy {
        _state.update { it.copy(overwritePrompt = null) }
        runAction(BackupAction.BACKUP, activity, confirmed = true)
    }

    fun dismissOverwrite() = _state.update { it.copy(overwritePrompt = null) }

    fun consentLaunched() = _state.update { it.copy(consent = null) }

    /** Chiamata con l'esito della schermata di consenso; [data] null = utente ha rifiutato. */
    fun onConsentResult(activity: Activity, data: Intent?) {
        val action = pendingAction ?: return
        pendingAction = null
        launchBusy {
            val token = accounts.tokenFromConsent(activity, data)
            execute(action, token)
        }
    }

    private suspend fun runAction(action: BackupAction, activity: Activity, confirmed: Boolean = false) {
        when (val auth = accounts.authorizeDrive(activity)) {
            is DriveAuthorization.Granted -> execute(action, auth.accessToken, confirmed)
            is DriveAuthorization.NeedsConsent -> {
                if (action == BackupAction.INFO) return
                pendingAction = action
                _state.update { it.copy(consent = auth.intentSender) }
            }
        }
    }

    private suspend fun execute(action: BackupAction, token: String, confirmed: Boolean = false) {
        when (action) {
            BackupAction.BACKUP -> {
                // Prima di tutto: con la collezione vuota non c'è niente da salvare, e il dialog di
                // sovrascrittura chiederebbe conferma per cancellare un backup buono con un backup vuoto.
                if (service.isLocalEmpty()) throw BackupException(EMPTY_COLLECTION_MESSAGE)
                // Un backup già presente si sovrascrive solo dopo conferma: su un telefono nuovo la
                // collezione locale è vuota e cancellerebbe quella salvata. Il controllo sta qui, non
                // nella UI, perché solo qui c'è il token (e il consenso Drive potrebbe non esserci ancora).
                if (!confirmed) {
                    val existing = service.lastBackupTime(token)
                    if (existing != null) {
                        _state.update {
                            it.copy(
                                lastBackup = formatTime(existing),
                                backupChecked = true,
                                overwritePrompt = OverwritePrompt(formatTime(existing), service.localCoinCount()),
                            )
                        }
                        return
                    }
                }
                val count = service.backup(token)
                _state.update {
                    it.copy(message = plural(R.plurals.backup_done, count), lastBackup = formatTime(service.lastBackupTime(token)), backupChecked = true)
                }
            }
            BackupAction.RESTORE_PREVIEW -> {
                val preview = service.restorePreview(token)
                _state.update {
                    it.copy(
                        lastBackup = formatTime(preview.latest.modifiedTime),
                        backupChecked = true,
                        restorePrompt = RestorePrompt(
                            latestDate = formatTime(preview.latest.modifiedTime),
                            latest = preview.latest.contents,
                            previousDate = formatTime(preview.previous?.modifiedTime),
                            previous = preview.previous?.contents,
                        ),
                    )
                }
            }
            BackupAction.RESTORE -> {
                val count = service.restore(token)
                autoBackup.clearError()
                _state.update { it.copy(message = plural(R.plurals.restore_done, count)) }
            }
            BackupAction.RESTORE_PREVIOUS -> {
                val count = service.restore(token, usePrevious = true)
                _state.update { it.copy(message = plural(R.plurals.restore_previous_done, count)) }
            }
            BackupAction.INFO -> {
                val info = service.backupInfo(token)
                _state.update { it.copy(lastBackup = formatTime(info.latest), backupChecked = true) }
            }
        }
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, messageIsError = false) }
            try {
                block()
            } catch (e: BackupException) {
                _state.update { it.copy(message = e.message, messageIsError = e.message != EMPTY_COLLECTION_MESSAGE) }
            } catch (e: Exception) {
                // Eccezioni non previste (rete assente nel login, ecc.): mai il testo tecnico all'utente.
                val offline = generateSequence<Throwable>(e) { it.cause }.any { it is java.io.IOException }
                _state.update {
                    it.copy(message = if (offline) str(R.string.error_network) else str(R.string.error_generic_retry), messageIsError = true)
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun formatEpoch(millis: Long?): String? = millis?.let { formatTime(Instant.ofEpochMilli(it).toString()) }

    private fun formatTime(iso: String?): String? = iso?.let {
        runCatching {
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Texts.locale)
                .withZone(ZoneId.systemDefault())
                .format(Instant.parse(it))
        }.getOrNull()
    }
}
