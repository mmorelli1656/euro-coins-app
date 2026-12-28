package com.michele.eurocoins.ui.detail

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class HeroPhotoSizeTest {
    @Test
    fun `con abbastanza spazio la foto resta intera`() {
        assertEquals(319.dp, heroPhotoSize(full = 319.dp, viewport = 700.dp, others = 160.dp))
        assertEquals(319.dp, heroPhotoSize(full = 319.dp, viewport = 479.dp, others = 160.dp))
    }

    @Test
    fun `si stringe solo di quanto serve al pulsante`() {
        assertEquals(290.dp, heroPhotoSize(full = 304.dp, viewport = 530.dp, others = 240.dp))
        assertEquals(180.dp, heroPhotoSize(full = 304.dp, viewport = 420.dp, others = 240.dp))
    }

    @Test
    fun `se nemmeno il minimo basta resta intera e si scorre`() {
        assertEquals(304.dp, heroPhotoSize(full = 304.dp, viewport = 419.dp, others = 240.dp))
        assertEquals(304.dp, heroPhotoSize(full = 304.dp, viewport = 200.dp, others = 240.dp))
    }
}
