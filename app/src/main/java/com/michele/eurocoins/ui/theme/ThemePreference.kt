package com.michele.eurocoins.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tema scelto dall'utente: [SYSTEM] segue il telefono, gli altri due lo forzano. */
enum class ThemeMode(@param:StringRes private val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark),
    ;

    val label: String get() = str(labelRes)
}

/**
 * Scelta del tema, salvata in SharedPreferences (file `theme`). Lo stato è un
 * [StateFlow] così `MainActivity` ridisegna l'app appena l'utente cambia
 * opzione, senza riavviare l'activity.
 */
class ThemePreference(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(load())

    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun set(mode: ThemeMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _mode.value = mode
        tellSystem()
    }

    /**
     * Da Android 12 il telefono disegna da solo la schermata di avvio, prima dell'app: gli si dice il tema scelto qui, o con
     * "Dark" su un telefono chiaro ogni apertura cominciava con un lampo bianco. Il sistema lo ricorda da un avvio all'altro.
     */
    fun tellSystem() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        appContext.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
            when (_mode.value) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO // per una singola app vuol dire "come il telefono"
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }

    // Valore sconosciuto o assente (prima installazione, enum rinominato): torna a "System".
    private fun load(): ThemeMode =
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_MODE, null).orEmpty()) }.getOrDefault(ThemeMode.SYSTEM)

    private companion object {
        const val PREFS_NAME = "theme"
        const val KEY_MODE = "mode"
    }
}
