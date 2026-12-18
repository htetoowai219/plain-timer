<div align="center">
  <img src="assets/logo.svg" width="84" alt="Plain Timer logo" />
  <h1>Plain Timer</h1>
  <p>A face-down Pomodoro timer for Android with a dual-track ambient and YouTube audio mixer.</p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.1-7F52FF?style=flat-square" alt="Kotlin 2.1" />
    <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=flat-square" alt="Jetpack Compose" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue?style=flat-square" alt="MIT License" /></a>
  </p>
</div>

Plain Timer is a minimalist focus timer built for the Plain personal utility suite. Place the phone face down on a desk to start the countdown, pick it up to trigger the pause guard, and mix looping ambient audio underneath an audio-only YouTube playlist.

## Quick Start

### Prerequisites
- JDK 17
- Android SDK Platform 35 (`minSdk 26` / Android 8.0+)
- Android device or emulator (physical device recommended for accelerometer + proximity testing)

### Build and Run
```bash
# 1. Clone the repository
git clone https://github.com/htetoowai219/plain-timer.git
cd plain-timer

# 2. Run unit tests
./gradlew testDebugUnitTest

# 3. Build the debug APK
./gradlew assembleDebug

# 4. Install onto a connected device
./gradlew installDebug
```

## Key Features
- **Face-Down Sensor Engine:** Reads `Sensor.TYPE_ACCELEROMETER` (`z <= -8.0 m/s^2` flat threshold) and `Sensor.TYPE_PROXIMITY` through a `1500 ms` debouncer so brief desk bumps do not start a session.
- **Flip-Up Interruption Guard:** Lifting the phone during an active focus block pauses the countdown after a `250 ms` guard and displays the `Session Paused` overlay (`Resume Focus` or `End Session`).
- **Monotonic Foreground Countdown:** `TimerForegroundService` tracks elapsed time via `SystemClock.elapsedRealtime()` with a partial wake lock so the timer stays accurate while the screen is off.
- **Scroll-Snap Duration Picker:** Tapping the bottom duration pill opens a 3-column `HH : MM : SS` wheel (`00:00:01` to `02:59:59`) with tabular JetBrains Mono numerals.
- **Dual-Track Audio Mixer:**
  - **Track 1 (Ambient Sounds):** Simultaneous looping playback of `Rain`, `Brown Noise`, `Cafe`, and `Wind` WAV stems through independent Media3 `ExoPlayer` instances with per-channel volume sliders.
  - **Track 2 (YouTube Playlist):** Resolves YouTube playlists, single videos, and direct audio links via `NewPipeExtractor` to audio-only streams with `Prev`, `Play/Pause`, `Next`, and an independent volume slider.
  - **Sync with Timer:** Fades active audio in when focus begins or resumes, and fades out on flip-up pause, reset, or completion.
- **Two Flat Themes:** Mineral Gray Dark (`#1C1E1D`) and Milk & Matcha Light (`#F6F4EF`) with `1 dp` hairline borders, zero drop shadows, `1.5 dp` stroke vector icons, and DataStore persistence.

## How It Works

```text
[Accelerometer + Proximity] --> FaceDownDebouncer (1500ms)
                                       |
                                       v
[TimerCoordinator] <----------> TimerForegroundService (elapsedRealtime + WakeLock)
       |
       +--> DualTrackAudioController (Sync with Timer fade gate)
       |          |-- AmbientMixerEngine (4x ExoPlayer WAV loops)
       |          +-- YouTubeAudioEngine (NewPipeExtractor + ExoPlayer)
       |
       +--> Compose UI (FocusScreen / InterruptionOverlay / AudioScreen)
```

### Engineering Trade-Offs
- **Independent ExoPlayer Per Ambient Channel:** Running four lightweight `ExoPlayer` instances on looping mono WAV stems avoids custom PCM software-mixing buffers and lets each card control its own volume directly.
- **On-Demand YouTube Stream Resolution:** Loading a playlist fetches metadata first and resolves the first track's audio stream immediately, resolving subsequent tracks only when selected so large playlists load without stalling.
- **Pure-Kotlin Sensor Classifier & Debouncer:** Keeping orientation classification and `1500 ms` debounce timing free of `android.hardware` types lets sensor state transitions run in fast JVM unit tests.

## Project Structure
```text
app/src/main/java/com/plainsuite/plaintimer/
├── audio/        # AmbientMixerEngine, NewPipeYouTubeStreamResolver, DualTrackAudioController
├── data/         # PreferencesRepository backed by Jetpack DataStore
├── sensor/       # FaceDownClassifier, FaceDownDebouncer, FaceDownSensorEngine
├── timer/        # TimerForegroundService, TimerCoordinator, DurationFormatter
├── ui/
│   ├── audio/    # AudioScreen and AudioViewModel
│   ├── components/ # PlainBottomBar, PlainSlider, PlainSwitch, DurationPickerModal
│   ├── focus/    # FocusScreen, FocusViewModel, InterruptionOverlay
│   ├── icons/    # Custom 1.5dp stroke ImageVectors
│   ├── splash/   # BootSplashScreen matching Android SplashScreen API
│   └── theme/    # PlainTheme, Mineral Gray Dark & Milk & Matcha Light tokens
├── MainActivity.kt
└── PlainTimerApplication.kt
```

## Development & Testing
```bash
./gradlew testDebugUnitTest   # Run JVM unit tests (duration formatter, sensor debouncer, timer math)
./gradlew assembleDebug       # Build app/build/outputs/apk/debug/app-debug.apk
```

## License
MIT. See [LICENSE](LICENSE) for details.
