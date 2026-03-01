# ScanAgent

A barcode and QR code scanner SDK for Android, built on **CameraX** and **ML Kit** with a **Jetpack Compose** UI.

## Features

- Scan linear barcodes (Code 128, EAN-13, UPC-A, etc.)
- Scan QR codes, Aztec, and Data Matrix
- Jetpack Compose scanner screen with real-time camera preview
- Configurable sound and haptic feedback
- Clean `ActivityResultContract` API — no fragments or callbacks to manage

## Requirements

- **Min SDK:** 28 (Android 9)
- **Kotlin:** 2.0+
- **Jetpack Compose**

## Installation

Add the dependency to your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("dev.mathroda:scan-agent:0.1.0")
}
```

> For local development, publish to Maven Local first:
> ```bash
> ./gradlew :scan-agent-android:publishToMavenLocal
> ```
> Then add `mavenLocal()` to your `settings.gradle.kts` repositories.

## Quickstart

### 1. Register the scanner contract

```kotlin
val scannerLauncher = rememberLauncherForActivityResult(ScanAgentContract()) { result ->
    when (result) {
        is BarcodeScannerResult.Success -> {
            println("Scanned: ${result.rawValue}")
        }
        is BarcodeScannerResult.Cancelled -> {
            println("User cancelled")
        }
        is BarcodeScannerResult.Error -> {
            println("Error: ${result.message}")
        }
    }
}
```

### 2. Launch the scanner

```kotlin
Button(onClick = {
    scannerLauncher.launch(BarcodeScannerInput())
}) {
    Text("Scan")
}
```

### 3. (Optional) Configure the input

```kotlin
val input = BarcodeScannerInput(
    scanType = BarcodeScanType.QR_CODE,  // QR_CODE, BARCODE, or ALL (default)
    enableSound = true,                   // play sound on scan (default: true)
    enableHaptic = true                   // haptic feedback on scan (default: true)
)
scannerLauncher.launch(input)
```

## Configuration

| Parameter      | Type              | Default                | Description                          |
|---------------|-------------------|------------------------|--------------------------------------|
| `scanType`    | `BarcodeScanType` | `BarcodeScanType.ALL`  | Which code formats to recognize      |
| `enableSound` | `Boolean`         | `true`                 | Play a beep on successful scan       |
| `enableHaptic`| `Boolean`         | `true`                 | Vibrate on successful scan           |

## Scan Types

| Type       | Formats                                                            |
|------------|--------------------------------------------------------------------|
| `BARCODE`  | Code 128, Code 39, Code 93, Codabar, EAN-8, EAN-13, ITF, UPC-A/E |
| `QR_CODE`  | QR Code, Aztec, Data Matrix                                       |
| `ALL`      | All of the above                                                   |

## Result Handling

| Result type                    | Description                     |
|-------------------------------|---------------------------------|
| `BarcodeScannerResult.Success`   | Contains `rawValue`, `format`, `scanType` |
| `BarcodeScannerResult.Cancelled` | User pressed back / dismissed   |
| `BarcodeScannerResult.Error`     | Contains `message` and `errorType` (`CAMERA_ERROR`, `PERMISSION_DENIED`, `UNKNOWN`) |

## Permissions

The SDK requires the `CAMERA` permission. It handles the runtime permission request internally — no additional setup needed in your app.

## License

```
Copyright 2025 MathRoda

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```
