package com.michele.eurocoins.text

import com.michele.eurocoins.R
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** I testi letti dagli stessi `strings.xml` dell'app: nei test JVM non c'è un Context, ma le frasi provate sono quelle vere. */
class XmlTexts(override val language: String) : TextSource {
    val strings: Map<String, String> by lazy {
        elements("string").associate { it.getAttribute("name") to unescape(it.textContent) }
    }

    /** Nome → quantità ("one", "other") → testo. */
    val plurals: Map<String, Map<String, String>> by lazy {
        elements("plurals").associate { plural ->
            val items = plural.getElementsByTagName("item")
            plural.getAttribute("name") to (0 until items.length).map { items.item(it) as Element }
                .associate { it.getAttribute("quantity") to unescape(it.textContent) }
        }
    }

    override fun string(id: Int): String = strings.getValue(STRING_NAMES.getValue(id))

    // Inglese e italiano hanno la stessa regola: singolare solo per 1.
    override fun plural(id: Int, count: Int): String =
        plurals.getValue(PLURAL_NAMES.getValue(id)).getValue(if (count == 1) "one" else "other")

    override fun english(id: Int): String = of(Texts.ENGLISH).string(id)

    private fun elements(tag: String): List<Element> {
        val folder = if (language == Texts.ENGLISH) "values" else "values-$language"
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$folder/strings.xml"))
        val nodes = root.documentElement.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    companion object {
        private val sources = ConcurrentHashMap<String, XmlTexts>()

        /** Una sola lettura per lingua: rileggere l'XML a ogni [english] prendeva due terzi del tempo di tutti i test. */
        fun of(language: String): XmlTexts = sources.getOrPut(language) { XmlTexts(language) }

        private val STRING_NAMES = namesOf(R.string::class.java)
        private val PLURAL_NAMES = namesOf(R.plurals::class.java)

        private fun namesOf(type: Class<*>): Map<Int, String> =
            type.fields.filter { it.type == Int::class.javaPrimitiveType }.associate { it.getInt(null) to it.name }

        /** Le sequenze che aapt interpreta: \n, \', \", \@, \?, \\ e \uXXXX. */
        private fun unescape(raw: String): String =
            Regex("""\\(u[0-9A-Fa-f]{4}|.)""").replace(raw) { match ->
                val code = match.groupValues[1]
                when {
                    code.length == 5 -> code.drop(1).toInt(16).toChar().toString()
                    code == "n" -> "\n"
                    else -> code
                }
            }
    }
}

/**
 * Base dei test su testi mostrati: in inglese, così le frasi attese sono quelle di sempre. È una classe base e non una
 * regola di JUnit perché i campi di un test si calcolano prima delle regole.
 */
abstract class WithTexts(language: String = Texts.ENGLISH) {
    init {
        Texts.install(XmlTexts.of(language))
    }
}
