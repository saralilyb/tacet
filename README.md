# Tacet

Keeps Bluetooth A2DP audio stream open by playing inaudible silence. Prevents the first ~100ms of audio from clipping when headphones suspend the stream during silence.

## What it does

- Runs a foreground service that writes zeroed PCM to an AudioTrack
- Uses `USAGE_MEDIA` + `CONTENT_TYPE_MUSIC` to route through A2DP
- Shows a persistent notification with a Stop action
- Offers a 1×1 home screen widget and optional Bluetooth headphone controls
- Can start on boot through Android 14. [Android 15 restricts media playback
  services at boot](https://developer.android.com/about/versions/15/behavior-changes-15).

## Controls

To add the widget, long-press an empty spot on the home screen, open
**Widgets**, and select **Tacet**. The widget shows the current state. Tap it
to start or stop playback without opening the app.

Turn on **Follow Bluetooth headphones** in Tacet to start playback when a pair
connects and stop when the last pair disconnects. This also works if headphones
are already connected when you turn the option on. A manual Stop lasts until
the next connection. Turning the option off leaves playback as it is.

This option is off by default. On Android 12 and later it requires **Nearby
devices** permission. Tacet listens for A2DP devices that identify themselves
as headphones, wearable headsets, or hands-free devices. It skips devices
identified as speakers or car audio. It does not scan or save device IDs.
Manual controls work without Bluetooth permission.

## What it doesn't do

- No network access
- No analytics or telemetry
- No background data collection
- No wake locks beyond the foreground service

## Install

### Via Obtainium

Add this repository URL: `https://github.com/saralilyb/tacet`

### Manual

Download the APK from [Releases](https://github.com/saralilyb/tacet/releases) and verify:

```sh
sha256sum -c tacet-v*.apk.sha256
```

## Build

See [BUILD.md](BUILD.md).

## License

MIT
