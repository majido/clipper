# Clipper

Clipper is a small Android app for interacting with the system clipboard through ADB commands.

## Android compatibility

This version targets Android 14 API 34 and supports Android 5.0 API 21 or later.

[Android 10 and later restrict clipboard reads](https://developer.android.com/about/versions/10/privacy/changes#clipboard-data) to the focused app or the default input method. A foreground service does not grant background clipboard-read access. Consequently:

- Clipboard writes remain available from ADB while Clipper is in the background.
- Clipboard reads on Android 10 and later require the Clipper activity to have input focus.
- This version does not resolve [upstream issue #13](https://github.com/majido/clipper/issues/13).

ADBKeyBoard is an IME-based text-injection tool. It does not provide clipboard get/set operations and is not a workaround for the background clipboard-read restriction.

## Installation

Build the APK and install it with:

```sh
adb install -r build/outputs/apk/debug/clipper-debug.apk
```

Open Clipper once to start its foreground service:

```sh
adb shell am start -n ca.zgrs.clipper/.Main
```

## Usage

### Set clipboard text

The ContentProvider command works without starting the foreground service:

```sh
adb shell content call \
  --uri content://ca.zgrs.clipper \
  --method set \
  --arg "this can be pasted now"
```

After Clipper has been opened, the broadcast interface remains available:

```sh
adb shell am broadcast \
  -p ca.zgrs.clipper \
  -a clipper.set \
  -e text "this can be pasted now"
```

### Get clipboard text

On Android 9 and earlier, the provider can read the clipboard while Clipper is in the background:

```sh
adb shell content call \
  --uri content://ca.zgrs.clipper \
  --method get
```

On Android 10 and later, bring Clipper to the foreground before reading:

```sh
adb shell am start -W -n ca.zgrs.clipper/.Main
adb shell content call \
  --uri content://ca.zgrs.clipper \
  --method get
```

The provider returns `FOREGROUND_REQUIRED` when Android 10 or later blocks a background read. It never returns a previously cached clipboard value.

The legacy broadcast command also remains available while the service is running:

```sh
adb shell am broadcast -p ca.zgrs.clipper -a clipper.get
```

## Building

Set `ANDROID_HOME` to an Android SDK containing platform and build-tools version 34, then run:

```sh
gradle assembleDebug
```
