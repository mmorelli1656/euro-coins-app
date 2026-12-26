package com.michele.eurocoins.text

import com.michele.eurocoins.R
import com.michele.eurocoins.data.formatPurchaseDate
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** Numeri, prezzi, date e plurali con l'app in italiano. */
class ItalianTextsTest : WithTexts(Texts.ITALIAN) {

    @After
    fun backToEnglish() = Texts.install(XmlTexts(Texts.ENGLISH))

    @Test
    fun numbersPricesAndDatesAreItalian() {
        assertEquals("1.936,27", localDecimals("1,936.27"))
        assertEquals("12,50\u00A0€", formatEuro(1250))
        assertEquals("21°", ordinal(21))
        assertEquals("1 gen 1999", formatPurchaseDate(LocalDate.of(1999, 1, 1).toEpochDay()))
    }

    @Test
    fun theSameValuesInEnglish() {
        Texts.install(XmlTexts(Texts.ENGLISH))
        assertEquals("1,936.27", localDecimals("1,936.27"))
        assertEquals("€12.50", formatEuro(1250))
        assertEquals(listOf("1st", "2nd", "3rd", "11th", "12th", "13th", "21st"), listOf(1, 2, 3, 11, 12, 13, 21).map(::ordinal))
        assertEquals("1 Jan 1999", formatPurchaseDate(LocalDate.of(1999, 1, 1).toEpochDay()))
    }

    @Test
    fun aTextFollowsTheLanguage() {
        assertEquals("Germania", str(R.string.country_germany))
        assertEquals("Germany", Texts.english(R.string.country_germany))
        Texts.install(XmlTexts(Texts.ENGLISH))
        assertEquals("Germany", str(R.string.country_germany))
    }
}
