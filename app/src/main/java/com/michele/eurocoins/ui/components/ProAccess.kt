package com.michele.eurocoins.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.MintLetters
import com.michele.eurocoins.text.str

/**
 * Se l'utente ha il Pro e cosa fare se non ce l'ha. Fornito da `MainActivity`: le schermate non sanno niente di Play
 * Billing, chiedono solo "è Pro?" e, per l'invito, [onGoPro] apre sopra di loro il pannello del Pro ([ProSheet]), l'unico
 * punto che avvia l'acquisto.
 */
@Immutable
class ProAccess(val isPro: Boolean, val onGoPro: () -> Unit)

val LocalProAccess = compositionLocalOf { ProAccess(isPro = false, onGoPro = {}) }

/** Tirature per lettera di zecca, fornite da `MainActivity` (asset opzionale: vuoto = nessuna schermata ha lettere). */
val LocalMintLetters = staticCompositionLocalOf { MintLetters.EMPTY }

/**
 * "German mints" acceso (Impostazioni, sezione Collection, acceso di default): la riga Mint nei pannelli, i cerchi
 * A D F G J, "View by mint" e la tabella a zecche affiancate. Spento, nasconde la FUNZIONE (anche gli inviti al Pro),
 * mai i dati: le voci con zecca restano salvate, si salvano intatte e nella card COLLECTION si leggono con la
 * loro lettera. Fornito da `MainActivity`.
 */
val LocalShowMints = compositionLocalOf { true }

/**
 * Invito al Pro per il dettaglio per zecca (2026-10-11, mockup approvato): dice cosa si ottiene in una frase,
 * "Not now" a sinistra e "Go Pro" pieno a pillola, che apre [ProSheet].
 */
@Composable
fun MintLettersProPrompt(onDismiss: () -> Unit, onGoPro: () -> Unit) {
    ProFeaturePrompt(
        title = str(R.string.pro_mintage_title),
        text = str(R.string.pro_mintage_text),
        onDismiss = onDismiss,
        onGoPro = onGoPro,
    )
}

/** Invito al Pro per registrare la zecca (A, D, F, G, J) di una moneta nella collezione. */
@Composable
fun MintRecordProPrompt(onDismiss: () -> Unit, onGoPro: () -> Unit) {
    ProFeaturePrompt(
        title = str(R.string.pro_mint_title),
        text = str(R.string.pro_mint_text),
        onDismiss = onDismiss,
        onGoPro = onGoPro,
    )
}

/** Invito al Pro per l'export CSV della collezione (Impostazioni, sezione Collection). */
@Composable
fun CsvExportProPrompt(onDismiss: () -> Unit, onGoPro: () -> Unit) {
    ProFeaturePrompt(
        title = str(R.string.pro_csv_title),
        text = str(R.string.pro_csv_text),
        onDismiss = onDismiss,
        onGoPro = onGoPro,
    )
}

/** Invito al Pro per le copie e le note, dalla riga in fondo al pannello della collezione. */
@Composable
fun CopiesAndNotesProPrompt(onDismiss: () -> Unit, onGoPro: () -> Unit) {
    ProFeaturePrompt(
        title = str(R.string.pro_copies_title),
        text = str(R.string.pro_copies_text),
        onDismiss = onDismiss,
        onGoPro = onGoPro,
    )
}

@Composable
private fun ProFeaturePrompt(title: String, text: String, onDismiss: () -> Unit, onGoPro: () -> Unit) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { DialogTitle(title) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onGoPro()
                },
                shape = RoundedCornerShape(50),
            ) { Text(str(R.string.go_pro)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.not_now)) } },
    )
}

/**
 * Riga menta toccabile che dice che una vista è del Pro (lucchetto, testo, freccia): sta dove il Pro vedrebbe
 * qualcosa in più, solo se quel dato esiste. Lilla perché è un controllo azionabile, non un'avvertenza.
 */
@Composable
fun ProLockedRow(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

/** Pillola menta "Pro" con il lucchetto, al posto della freccia o dell'interruttore di una riga che senza Pro è bloccata. */
@Composable
fun ProPill() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.secondaryContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.onSecondaryContainer)
        Text("Pro", style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer)
    }
}
