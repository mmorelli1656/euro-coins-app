package com.michele.eurocoins.text

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ogni testo in tutte le lingue, con gli stessi segnaposto: un testo nuovo scritto solo in inglese non passa. */
class TextsTest {

    private val english = XmlTexts(Texts.ENGLISH)

    /** Le lingue dell'app: le cartelle `values-xx` che hanno uno `strings.xml`. */
    private val translations = File("src/main/res").listFiles().orEmpty()
        .filter { it.name.startsWith("values-") && File(it, "strings.xml").exists() }
        .map { XmlTexts(it.name.removePrefix("values-")) }

    private fun placeholders(text: String) = Regex("""%\d+\$[sd]""").findAll(text).map { it.value }.toSet()

    @Test
    fun italianIsThere() {
        assertEquals(listOf("it"), translations.map { it.language })
    }

    @Test
    fun everyTextExistsInEveryLanguage() {
        for (t in translations) {
            assertEquals(english.strings.keys, t.strings.keys)
            assertEquals(english.plurals.keys, t.plurals.keys)
            assertEquals(emptyList<String>(), t.strings.filterValues { it.isBlank() }.keys.toList())
            for ((name, forms) in t.plurals) assertTrue(name, forms.keys.containsAll(listOf("one", "other")))
        }
    }

    @Test
    fun everyTranslationHasTheSamePlaceholders() {
        for (t in translations) {
            for ((name, text) in english.strings) assertEquals(name, placeholders(text), placeholders(t.strings.getValue(name)))
            for ((name, forms) in english.plurals) {
                assertEquals(name, placeholders(forms.getValue("other")), placeholders(t.plurals.getValue(name).getValue("other")))
            }
        }
    }

    @Test
    fun theLanguageNameMatchesItsFolder() {
        assertEquals("en", english.strings["language"])
        for (t in translations) assertEquals(t.language, t.strings["language"])
    }

    @Test
    fun everyLanguageCanBeChosen() {
        // Una cartella `values-xx` nuova senza la sua voce nelle Impostazioni si potrebbe avere solo cambiando il telefono.
        assertEquals((translations.map { it.language } + "en").sorted(), AppLanguage.entries.map { it.code }.sorted())
        assertEquals(AppLanguage.ITALIAN, AppLanguage.fromCode("it"))
        assertNull(AppLanguage.fromCode(null))
        assertNull(AppLanguage.fromCode("xx"))
    }

    @Test
    fun everyLanguageHasItsWidgetPreviews() {
        // Immagini con le scritte dentro, da scripts/make-widget-previews.ps1: senza le sue, l'elenco dei widget è in inglese.
        for (t in translations) for (name in listOf("commemorative", "regular", "both")) {
            assertTrue(t.language, File("src/main/res/drawable-${t.language}/widget_preview_$name.xml").exists())
        }
    }

    @Test
    fun languagesAreCalledByTheirOwnName() {
        for (texts in translations + english) {
            assertEquals("Italiano", texts.strings["language_italian"])
            assertEquals("English", texts.strings["language_english"])
        }
    }

    @Test
    fun italianNeverSaysBought() {
        // Una moneta si trova, si riceve, si eredita. Si compra solo il Pro.
        val bought = Regex("""(?i)\bmonet\w* (comprat|acquistat)""")
        val it = translations.single()
        assertEquals(emptyList<String>(), it.strings.filterValues { bought.containsMatchIn(it) }.keys.toList())
    }

    @Test
    fun noInterfaceTextIsLeftInTheCode() {
        // Un composable con la frase scritta a mano resterebbe in inglese su un telefono italiano.
        val literal = Regex("""(?:Text\(|text = |contentDescription = |title = )"([^"$]*[A-Za-z]{3,}[^"$]*)"""")
        val allowed = setOf("Pro", "Euro Coins Pro")
        val found = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            literal.findAll(file.readText()).map { "${file.name}: ${it.groupValues[1]}" }
        }.filter { it.substringAfter(": ") !in allowed }.toList()
        assertEquals(emptyList<String>(), found)
    }
}
