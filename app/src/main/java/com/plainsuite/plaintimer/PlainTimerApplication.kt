package com.plainsuite.plaintimer

import android.app.Application
import com.plainsuite.plaintimer.audio.DualTrackAudioController
import com.plainsuite.plaintimer.audio.StartFeedbackPlayer
import com.plainsuite.plaintimer.data.PreferencesRepository
import com.plainsuite.plaintimer.sensor.FaceDownSensorEngine
import com.plainsuite.plaintimer.timer.TimerCoordinator

class PlainTimerApplication : Application() {

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var sensorEngine: FaceDownSensorEngine
        private set

    lateinit var audioController: DualTrackAudioController
        private set

    lateinit var startFeedbackPlayer: StartFeedbackPlayer
        private set

    lateinit var timerCoordinator: TimerCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        sensorEngine = FaceDownSensorEngine(this)
        audioController = DualTrackAudioController(this, preferencesRepository)
        startFeedbackPlayer = StartFeedbackPlayer(this)
        timerCoordinator = TimerCoordinator(
            context = this,
            preferencesRepository = preferencesRepository,
            sensorEngine = sensorEngine,
            audioController = audioController,
            startFeedbackPlayer = startFeedbackPlayer,
        )
    }

    override fun onTerminate() {
        sensorEngine.stopMonitoring()
        audioController.release()
        super.onTerminate()
    }
}
