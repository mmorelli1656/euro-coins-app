package com.michele.eurocoins.text

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.annotation.StringRes
import com.michele.eurocoins.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Le lingue che si possono scegliere nelle Impostazioni. Ognuna si chiama con il SUO nome qualunque sia quella dell'app: chi
 * finisce in una lingua che non legge deve ritrovare la propria. Niente "Sistema" (tolto il 2026-12-26): con due lingue è un
 * doppione di una delle due. Chi non sceglie segue il telefono (`null` in [LanguagePreference.choice]).
 */
enum class AppLanguage(val code: String, @param:StringRes private val labelRes: Int) {
    ITALIAN(Texts.ITALIAN, R.string.language_italian),
    ENGLISH(Texts.ENGLISH, R.string.language_english),
    ;

    val label: String get() = str(labelRes)

    companion object {
        /** null = valore assente o sconosciuto (mai scelta, lingua tolta): si segue il telefono. */
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }
    }
}

/**
 * La scelta, salvata in SharedPreferences (file `language`). Scartata la "lingua per app" di Android (`LocaleManager`):
 * c'è solo da Android 13, quindi servirebbe comunque questa strada per gli altri, e cambia `Locale.getDefault()`, da cui
 * dipendono separatore e decimali del CSV, che devono restare quelli del telefono (e del suo Excel).
 */
class LanguagePreference(private val context: Context) {
    private val _choice = MutableStateFlow(load(context))

    /** La lingua scelta, null finché l'app segue il telefono. Emette DOPO che [Texts] ha già la lingua nuova. */
    val choice: StateFlow<AppLanguage?> = _choice.asStateFlow()

    fun set(language: AppLanguage) {
        prefs(context).edit().putString(KEY_CODE, language.code).apply()
        Texts.install(AndroidTextSource(context, language.code))
        _choice.value = language
    }

    companion object {
        private const val PREFS_NAME = "language"
        private const val KEY_CODE = "code"

        private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun load(context: Context): AppLanguage? = AppLanguage.fromCode(prefs(context).getString(KEY_CODE, null))
    }
}

/**
 * Da chiamare in `attachBaseContext`: i nostri testi passano da [Texts], ma quelli di Material (calendario, descrizioni per
 * TalkBack) vengono dalle risorse dell'activity. Si forza SOLO la lingua: `fontScale = 0` vuol dire "non toccarla", e
 * tema, orientamento e misure restano del telefono.
 */
fun Activity.applyChosenLanguage(base: Context) {
    val code = LanguagePreference.load(base)?.code ?: return
    val override = Configuration().apply {
        fontScale = 0f
        setLocale(Locale.forLanguageTag(code))
    }
    (this as ContextThemeWrapper).applyOverrideConfiguration(override)
}
