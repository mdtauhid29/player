# Player

An offline Android media player built on [libmpv](https://mpv.io/).

| App name | Package ID |
| --- | --- |
| Player | `io.tauhid.player` |

## Offline playback

- Browse and play media stored on the device or opened through Android's file picker.
- Import local M3U/M3U8 playlists. Remote playlist entries and network streams are not supported.
- Network browsing and in-app update checking have been removed.
- The app removes the `INTERNET` permission during manifest merging.

## Build and install

Install a JDK and Android SDK, then run these commands from the repository root:

```bash
# Build the debug APK
./gradlew :app:assembleDebug

# Install it on a connected, authorized Android device
./gradlew :app:installDebug
```

The APK is written under `app/build/outputs/apk/debug/`. The build may need internet access to download Gradle and Android dependencies; the resulting app is intended for offline playback.

## License

Licensed under the [Apache License 2.0](LICENSE).
