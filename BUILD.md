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

## Test

```sh
./gradlew testDebugUnitTest lintDebug
```

For a device check, use a phone or an emulator paired with an A2DP audio
sink that reports a headphone device class.

1. Add the 1×1 widget twice. With Bluetooth automation off, start playback
   from one widget and stop from the other. Both should change together.
2. Enable **Follow Bluetooth headphones** with the headphones connected.
   Grant Nearby devices access if asked. Check that playback starts and
   that the notification's Stop action updates both widgets.
3. Disconnect the headphones, leave Tacet in the background, and run
   `adb shell am kill sh.slb.tacet`. Reconnect the headphones. Confirm
   that both widgets show On. Check for one foreground service with
   `adb shell dumpsys activity services sh.slb.tacet`. Disconnect and check
   that both show Off and the service is gone.
4. Reconnect and switch off Bluetooth on the phone. Both widgets should
   show Off even if the phone skips the final A2DP disconnect event.
5. Disable automation and repeat the connection cycle. It should leave the
   manual playback state unchanged.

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
