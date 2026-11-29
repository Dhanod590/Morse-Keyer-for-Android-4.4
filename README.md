# Morse Keyer for Android 4.4+

A Java Morse keyer and practice app designed to run on older Android phones as well as newer devices.

## Features

- Free keying with audio and vibration feedback
- Morse decoding and playback
- Practice mode with built-in words or an imported text word list
- Saved history, Q-codes, and a Morse reference chart
- Adjustable keying speed

## Compatibility and testing

The app has been tested on:

- Android 4.4 on an HTC Desire 626
- Android 16 on a tablet

External word-list imports are supported through the system file picker. The app also offers manual file-path import; this has been confirmed to work on Android 4.4 through Android 11. External-storage access behavior differs across Android versions, so the file picker is recommended on newer Android releases.

These are the devices and Android versions verified by the developer; compatibility with other versions and devices may vary.

## Build

Open the project in Android Studio or build the debug APK from the repository root:

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## License

MIT. See [LICENSE](LICENSE).
