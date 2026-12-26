package com.michele.eurocoins.text

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Da dove vengono i testi: le risorse Android nell'app ([AndroidTextSource]), gli stessi XML letti a mano nei test. */
interface TextSource {
    /** Lingua dei testi, "en" o "it": non quella del telefono, che può non essere tra quelle dell'app. */
    val language: String
    fun string(@StringRes id: Int): String
    fun plural(@PluralsRes id: Int, count: Int): String

    /** Il testo inglese, qualunque sia la lingua: per la ricerca, che trova le parole di tutte e due. */
    fun english(@StringRes id: Int): String
}

/**
 * I testi dell'app nella lingua del telefono (italiano, altrimenti inglese) o in quella scelta nelle Impostazioni
 * ([AppLanguage]). Si leggono con [str] e [plural] da
 * QUALUNQUE punto: composable, ViewModel, `data/`, widget. Scartato `stringResource` nei composable più un `Context`
 * passato ovunque altrove: metà dei testi nasce in funzioni pure di `data/` (medaglie, statistiche, CSV, messaggi
 * del backup) e ci sarebbero stati due modi di scrivere la stessa cosa.
 *
 * Il cambio di lingua (del telefono o dalle Impostazioni) ricrea l'activity, quindi ogni composable si rilegge da capo; ciò che vive più a
 * lungo (ViewModel, widget) segue [language].
 *
 * Testo nuovo: una riga in `values/strings.xml` e una in `values-it/strings.xml`, mai nel codice. `TextsTest` fallisce
 * se ne manca una o se i segnaposto non coincidono.
 */
object Texts {
    @Volatile
    private var source: TextSource? = null

    private val _language = MutableStateFlow(ENGLISH)

    /** La lingua di oggi: cambia se l'utente cambia quella del telefono o dell'app. */
    val language: StateFlow<String> = _language.asStateFlow()

    /**
     * Per date, numeri e plurali: la lingua dei TESTI, non quella del telefono. Un telefono francese vede tutto in
     * inglese, date comprese.
     */
    val locale: Locale get() = if (_language.value == ITALIAN) Locale.ITALY else Locale.ENGLISH

    val isItalian: Boolean get() = _language.value == ITALIAN

    fun install(newSource: TextSource) {
        source = newSource
        _language.value = newSource.language
    }

    fun english(@StringRes id: Int): String = current().english(id)

    internal fun current(): TextSource = checkNotNull(source) { "Texts.install non chiamato" }

    const val ENGLISH = "en"
    const val ITALIAN = "it"
}

/** Il testo [id]; con [args] riempie i segnaposto (`%1$s`). Senza argomenti un "%" nel testo resta com'è. */
fun str(@StringRes id: Int, vararg args: Any): String {
    val text = Texts.current().string(id)
    return if (args.isEmpty()) text else String.format(Texts.locale, text, *args)
}

/** Il testo [id] al singolare o al plurale secondo [count]; senza [args] il segnaposto è [count] stesso. */
fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String {
    val text = Texts.current().plural(id, count)
    return if (args.isEmpty()) String.format(Texts.locale, text, count) else String.format(Texts.locale, text, *args)
}
