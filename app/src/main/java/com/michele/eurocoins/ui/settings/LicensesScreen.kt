package com.michele.eurocoins.ui.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.appBarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Le licenze delle librerie e del font usati dall'app (2026-12-27): vanno distribuite insieme al codice. Il testo sta in
 * `assets/licenses.txt`, in inglese in ogni lingua perché è quello legale. Una libreria nuova va aggiunta lì.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val paragraphs by produceState(emptyList<String>()) {
        value = withContext(Dispatchers.IO) {
            licenseParagraphs(context.assets.open("licenses.txt").bufferedReader().use { it.readText() })
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.licenses)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        ) {
            items(paragraphs) { text ->
                if (text.startsWith(TITLE_MARK)) {
                    Text(
                        text = text.removePrefix(TITLE_MARK),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Default),
                        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp).semantics { heading() },
                    )
                } else {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

private const val TITLE_MARK = "# "

/** I paragrafi del file, separati da una riga vuota; quelli che cominciano con "# " sono titoli. */
internal fun licenseParagraphs(text: String): List<String> = text.replace("\r\n", "\n").split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
