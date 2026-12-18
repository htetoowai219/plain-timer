package com.plainsuite.plaintimer.sensor

import kotlin.math.abs

enum class FaceDownState {
    Unknown,
    FaceDown,
    FaceUp,
}

enum class RawOrientation {
    FaceDown,
    FaceUp,
    Tilted,
}

object FaceDownClassifier {
    // Gravity on flat face-down device gives Z around -9.8 m/s^2
    private const val FACE_DOWN_Z_THRESHOLD = -8.0f
    private const val HORIZONTAL_TILT_TOLERANCE = 3.5f
    private const val FACE_UP_Z_THRESHOLD = -3.5f
    private const val PROXIMITY_ASSIST_Z_THRESHOLD = -7.5f
    private const val PROXIMITY_ASSIST_TILT_TOLERANCE = 4.2f

    fun classify(
        accelX: Float,
        accelY: Float,
        accelZ: Float,
        hasProximitySensor: Boolean,
        isProximityNear: Boolean,
    ): RawOrientation {
        val isFlatFaceDown = accelZ <= FACE_DOWN_Z_THRESHOLD &&
            abs(accelX) < HORIZONTAL_TILT_TOLERANCE &&
            abs(accelY) < HORIZONTAL_TILT_TOLERANCE
        val isProximityAssistedFaceDown = hasProximitySensor && isProximityNear &&
            accelZ <= PROXIMITY_ASSIST_Z_THRESHOLD &&
            abs(accelX) < PROXIMITY_ASSIST_TILT_TOLERANCE &&
            abs(accelY) < PROXIMITY_ASSIST_TILT_TOLERANCE

        if (isFlatFaceDown || isProximityAssistedFaceDown) {
            return RawOrientation.FaceDown
        }

        return if (accelZ > FACE_UP_Z_THRESHOLD) RawOrientation.FaceUp else RawOrientation.Tilted
    }
}

/**
 * Pure Kotlin debouncer requiring [faceDownDebounceMs] of continuous face-down samples
 * before emitting [FaceDownState.FaceDown], and [faceUpGuardMs] before emitting [FaceDownState.FaceUp].
 */
class FaceDownDebouncer(
    private val faceDownDebounceMs: Long = DEFAULT_FACE_DOWN_DEBOUNCE_MS,
    private val faceUpGuardMs: Long = DEFAULT_FACE_UP_GUARD_MS,
) {
    var currentState: FaceDownState = FaceDownState.Unknown
        private set

    private var candidateOrientation: RawOrientation? = null
    private var candidateSinceMs: Long = 0L

    fun onSample(raw: RawOrientation, timestampMs: Long): FaceDownState {
        when (raw) {
            RawOrientation.FaceDown -> {
                if (currentState == FaceDownState.FaceDown) {
                    candidateOrientation = null
                    return currentState
                }
                if (candidateOrientation != RawOrientation.FaceDown) {
                    candidateOrientation = RawOrientation.FaceDown
                    candidateSinceMs = timestampMs
                } else if (timestampMs - candidateSinceMs >= faceDownDebounceMs) {
                    currentState = FaceDownState.FaceDown
                    candidateOrientation = null
                }
            }

            RawOrientation.FaceUp -> {
                if (currentState == FaceDownState.FaceUp) {
                    candidateOrientation = null
                    return currentState
                }
                if (currentState == FaceDownState.Unknown) {
                    currentState = FaceDownState.FaceUp
                    candidateOrientation = null
                    return currentState
                }
                if (candidateOrientation != RawOrientation.FaceUp) {
                    candidateOrientation = RawOrientation.FaceUp
                    candidateSinceMs = timestampMs
                } else if (timestampMs - candidateSinceMs >= faceUpGuardMs) {
                    currentState = FaceDownState.FaceUp
                    candidateOrientation = null
                }
            }

            RawOrientation.Tilted -> {
                if (candidateOrientation == RawOrientation.FaceDown) {
                    candidateOrientation = null
                }
                if (currentState == FaceDownState.FaceDown) {
                    if (candidateOrientation != RawOrientation.Tilted) {
                        candidateOrientation = RawOrientation.Tilted
                        candidateSinceMs = timestampMs
                    } else if (timestampMs - candidateSinceMs >= faceUpGuardMs) {
                        currentState = FaceDownState.FaceUp
                        candidateOrientation = null
                    }
                }
            }
        }
        return currentState
    }

    fun reset() {
        currentState = FaceDownState.Unknown
        candidateOrientation = null
        candidateSinceMs = 0L
    }

    companion object {
        const val DEFAULT_FACE_DOWN_DEBOUNCE_MS = 1200L
        const val DEFAULT_FACE_UP_GUARD_MS = 250L
    }
}
