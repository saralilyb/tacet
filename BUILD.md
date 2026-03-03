# Building Tacet

## Prerequisites

- JDK 17 (Temurin recommended)
- Android SDK with platform 35

Set `ANDROID_HOME` to your SDK location. On macOS with Android Studio this is
typically:

```sh
export ANDROID_HOME="$HOME/Library/Android/sdk"
```

Add this to your shell profile (e.g. `~/.zshrc`) so it persists across sessions.

## Build

```sh
./gradlew assembleDebug
```

The debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Signed release build

```sh
./gradlew assembleRelease \
  -PreleaseStoreFile=/path/to/keystore.jks \
  -PreleaseStorePassword=changeit \
  -PreleaseKeyAlias=tacet \
  -PreleaseKeyPassword=changeit
```

## Verify a release

Requires [apksigcopier](https://github.com/obfusk/apksigcopier):

```sh
pip install apksigcopier
./verify-build.sh tacet-v0.1.0.apk
```

This rebuilds locally, copies the release signature onto your build, and compares SHA-256 hashes.
