package com.michele.eurocoins.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.greekEfsLetterFor
import com.michele.eurocoins.data.greekEfsLetterGroups
import com.michele.eurocoins.text.markedText
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.detail.SourceCredits
import com.michele.eurocoins.ui.detail.SourceItem

/**
 * La riga di aiuto che compare SOLO con la varietà EFS scelta (Grecia 2002), sotto i chip dell'anno: dice già la
 * lettera da cercare su QUESTO taglio ("Look for the letter S in a star · What's EFS?") e al tocco apre
 * [EfsInfoDialog]. Prima era una "i" accanto a "Year", visibile su ogni anno (2026-10-11, su segnalazione
 * dell'utente: serve solo dove c'entra l'EFS). **"What's EFS?" nel colore dei link** (variante C dopo mockup, scartati
 * "Learn more" in fondo, che mandava la riga a capo, e una pillola con freccia, che sul fondo dei chip sembra una
 * scelta d'anno): è la domanda a far capire che si tocca. L'icona è decorativa, il tocco è su tutta la riga (alta
 * almeno 40 dp).
 */
@Composable
fun EfsHint(taglio: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val letter = taglio?.let(::greekEfsLetterFor)?.letter
    HintRow(
        text = if (letter != null) markedText(str(R.string.efs_look_letter, letter)) else AnnotatedString(str(R.string.efs_look)),
        question = str(R.string.whats_efs),
        onClickLabel = str(R.string.what_is_efs_label),
        onClick = onClick,
        modifier = modifier,
    )
}

/** La riga di aiuto di un pannello: la "i", una frase e la domanda nel colore dei link, che apre la spiegazione. Vedi [EfsHint]. */
@Composable
internal fun HintRow(text: AnnotatedString, question: String, onClickLabel: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = buildAnnotatedString {
                append(text)
                // Il segnale che si tocca: la domanda nel colore dei link dell'app (verdigris), come "Edit collection" e
                // "Show more". Dice da sola che c'è una risposta, e "Minted abroad" sta nel dialog.
                append(" · ")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)) { append(question) }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** La foto da vicino in cima a una spiegazione: dice dov'è la lettera meglio di una frase. */
@Composable
internal fun ColumnScope.DialogPhoto(photo: CoinCropPhoto, contentDescription: String) {
    CoinCrop(photo, contentDescription, Modifier.size(120.dp).align(Alignment.CenterHorizontally))
}

/** I crediti della foto di una spiegazione, nello stesso formato dei dettagli: l'autore con il link alla pagina, poi la licenza. */
@Composable
internal fun DialogPhotoCredit(author: String, photo: CoinCropPhoto, license: String?) {
    SourceCredits(sources = listOf(SourceItem(str(R.string.photo), author, photo.page)), licenseLine = license)
}

/**
 * Cosa significa "EFS" e dove cercare la lettera su ogni taglio (2026-10-11, accorciato dopo il primo giro:
 * "troppo testo, deve capirsi più rapidamente"). Una frase con E, F, S in grassetto e la tabella raggruppata per
 * lettera (cinque tagli su otto portano la F), con la riga del taglio che si ha davanti ([taglio]) evidenziata:
 * la risposta a "quale lettera guardo" sta già nella riga [EfsHint], qui non si ripete. Non dice su quale stella
 * cade la lettera: il dato non c'è e non si inventa. In cima la stella con la "S" da vicino (2026-12-26).
 */
@Composable
fun EfsInfoDialog(taglio: String?, onDismiss: () -> Unit) {
    val own = taglio?.let(::greekEfsLetterFor)
    val bold = SpanStyle(fontWeight = FontWeight.Bold)
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { DialogTitle(str(R.string.efs_variety)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DialogPhoto(GREEK_STAR_PHOTO, contentDescription = str(R.string.efs_photo))
                Text(
                    markedText(str(R.string.efs_text)),
                )
                val shape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    greekEfsLetterGroups().forEach { group ->
                        val current = group == own
                        val weight = if (current) FontWeight.Medium else FontWeight.Normal
                        val color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = weight),
                                color = if (current) color else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = AnnotatedString.Builder().apply {
                                    pushStyle(bold)
                                    append(group.letter)
                                    pop()
                                    append(" · ${group.mint}")
                                }.toAnnotatedString(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = weight),
                                color = color,
                            )
                        }
                    }
                }
                DialogPhotoCredit(author = "Robin Boitard", photo = GREEK_STAR_PHOTO, license = str(R.string.efs_photo_license))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(str(R.string.got_it)) } },
    )
}

/**
 * La stella con la "S" della 2 € greca del 2002 (641×661): le foto BCE della Grecia non mostrano nessuna lettera. Foto di
 * Robin Boitard da Wikimedia Commons, CC BY-SA 4.0: autore, licenza e "ritagliata" devono restare scritti sotto.
 */
private val GREEK_STAR_PHOTO = CoinCropPhoto(
    url = "https://upload.wikimedia.org/wikipedia/commons/2/21/Pi%C3%A8ce_de_2_%E2%82%AC_grecque_2002_S.jpg",
    width = 641f, height = 661f, centerX = 320.3f, centerY = 599.6f, radius = 30.8f,
    page = "https://commons.wikimedia.org/wiki/File:Pi%C3%A8ce_de_2_%E2%82%AC_grecque_2002_S.jpg",
)
