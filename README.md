# Polariz Launcher

The Polariz Glass look for Android: aurora wallpaper, glass search pill, clock card,
pinned apps, floating dock and a glass app drawer. Version 0.1.0 (Home, drawer, dock).

## Get the APK (GitHub Actions)

1. Create a new GitHub repo (for example `Polariz-Launcher`) and push this folder to `main`.
2. Open the repo, go to Actions, then Build Android APK. It runs on every push, or press Run workflow.
3. When it finishes, open the run and download the artifact `polariz-launcher-apk`. Unzip it to get `app-debug.apk`.
4. Copy the APK to the phone and install it (allow installs from your file manager or browser if asked).

The APK is signed with the fixed key in `app/debug.keystore`, so later builds install over earlier ones.

## Make it your home screen

1. Open Polariz once from the app list.
2. Press the Home button. Android asks which launcher to use. Choose Polariz and tap Always.
   If it does not ask: Settings, Apps, Default apps (or Advanced), Home, then Polariz.

To go back to the stock launcher, choose it the same way.

## Using it

- Tap the top pill or swipe up to open the app drawer, swipe or press Back to close it.
- Long-press an app in the drawer: Add to home, App info, Uninstall.
- Long-press an app on the home screen: Remove from home, App info.
- The dock starts with Phone, Messages, Browser and Camera (the phone's defaults).

## Notes

- Built without an Android SDK on the authoring machine, so the first Actions run is the first real compile.
  If it fails, send the error from the Actions log.
- Needs Android 8.0 or newer (made for the Honor 8X on Android 8.1).
- This changes the home screen and app drawer only. The notification shade, quick settings and the
  Settings app are system parts and need a custom ROM.
