package com.michele.eurocoins.ui.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicensesTest {

    @Test
    fun theFileHasBothLicensesInFull() {
        val file = listOf("src/main/assets/licenses.txt", "app/src/main/assets/licenses.txt").map(::File).first { it.exists() }
        val paragraphs = licenseParagraphs(file.readText())
        assertEquals(listOf("# Apache License 2.0", "# SIL Open Font License 1.1"), paragraphs.filter { it.startsWith("# ") })
        assertTrue(paragraphs.any { it.contains("9. Accepting Warranty or Additional Liability") })
        assertTrue(paragraphs.any { it.contains("The Fraunces Project Authors") })
        assertTrue(paragraphs.any { it.startsWith("THE FONT SOFTWARE IS PROVIDED") })
    }

    @Test
    fun paragraphsAreSplitOnBlankLines() {
        assertEquals(listOf("a", "b c"), licenseParagraphs("a\r\n\r\nb c\r\n"))
    }
}
