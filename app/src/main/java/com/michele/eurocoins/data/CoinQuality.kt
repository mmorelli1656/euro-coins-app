package com.michele.eurocoins.data

import androidx.annotation.StringRes
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import kotlinx.serialization.Serializable

/**
 * Qualità in cui si può possedere una moneta. Una stessa moneta può essere
 * posseduta in più qualità insieme (una riga di collezione per qualità).
 *
 * `@Serializable`: serve a [RegularIssueMintage], letta dall'asset `regular_issues.json` (wire
 * format = nome della costante Kotlin, "STANDARD"/"BU"/"PROOF"). Non tocca il salvataggio Room di
 * `CollectionItem`/`RegularCollectionItem`, che usano il proprio `TypeConverter` a stringa.
 */
@Serializable
enum class CoinQuality(@param:StringRes private val labelRes: Int) {
    /**
     * "Finitura non indicata" (2026-12-19, mockup approvato): la voce che crea il tocco della Simple mode, dove
     * l'utente ha detto solo "ce l'ho". Fa il paio con [NO_YEAR] e [NO_MINT]. Prima il tocco salvava Standard, una
     * finitura che l'utente non aveva scelto (lo stesso errore della spunta Standard preselezionata, tolta dai
     * pannelli il 2026-10-13). Non è una finitura vera: niente prezzo né data, non conta in Standard/BU/Proof
     * (Shine, filtri "Owned quality", medaglie), non compare tra le colonne delle tirature. Prima costante, così
     * nei pannelli e nelle card viene prima delle finiture vere (come "No year" tra gli anni).
     */
    NO_FINISH(R.string.quality_no_finish),
    STANDARD(R.string.quality_standard),
    BU(R.string.quality_bu),
    PROOF(R.string.quality_proof),
    ;

    val label: String get() = str(labelRes)

    companion object {
        /** Le finiture vere, nell'ordine dei pannelli e delle tirature: tutte tranne [NO_FINISH]. */
        val FINISHES: List<CoinQuality> = listOf(STANDARD, BU, PROOF)
    }
}
