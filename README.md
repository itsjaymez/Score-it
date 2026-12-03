<p align="center"><img src="branding/logo-512.png" width="128" alt="Score It logo: a meeple inside a scoring ring"></p>

# Score It

A scorekeeper for any game, built for Android. Hold a player's colour on the ring and spin it: clockwise adds points, the other way subtracts, with a haptic tick for every point.

- **Games home**: start a new game, pick up games in progress, and look back at finished ones.
- **Spin-to-score wheel**: up to 6 players, scores turn to face each seat, undo, and a stronger tick every 5 points.
- **Rounds**: Next round, per-round totals and a score sheet.
- **Dice tray**: d4 to d20, physics-based rolls, flick the dice or shake the phone to roll. Hold the dice button and shake to roll straight from the score screen.
- **Themes per game**: Dark, Light, Graffiti, Cyberpunk, Matrix, plus four board-game-night themes (Tile Kingdom, Hex Island, Landlord and Rail Routes).
- **Settings**: sound and vibration switches, wheel sensitivity, and shake options.

## Install it on your phone

1. On your Android phone, open this repository's **Releases** page (or the newest **Build Android app** run under **Actions**).
2. Under the latest release, tap **ScoreIt-N.apk** to download it.
3. Open the download. If Android asks, allow your browser to install apps.

### Updates arrive by themselves
Each time the app opens, it downloads the newest `app/src/main/assets/index.html` from this repo's `main` branch. The new version loads on its own once you're back on the home screen, and your games are kept. **Settings → Updates → Check now** checks straight away.

So most changes (screens, themes, dice, scoring) only need a push to `main`. Install a new APK only when `MainActivity.kt`, the manifest or the icon changes. Installing a new APK replaces any downloaded page with the one built into it.

## How it's built

The app is one web page running in a native Android shell:

| Path | What it is |
| --- | --- |
| `web/app.html` | The app itself: screens, wheel, themes, dice. Same page as the Claude prototype. |
| `app/src/main/assets/index.html` | `web/app.html` wrapped into a full page. Generated: run `python3 tools/build_web.py` after editing. |
| `app/src/main/java/.../MainActivity.kt` | The Android shell: WebView, native haptics (vibration primitives with fallbacks), accelerometer for shake-to-roll, back button, keep-screen-on, system bar colours. |
| `tools/make_icon.py` | Generates the logo and the adaptive launcher icon. |
| `branding/` | Logo files (`logo.svg`, `logo-512.png` for the Play Store listing). |
| `ROADMAP.md` | What's done, what's next, and future ideas such as accounts and shared games. |

Open the folder in Android Studio to run it on a connected phone, or let GitHub Actions build it.

## Other platforms

### Android tablets
The same APK runs on tablets. On a tablet the app fills the screen, the wheel and scores grow, the games grid shows more cards per row, and the screen can rotate. To list it for tablets on Google Play, add tablet screenshots to the store listing.

### iPhone and iPad
The app is one web page in a small native shell, so iOS needs its own shell around the same `web/app.html`:

1. **Quickest: a web app.** Host the page (GitHub Pages works) and open it in Safari, then **Share → Add to Home Screen**. It runs full screen and works offline after the first load. iPhones don't let web pages vibrate, so there are no haptic ticks, and shake-to-roll asks for motion permission the first time.
2. **Proper app: a Swift shell.** A small Xcode project that loads `web/app.html` in a WKWebView, mirroring `MainActivity.kt`: Core Haptics for the ticks, Core Motion for shake, keep-screen-awake and status bar colours. One project covers iPhone and iPad.
   - You need a Mac with Xcode to run it on your own iPhone, and an Apple Developer account (US$99 a year) for TestFlight and the App Store.
   - GitHub Actions has macOS runners that can build it, but signing still needs your Apple account.
3. **Alternative: Capacitor.** Rebuild both shells with Capacitor, which generates the Android and iOS projects from one web app and has ready-made haptics and motion plugins. It's more tooling, but one setup covers both platforms.

## Before the Play Store

- The APKs here are signed with `keystore/sideload.jks`, a shared key for test installs. For Google Play, create your own private upload key in Android Studio (**Build → Generate Signed App Bundle**) and never commit it.
- The board-game themes use original names and art. Don't use the real game names or artwork in the store listing without the publishers' permission.
