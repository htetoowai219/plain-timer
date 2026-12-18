package com.plainsuite.plaintimer.sensor

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceDownDebouncerTest {

    @Test
    fun `classifier detects flat face down with proximity near`() {
        val raw = FaceDownClassifier.classify(
            accelX = 0.2f,
            accelY = -0.3f,
            accelZ = -9.7f,
            hasProximitySensor = true,
            isProximityNear = true,
        )
        assertEquals(RawOrientation.FaceDown, raw)
    }

    @Test
    fun `classifier detects flat face down even when proximity reports far`() {
        val raw = FaceDownClassifier.classify(
            accelX = 0.0f,
            accelY = 0.0f,
            accelZ = -9.8f,
            hasProximitySensor = true,
            isProximityNear = false,
        )
        assertEquals(RawOrientation.FaceDown, raw)
    }

    @Test
    fun `classifier returns tilted at horizontal tilt boundary without proximity near`() {
        val raw = FaceDownClassifier.classify(
            accelX = 3.5f,
            accelY = 0.0f,
            accelZ = -9.0f,
            hasProximitySensor = true,
            isProximityNear = false,
        )
        assertEquals(RawOrientation.Tilted, raw)
    }

    @Test
    fun `classifier uses proximity as optional assist for slight tilt`() {
        val raw = FaceDownClassifier.classify(
            accelX = 3.8f,
            accelY = 0.0f,
            accelZ = -7.6f,
            hasProximitySensor = true,
            isProximityNear = true,
        )
        assertEquals(RawOrientation.FaceDown, raw)
    }

    @Test
    fun `debouncer requires full default 1200ms before confirming face down`() {
        val debouncer = FaceDownDebouncer()

        assertEquals(FaceDownState.Unknown, debouncer.onSample(RawOrientation.FaceDown, 1000L))
        assertEquals(FaceDownState.Unknown, debouncer.onSample(RawOrientation.FaceDown, 2199L))
        assertEquals(FaceDownState.FaceDown, debouncer.onSample(RawOrientation.FaceDown, 2200L))
    }

    @Test
    fun `debouncer resets face down timer if orientation breaks before 1500ms`() {
        val debouncer = FaceDownDebouncer(faceDownDebounceMs = 1500L, faceUpGuardMs = 250L)

        assertEquals(FaceDownState.Unknown, debouncer.onSample(RawOrientation.FaceDown, 1000L))
        assertEquals(FaceDownState.FaceUp, debouncer.onSample(RawOrientation.FaceUp, 2000L))
        assertEquals(FaceDownState.FaceUp, debouncer.onSample(RawOrientation.FaceDown, 2100L))
        assertEquals(FaceDownState.FaceUp, debouncer.onSample(RawOrientation.FaceDown, 3599L))
        assertEquals(FaceDownState.FaceDown, debouncer.onSample(RawOrientation.FaceDown, 3600L))
    }

    @Test
    fun `debouncer transitions to face up after guard interval`() {
        val debouncer = FaceDownDebouncer(faceDownDebounceMs = 1500L, faceUpGuardMs = 250L)

        debouncer.onSample(RawOrientation.FaceDown, 0L)
        assertEquals(FaceDownState.FaceDown, debouncer.onSample(RawOrientation.FaceDown, 1500L))

        assertEquals(FaceDownState.FaceDown, debouncer.onSample(RawOrientation.FaceUp, 2000L))
        assertEquals(FaceDownState.FaceUp, debouncer.onSample(RawOrientation.FaceUp, 2250L))
    }
}
