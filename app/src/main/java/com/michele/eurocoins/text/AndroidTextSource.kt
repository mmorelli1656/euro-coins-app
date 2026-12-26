package com.michele.eurocoins.text

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.michele.eurocoins.R
import java.util.Locale

/**
 * I testi dalle risorse. La lingua la sceglie Android (la prima del telefono che l'app ha) e si legge da
 * `R.string.language`; poi si usa un Context fissato su QUELLA lingua, perché i plurali seguono le regole della lingua
 * del telefono e non quelle del testo: su un telefono polacco "2 coins" avrebbe preso la forma sbagliata.
 */
class AndroidTextSource(context: Context) : TextSource {
    override val language: String = context.getString(R.string.language)

    private val resources = resourcesIn(context, language)

    private val englishResources by lazy { resourcesIn(context, Texts.ENGLISH) }

    override fun string(id: Int): String = resources.getString(id)

    override fun plural(id: Int, count: Int): String = resources.getQuantityString(id, count)

    override fun english(id: Int): String = englishResources.getString(id)

    private fun resourcesIn(context: Context, language: String): Resources = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) },
    ).resources
}
