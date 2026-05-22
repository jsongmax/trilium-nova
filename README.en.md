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

## GitHub Actions Releases

The repository includes two GitHub Actions workflows:

- `Android CI`: runs debug build, lint, and unit tests on pushes to `main` and
  pull requests, then uploads the debug APK artifact.
- `Android Release`: builds a release APK, creates a GitHub Release, and uploads
  the APK when a `v*` tag is pushed or the workflow is triggered manually.

Publish a new version:

```powershell
git tag v0.1.0
git push origin v0.1.0
```

APK signing is optional. If signing secrets are configured, the Release workflow
uploads a signed release APK. If not, it uploads an installable debug APK for
early testing.

To publish production-signed APKs, configure these repository secrets in
`Settings -> Secrets and variables -> Actions`:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

PowerShell example for generating `ANDROID_KEYSTORE_BASE64`:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore")) | Set-Content keystore.base64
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
