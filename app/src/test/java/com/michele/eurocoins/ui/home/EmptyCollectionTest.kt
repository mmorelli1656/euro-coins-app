package com.michele.eurocoins.ui.home

import com.michele.eurocoins.data.Progress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quando la scheda della Home spiega le sue monete invece di contarle. */
class EmptyCollectionTest {

    @Test
    fun aCardWithoutCoinsExplainsItself() = assertTrue(Progress(owned = 0, total = 616).isEmptyCollection)

    @Test
    fun theFirstCoinBringsTheNumbersBack() = assertFalse(Progress(owned = 1, total = 616).isEmptyCollection)

    @Test
    fun nothingIsExplainedBeforeTheDataArrive() = assertFalse(Progress(owned = 0, total = 0).isEmptyCollection)
}
