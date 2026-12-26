package com.michele.eurocoins.ui.backup

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.DialogTitle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.data.backup.GoogleAccount
import com.michele.eurocoins.ui.components.coinsText
import com.michele.eurocoins.ui.settings.SwitchRow

/**
 * Sezione "Account and backup" della schermata Impostazioni: senza accesso un invito a
 * collegare Google; con l'accesso email + "Sign out", stato del backup in evidenza e i due
 * pulsanti d'azione (Back up now pieno, Restore a contorno: è quello che sovrascrive).
 */
@Composable
fun BackupSection(viewModel: BackupViewModel) {
    val state by viewModel.state.collectAsState()
    val activity = LocalContext.current as Activity
    // Restore serve solo se esiste un backup: disabilitato quando Drive è stato interrogato e non ne ha.
    // Se non è ancora stato interrogato (consenso Drive mancante, es. telefono nuovo) resta attivo:
    // la data null non significa "nessun backup".
    val hasBackup = state.lastBackup != null || !state.backupChecked

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onConsentResult(activity, result.data)
    }
    // La schermata di consenso Drive è un evento una tantum dello stato: si lancia e si consuma.
    LaunchedEffect(state.consent) {
        state.consent?.let {
            consentLauncher.launch(IntentSenderRequest.Builder(it).build())
            viewModel.consentLaunched()
        }
    }
    LaunchedEffect(state.account) { viewModel.refreshInfo(activity) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val account = state.account
        when {
            !state.configured -> NotConfiguredCard()
            account == null -> SignedOutContent(busy = state.busy, onSignIn = { viewModel.signIn(activity) })
            else -> SettingsCard {
                AccountRow(account, signOutEnabled = !state.busy, onSignOut = { viewModel.signOut(activity) })
                StatusBox(
                    state = state,
                    checking = state.busy && !state.backupChecked && state.lastBackup == null && !state.hasSnapshot,
                )
                state.message?.let { InlineNotice(it, isError = state.messageIsError) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.backup(activity) },
                        enabled = !state.busy,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier.weight(2f),
                    ) { Text(str(R.string.backup_now)) }
                    OutlinedButton(
                        onClick = { viewModel.requestRestore(activity) },
                        enabled = !state.busy && hasBackup,
                        colors = ButtonDefaults.outlinedButtonColors(
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (!state.busy && hasBackup) MaterialTheme.colorScheme.outline
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) { Text(str(R.string.restore), maxLines = 1, softWrap = false) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SwitchRow(
                    title = str(R.string.backup_auto),
                    subtitle = if (state.hasSnapshot) str(R.string.backup_auto_on) else str(R.string.backup_auto_later),
                    checked = state.autoBackup,
                    onCheckedChange = viewModel::setAutoBackup,
                    padding = PaddingValues(0.dp),
                )
            }
        }
        // Con l'account l'esito sta dentro la card (InlineNotice); qui solo per gli stati senza card d'account.
        if (account == null) state.message?.let { InlineNotice(it, isError = state.messageIsError) }
    }

    state.overwritePrompt?.let { prompt ->
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = viewModel::dismissOverwrite,
            title = { DialogTitle(str(R.string.overwrite_question)) },
            text = {
                Text(
                    prompt.date?.let { str(R.string.overwrite_text_date, it, coinsText(prompt.coins)) }
                        ?: str(R.string.overwrite_text, coinsText(prompt.coins)),
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmOverwrite(activity) }) {
                    Text(str(R.string.overwrite), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissOverwrite) { Text(str(R.string.cancel)) } },
        )
    }

    state.restorePrompt?.let { prompt ->
        RestoreDialog(
            prompt = prompt,
            localStatus = state.localStatus,
            onReplace = { viewModel.restore(activity) },
            onUsePrevious = { viewModel.restorePrevious(activity) },
            onDismiss = viewModel::dismissRestore,
        )
    }
}

@Composable
private fun SignedOutContent(busy: Boolean, onSignIn: () -> Unit) {
    CenteredCard {
        Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
        Text(str(R.string.backup_title), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default), textAlign = TextAlign.Center)
        Text(
            text = str(R.string.backup_intro),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
    Button(onClick = onSignIn, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(str(R.string.sign_in_google)) }
    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
}

@Composable
private fun NotConfiguredCard() {
    CenteredCard {
        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(40.dp))
        Text(str(R.string.sign_in_missing), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default), textAlign = TextAlign.Center)
        Text(
            text = str(R.string.sign_in_missing_text),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

/** Avatar, email (una riga, con puntini se lunga) e "Sign out" compatto a destra: azione rara, non deve pesare. */
@Composable
private fun AccountRow(account: GoogleAccount, signOutEnabled: Boolean, onSignOut: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = (account.displayName ?: account.email).firstOrNull()?.uppercase().orEmpty(),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        // Con il font al 130% l'email (che identifica l'account, non si legge in lungo) arrivava a "jacko1656@gmai…" (anche al 115%: "jacko1656@gmail.c…"): resta a corpo normale, il resto della riga segue il font.
        val capped = LocalDensity.current.let { Density(it.density, fontScale = it.fontScale.coerceAtMost(1.0f)) }
        CompositionLocalProvider(LocalDensity provides capped) {
            Text(
                text = account.email,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        TextButton(
            onClick = onSignOut,
            enabled = signOutEnabled,
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) {
            Text(str(R.string.sign_out), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Stato del backup: icona, titolo, data; durante un'operazione mostra la barra di avanzamento.
 * Il titolo dice la verità che l'app conosce: "Up to date" e "N changes not backed up" solo se
 * questo telefono ha un ultimo backup con cui confrontarsi ([BackupStatus]); altrimenti si limita a
 * dire che esiste un backup su Drive e di quando.
 */
@Composable
private fun StatusBox(state: BackupUiState, checking: Boolean) {
    val colors = MaterialTheme.colorScheme
    val last = state.lastBackup ?: state.lastBackupLocal
    var icon = Icons.Filled.CloudDone
    var tint = colors.primary
    val title: String
    val subtitle: String
    if (state.localEmpty) {
        // Niente da salvare, qualunque sia lo stato (anche dopo un reset: "N modifiche non salvate" sarebbe
        // vero ma inutile, e "Back up now" rifiuta di caricare un backup vuoto sopra uno buono).
        if (last != null) {
            title = str(R.string.backup_status_empty)
            subtitle = str(R.string.backup_status_empty_text, last)
        } else {
            title = str(R.string.backup_status_nothing)
            subtitle = str(R.string.add_coins_first)
        }
    } else when (val status = state.localStatus) {
        BackupStatus.UpToDate -> {
            title = str(R.string.backup_status_ok)
            subtitle = str(R.string.backup_last, last ?: str(R.string.just_now))
        }
        is BackupStatus.Pending -> {
            title = plural(R.plurals.changes_not_saved, status.changes)
            val failed = state.autoError
            if (failed != null) {
                icon = Icons.Filled.CloudOff
                tint = colors.error
                subtitle = str(R.string.backup_auto_failed, failed)
            } else {
                icon = Icons.Filled.CloudUpload
                tint = colors.secondary
                subtitle = last?.let { str(R.string.backup_last, it) } ?: str(R.string.backup_tap_changes)
            }
        }
        BackupStatus.Unknown -> if (last != null) {
            title = str(R.string.backup_status_found)
            subtitle = str(R.string.backup_last, last)
        } else {
            icon = Icons.Filled.CloudOff
            tint = colors.secondary
            title = str(R.string.backup_status_none)
            subtitle = str(R.string.backup_tap_collection)
        }
    }
    if (checking) {
        // Controllo iniziale su Drive: messaggio neutro e piccolo indicatore, niente titolo "Not backed up yet" che poi cambia.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            Column {
                Text(str(R.string.backup_checking), style = MaterialTheme.typography.titleMedium)
                Text(str(R.string.backup_looking), style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.08f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

/** Avviso integrato nella card: errori in tinta d'errore con icona, esiti positivi neutri. */
@Composable
private fun InlineNotice(text: String, isError: Boolean) {
    val tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isError) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

/** Card con bordo sottile, nello stile "superficie + outline" del tema; contenuto allineato a sinistra. */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

/** Card centrata (inviti e avvisi della sezione, senza account). */
@Composable
private fun CenteredCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
