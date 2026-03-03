# Tacet

Keeps Bluetooth A2DP audio stream open by playing inaudible silence. Prevents the first ~100ms of audio from clipping when headphones suspend the stream during silence.

## What it does

- Runs a foreground service that writes zeroed PCM to an AudioTrack
- Uses `USAGE_MEDIA` + `CONTENT_TYPE_MUSIC` to route through A2DP
- Shows a persistent notification with a Stop action
- Optional start-on-boot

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
