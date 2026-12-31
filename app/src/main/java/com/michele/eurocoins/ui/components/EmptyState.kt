package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.SearchSuggestion
import com.michele.eurocoins.text.str

/**
 * Nessuna card o riga corrisponde alla ricerca o al filtro: cosa non si è trovato e un consiglio, uguale in tutti e due i
 * cataloghi (prima ogni schermata aveva il suo, e le griglie di Commemorative con il solo filtro restavano bianche).
 * Con un filtro acceso il consiglio è cambiarlo, e un pulsante lo toglie senza aprire il pannello né toccare l'ordine
 * ([onClearFilters], `null` = nessun filtro); senza, [hint] dice cosa si può scrivere lì. Se una parola sembra scritta male, al
 * suo posto c'è "Forse cercavi" con quella giusta ([suggestion]) in una pillola: il tocco la cerca.
 */
@Composable
internal fun EmptyState(
    title: String,
    onClearFilters: (() -> Unit)?,
    hint: String,
    suggestion: SearchSuggestion? = null,
    onSuggestion: (String) -> Unit = {},
    action: (@Composable () -> Unit)? = null,
) {
    val instead = suggestion?.text?.takeIf { onClearFilters == null }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Default), textAlign = TextAlign.Center)
        Text(
            when {
                onClearFilters != null -> str(R.string.change_filters_hint)
                instead != null -> str(R.string.did_you_mean)
                else -> hint
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (instead != null) {
            val focusManager = LocalFocusManager.current
            val spoken = str(R.string.did_you_mean_text, instead)
            // La tastiera si chiude: sotto ci sono le monete trovate.
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    onSuggestion(instead)
                },
                modifier = Modifier.semantics { contentDescription = spoken },
            ) { Text(instead, textAlign = TextAlign.Center) }
        }
        action?.invoke()
        if (onClearFilters != null) {
            OutlinedButton(onClick = onClearFilters, modifier = Modifier.padding(top = 8.dp)) { Text(str(R.string.reset_filters)) }
        }
    }
}
