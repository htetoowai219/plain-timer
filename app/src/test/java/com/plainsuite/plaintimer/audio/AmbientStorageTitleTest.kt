package com.plainsuite.plaintimer.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class AmbientStorageTitleTest {

    @Test
    fun `deriveDefaultTitle strips extension and cleans separators`() {
        assertEquals("soft forest rain", AmbientStorage.deriveDefaultTitle("soft_forest_rain.ogg"))
        assertEquals("midnight fireplace", AmbientStorage.deriveDefaultTitle("midnight-fireplace.mp3"))
        assertEquals("Cafe Loop 2", AmbientStorage.deriveDefaultTitle("Cafe__Loop--2.wav"))
        assertEquals("Custom Sound", AmbientStorage.deriveDefaultTitle(".ogg"))
        assertEquals("ocean", AmbientStorage.deriveDefaultTitle("ocean"))
    }
}
