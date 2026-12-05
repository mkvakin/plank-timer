# Plank Timer

A voice counts down your plank, so you never have to look at your phone.

Download: https://github.com/mkvakin/plank-timer/releases/latest

## Why this exists

I got tired of it. There I am, splayed out on the floor like a dropped ironing board, trembling all over, and on top of everything I have to keep sneaking peeks at a stopwatch. The plank is a miserable experience to begin with. It did not need a side job in timekeeping.

So I wrote this app, strictly for myself. I open it and get down on the floor. A calm voice tells me how much is left every 30 seconds. At the end it says "Done," and then the app closes itself. I don't have to crawl over to the phone and hunt for a Stop button with my last working finger.

The app does not make the plank any shorter. It takes the already idiotic state of planking and makes it noticeably less idiotic. That is the entire product.

## What it does

- The countdown starts the moment you open the app. The voice says "2 minutes. Go."
- Every 30 seconds the voice says how much time is left: "1 and a half minutes left", "1 minute left", "30 seconds left".
- At the end the voice says "Done" and the app closes itself.
- The screen stays on for the whole plank. If the screen goes off anyway, the countdown keeps going.
- Settings lets you pick anything from 30 seconds to 10 minutes. The app remembers your choice for every plank after that.

## Install

The app needs Android 8.1 or newer.

1. On your phone, open https://github.com/mkvakin/plank-timer/releases/latest/download/PlankTimer.apk
2. Open the downloaded file. Android asks once to allow installs from your browser. Allow it.
3. If Play Protect warns about an unknown developer, tap "Install anyway". The unknown developer is me. I mean well.

## Build it yourself

You need JDK 17 or newer and the Android SDK with platform 35.

```bash
./gradlew assembleDebug
```

Gradle writes the APK to `app/build/outputs/apk/debug/app-debug.apk`.
