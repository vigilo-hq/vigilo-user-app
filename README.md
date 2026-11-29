<div align="center">

# Vigilo Android App

### Native Urban Pedestrian Flow and Station Safety Companion

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Android%20UI-4285F4?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Dynamic%20Theming-00599C?style=flat-square)](https://m3.material.io)
[![API](https://img.shields.io/badge/Android-API%2026--36-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)

<br/>

<p align="center">
<b>vigilo-user-app</b> is the native Android companion designed for commuters and pedestrians. Built with Jetpack Compose and Material 3, it offers real-time crowd congestion telemetry, zero-latency hardware-accelerated MJPEG camera streaming, and GPS proximity auto-routing to the closest public safety camera.
</p>

<br/>

### Key Capabilities

Material You Dynamic Theming: Adapts interface colors to system wallpaper on Android 12+.<br/>
High-Framerate MJPEG Decoder: Zero-allocation chunked stream parser running at 25-30 FPS.<br/>
GPS Proximity Router: Auto-detects nearest camera angle with walking distance and Maps intent.<br/>
Location-Gated Privacy: Automatically suppresses video streams when outside the 500m geofence.<br/>
Floating Navigation Bar: Sleek 54dp floating pill navigation with elevation shadow.

<br/>

### Build and Install

```bash
# Build debug APK
./gradlew assembleDebug

# Install via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

<br/>

Part of the **[Vigilo](https://github.com/vigilo-hq)** ecosystem.

</div>
