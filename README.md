# Plank Timer

A voice counts down your plank, so you never have to look at your phone.

Download: https://github.com/mkvakin/plank-timer/releases/latest

## Why this exists

Holding a plank is hard enough. Craning my neck to check a stopwatch every few seconds made it worse.

So I wrote this app for myself. I open it and get into position. A voice tells me how much time is left every 30 seconds. At the end it says "Done," and the app closes itself. I never have to touch the phone.

The plank doesn't get any shorter. It just gets a little easier to put up with.

## What it does

- When you open the app, the screen counts 5, 4, 3, 2, 1 while you get into position. Then the countdown starts and the voice says "2 minutes. Go."
- Every 30 seconds the voice says how much time is left: "1 and a half minutes left", "1 minute left", "30 seconds left".
- At the end the voice says "Done" and the app closes itself.
- The screen stays on for the whole plank. If the screen goes off anyway, the countdown keeps going.
- Settings lets you pick anything from 30 seconds to 10 minutes. The app remembers your choice for every plank after that.

## Install

The app needs Android 8.1 or newer.

Scan this code with your Android phone's camera. It always downloads the latest version.

<img src="docs/download-qr.png" alt="QR code that downloads the latest PlankTimer.apk" width="225">

1. Scan the code, or open https://github.com/mkvakin/plank-timer/releases/latest/download/PlankTimer.apk on your phone.
2. Open the downloaded file. Android asks once to allow installs from your browser. Allow it.
3. If Play Protect warns about an unknown developer, tap "Install anyway". The warning appears because the app is not on the Play Store.

## Build it yourself

You need JDK 17 or newer and the Android SDK with platform 35.

```bash
./gradlew assembleDebug
```

Gradle writes the APK to `app/build/outputs/apk/debug/app-debug.apk`.
