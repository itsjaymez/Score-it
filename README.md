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

Every push to `main` builds a new APK automatically. Each one installs over the last and keeps your games.

## How it's built

The app is one web page running in a native Android shell:

| Path | What it is |
| --- | --- |
| `web/app.html` | The app itself: screens, wheel, themes, dice. Same page as the Claude prototype. |
| `app/src/main/assets/index.html` | `web/app.html` wrapped into a full page. Generated: run `python3 tools/build_web.py` after editing. |
| `app/src/main/java/.../MainActivity.kt` | The Android shell: WebView, native haptics (vibration primitives with fallbacks), accelerometer for shake-to-roll, back button, keep-screen-on, system bar colours. |
| `tools/make_icon.py` | Generates the logo and the adaptive launcher icon. |
| `branding/` | Logo files (`logo.svg`, `logo-512.png` for the Play Store listing). |

Open the folder in Android Studio to run it on a connected phone, or let GitHub Actions build it.

## Before the Play Store

- The APKs here are signed with `keystore/sideload.jks`, a shared key for test installs. For Google Play, create your own private upload key in Android Studio (**Build → Generate Signed App Bundle**) and never commit it.
- The board-game themes use original names and art. Don't use the real game names or artwork in the store listing without the publishers' permission.
