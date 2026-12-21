# Polariz Launcher

The Polariz Glass look for Android. Version 0.2.0.

- Aurora wallpaper drawn in code: animated aurora curtains, twinkling stars, snowy mountains and a frozen lake with reflections
- Glossy gradient icons for every app (custom glyphs for Phone, Messages, Browser, Camera, Gallery, Mail, Music, Calendar, Contacts, Settings, Files, Terminal and stores); no labels
- Free placement: put apps in any spot on the home screen
- Glass app drawer with search
- Long-press menu: Add to / Remove from home screen, Share app (APK), Share link, App info, Uninstall
- Press, entrance, drawer and app-launch animations

## Get the APK (GitHub Actions)

1. Push this folder to `main` of the GitHub repo.
2. Open the repo, go to Actions, then Build Android APK. It runs on every push, or press Run workflow.
3. When it finishes, open the run and download the artifact `polariz-launcher-apk`. Unzip it to get `app-debug.apk`.
4. Copy the APK to the phone and install it (allow installs from your file manager or browser if asked).

The APK is signed with the fixed key in `app/debug.keystore`, so later builds install over earlier ones.

## Make it your home screen

1. Open Polariz once from the app list.
2. Press the Home button. Android asks which launcher to use. Choose Polariz and tap Always.
   If it does not ask: Settings, Apps, Default apps (or Advanced), Home, then Polariz.

## Using it

- Swipe up or tap the top pill to open the drawer; swipe down / Back / Home closes it.
- Tap an app to open it. Hold an app for the menu.
- Move apps: hold an icon, then drag it without lifting. A highlight shows the spot; drop it on a free spot to place it, or on another app to swap.
- In the drawer, hold an app and choose Add to home screen. It goes to the first free spot, then drag it where you want.
- System apps cannot be uninstalled, so Uninstall only shows for apps you installed.
- The dock starts with Phone, Messages, Browser and Camera (the phone's defaults).

## Notes

- Built without an Android SDK on the authoring machine, so the Actions run is the real compile. If it fails, send the error from the Actions log.
- Needs Android 8.0 or newer (made for the Honor 8X on Android 8.1).
- Changes the home screen and app drawer only. The notification shade, quick settings and the Settings app are system parts and need a custom ROM.
