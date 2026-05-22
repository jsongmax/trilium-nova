# Trilium Nova

[简体中文](README.md)

Trilium Nova is a modern Android client prototype for
[TriliumNext/Trilium](https://github.com/TriliumNext/Trilium). It uses the
Trilium ETAPI for an online-first workflow with a small local cache for recent
notes.

## Features

- Connect with an ETAPI token or Trilium password login, including optional 2FA
  code entry.
- Browse the note tree with lazy-loaded children.
- Search notes through ETAPI.
- Open today's calendar note.
- Read notes in a hardened WebView and edit text notes with an inline editor.
- Create child notes and delete notes.
- Cache recently opened notes locally.
- Material 3 UI with light/dark theme support and Chinese/English language
  options.

## Tech Stack

- Kotlin
- Jetpack Compose and Material 3
- Room
- DataStore
- OkHttp
- kotlinx.serialization
- Android Keystore for ETAPI token encryption

## Requirements

- Android Studio
- JDK 21, or the JBR bundled with Android Studio
- Android SDK with API 36+
- A running Trilium server with ETAPI enabled

## Build

```powershell
.\gradlew.bat :app:assembleDebug
```

Run checks:

```powershell
.\gradlew.bat :app:lintDebug :app:testDebugUnitTest
```

Install a debug build on a connected device:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Security Notes

- ETAPI tokens are not hardcoded. They are entered by the user and stored using
  Android Keystore encryption.
- The release/main network security config blocks cleartext HTTP by default.
  The debug source set allows cleartext HTTP for local development.
- Signing out clears saved credentials, recent note cache, search history, and
  expanded tree state on the device.
- Android backup is disabled and backup rules exclude local databases and
  preferences.

## Status

This is an early working client. It focuses on the main ETAPI workflow rather
than Trilium's full sync protocol. Protected notes and complex note types are
read-only or unsupported for editing in this version.
