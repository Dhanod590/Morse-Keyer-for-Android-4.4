# Morse-Keyer-for-Android-4.4

Its a basic Morse keyer for old phones, targeting Android 4.4 and newer. This app is built in pure Java and is designed to run on multiple device architectures.

## Attention

This program was vibecoded, so if you are an AI hater of some sort, here is your warning. :D

## Features

- Free Morse keying with decoding
- Adjustable speed settings
- Audio playback and vibration feedback
- Practice mode with built-in or external word lists
- Saved history
- Q-codes and Morse reference charts

## Compatibility and testing

The app has been tested on:

- Android 4.4 on an HTC Desire 626
- Android 16 on a Blackview Tab 60 Pro
- Android 17 on a Samsung Galaxy A35 5G

External word-list imports are supported through the system file picker. Manual file-path import is also available and has been confirmed to work on Android 4.4 through Android 11.

These are the devices and Android versions verified by the developer; compatibility with other versions and devices may vary.

## Architecture support

This app uses pure Java and Android APIs, so it does not depend on architecture-specific native code. It should run on Android architectures supported by the app's generated APK, including ARM and ARM64 devices.

## Build

Open the project in Android Studio or build the debug APK from the repository root:

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## License

MIT. See [LICENSE](LICENSE).

Feel free to fork it and customize the app to your liking.
