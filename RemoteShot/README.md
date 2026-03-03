# RemoteShot

> **Control your Android camera remotely over WiFi**

One APK. Two roles. Android 8 (API 26)+ required.

| Phone | Role | What it does |
|---|---|---|
| Android 12 | **Server** | Streams MJPEG preview, captures photos & videos |
| Android 8 / 9 | **Client** | Displays live preview, sends shutter/record/zoom/flash commands |

Both phones must be on the **same WiFi network**.

---

## Tech Stack

| Layer | Library |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Camera | CameraX |
| HTTP Server | NanoHTTPD 2.3.1 |
| HTTP Client | OkHttp 4.x |
| QR | ZXing Android Embedded 4.x |
| DI | Hilt |
| Persistence | DataStore |

---

## Build Requirements

- **Android Studio Iguana (2023.2.1)** or newer  
- **JDK 17**  
- **Android SDK 34** (compile), min device **Android 8.0 (API 26)**

### Steps

```bash
# 1. Open in Android Studio
File → Open → RemoteShot/

# 2. Sync Gradle
# Android Studio will sync automatically on open

# 3. Build debug APK
./gradlew assembleDebug
# APK → app/build/outputs/apk/debug/app-debug.apk

# 4. Install on both phones
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## Run Unit Tests

```bash
./gradlew :app:testDebugUnitTest
```

Tests cover:
- `NetworkUtilsTest` – UDP packet parse / build round-trip
- `CameraServerTest`  – REST route constants, QR URL format
- `DiscoveryClientTest` – Edge-case packet parsing

---

## Usage

### Android 12 phone (Camera Server)

1. Open RemoteShot → select **Server Mode** → tap **Open Camera Server**
2. Grant Camera + Microphone permissions
3. Tap **Start Server** — a QR code appears and UDP discovery begins
4. The phone now streams video and accepts commands

### Android 8/9 phone (Controller)

1. Open RemoteShot → select **Client Mode** → tap **Open Controller**
2. Choose **Auto Discover** (finds server within ~5 s) **or** tap **Scan QR Code**
3. Live preview fills the screen
4. Controls:
   - **Shutter** (red FAB) → capture photo on server phone
   - **Record** button → start/stop video
   - **Zoom slider** → 1× – 5×
   - **Flash** → cycle Off / On / Auto
   - **Flip** → switch front / back camera

---

## REST API (port 8080)

| Method | Endpoint | Body |
|---|---|---|
| GET  | `/preview` | — MJPEG stream |
| GET  | `/info` | — JSON device info |
| POST | `/shutter` | — |
| POST | `/record/start` | — |
| POST | `/record/stop` | — |
| POST | `/zoom` | `{"level": 2.0}` |
| POST | `/flash` | `{"mode": "on"\|"off"\|"auto"}` |
| POST | `/lens` | `{"facing": "front"\|"back"}` |

---

## UDP Discovery (port 47777)

Server broadcasts every 2 s:
```
REMOTESHOT_SERVER:<ip>:<port>:<deviceName>
```
Client listens, parses, connects automatically. Fallback: QR code.

---

## Known Limitations

- **OEM battery killers** (MIUI, ColorOS): whitelist RemoteShot from battery optimisation
- **Video recording** requires `foregroundServiceType="camera"` — Android 10+ restriction
- MJPEG latency depends on WiFi quality (~100–500 ms on a good network)
