<div align="center">

# Vigilo Android App (`vigilo-user-app`)

Native Android Urban Pedestrian Flow and Station Safety Companion built with **Jetpack Compose**, **Material 3**, and a **Zero-Allocation Hardware-Accelerated Streaming Engine**.

Part of the **Vigilo** intelligent crowd flow and public safety platform. Connects to [`vigilo-geo-server`](https://github.com/vigilo-hq/vigilo-geo-server) for geofenced cloud streams and telemetry.

---

## Architecture Overview

</div>

<div align="left">

```
 +-------------------------------------------------------------------------+
 |                 Vigilo Android Passenger App (Compose)                  |
 |                                                                         |
 |  +---------------------+   +---------------------+   +----------------+ |
 |  | Location Provider   |   | VigiloApiClient     |   | Hardware View  | |
 |  | (Android GPS/Net)   |-->| (OkHttp + Token)    |-->| (Skia Canvas)  | |
 |  +---------------------+   +---------------------+   +----------------+ |
 +---------------------------------------|---------------------------------+
                                         | Proximity-Gated Streams
                                         v
                      Vigilo Cloud Geo Server (Render)
```

</div>

<div align="center">

---

## Key Features and Engineering Architecture

### Material You Dynamic Wallpaper Theming (Monet)
Dynamic Color Extraction: On Android 12+ (API 31–36), interface surfaces, container tints, action buttons, and status badges dynamically extract their tonal palettes directly from the user's system wallpaper using `dynamicDarkColorScheme()`.<br/>
Obsidian Dark Foundation: Styled with a fallback obsidian cyber-teal dark theme (`#0C1014`, `#141A20`, `#4C8F91`) for devices running Android 8.0 to 11.<br/>
Android 13+ Themed Icons: Includes `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` in adaptive icon mipmaps. The app icon on the home screen automatically adopts the user's system theme.

---

### High-Performance Zero-Allocation MJPEG Streaming Engine
Pre-Allocated 512KB Ring Buffer: Eliminates memory churn by scanning incoming TCP network streams via raw index pointers without allocating byte arrays in the parsing loop.<br/>
In-Place Slice Decoding: Extracts frames from delimiter boundaries (`0xFF 0xD8` SOI to `0xFF 0xD9` EOI) and decodes directly via `BitmapFactory.decodeByteArray(buffer, offset, length)`.<br/>
InBitmap Memory Recycling: Reuses a mutable bitmap buffer with `BitmapFactory.Options.inBitmap` and `Bitmap.Config.RGB_565`, reducing memory bandwidth by 50% and doubling decoding throughput.<br/>
Live Frame Conflation: Employs Kotlin Coroutines `.conflate()` to drop backlogged frames when the display thread is busy, ensuring zero latency buildup.<br/>
Hardware Canvas Rendering: Decoded bitmaps are piped directly to the GPU using `drawIntoCanvas { canvas.nativeCanvas.drawBitmap() }`, completely bypassing Jetpack Compose recomposition overhead.

---

### GPS Pedestrian Navigator and Proximity Routing
Proximity CCTV Auto-Router: Continuously acquires passenger GPS coordinates (`LocationManager` GPS and Network providers).<br/>
Walking Distance Readout: Queries the Geo Server to calculate the exact Haversine distance to the closest station or street camera (e.g. `12.5 METERS AWAY`).<br/>
One-Tap Google Maps Integration: Directly launches Google Maps navigation with the exact WGS84 coordinates of the camera feed.

---

### Strict Location-Gated Privacy Protection
Geofence Enforcement: Video feeds are accessible only within 500 meters of the camera coordinates.<br/>
Privacy Shield: If a user is further than 500 meters from all cameras (e.g., 100km away), video streaming is suppressed and the app displays an Out of Range privacy card.<br/>
HMAC Stream Tokens: Automatically manages ephemeral tokens and dispatches keep-alive heartbeats every 10 seconds to keep active feeds open.

---

### Floating Pill Navigation Bar
24dp Bottom Clearance: Inset with explicit bottom clearance (`bottom = 24.dp`), lifting the navigation pill cleanly off the bottom screen bezel and system gesture area.<br/>
10dp Shadow Elevation: Casts a soft 3D drop shadow over underlying content.<br/>
54dp Compact Profile: Features animated pill tab indicators for Radar, Navigator, Directory, and Settings.

---

## Technical Specifications

| Parameter | Specification |
| :---: | :---: |
| **Language** | Kotlin 2.3+ |
| **UI Framework** | Jetpack Compose + Material 3 (Compose BOM 2026.03.01) |
| **Target SDK** | Android 16 (API 36) |
| **Minimum SDK** | Android 8.0 (API 26) |
| **Network Engine** | OkHttp 4.12.0 (Multipart MJPEG Pipeline) |
| **Serialization** | Kotlinx Serialization JSON 1.7.3 |
| **Architecture** | MVVM with Coroutines and StateFlow |

---

## Permissions

`android.permission.INTERNET`: Connect to Geo Server endpoints and video streams.<br/>
`android.permission.ACCESS_NETWORK_STATE`: Monitor connectivity status.<br/>
`android.permission.ACCESS_FINE_LOCATION`: High-accuracy GPS tracking for camera proximity routing.<br/>
`android.permission.ACCESS_COARSE_LOCATION`: Network cell location fallback.

---

## Building and Installation

### Build Debug APK

</div>

<div align="left">

```bash
# 1. Navigate to android repository
cd vigilo-android

# 2. Assemble debug APK using Gradle wrapper
./gradlew assembleDebug
```

</div>

<div align="center">

The compiled APK will be generated at: `app/build/outputs/apk/debug/app-debug.apk`

### Install via ADB

</div>

<div align="left">

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

</div>

<div align="center">

---

Part of the **[Vigilo](https://github.com/vigilo-hq)** ecosystem.

</div>
