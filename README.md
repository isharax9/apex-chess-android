# ♟️ Apex Chess (Android Module)

Android Jetpack Compose + Native JNI application module for **Apex Chess** (`com.apexchess.app`), integrated as the `android/` submodule of [isharax9/chess](https://github.com/isharax9/chess).

For full documentation, build scripts, and upstream engine sync instructions, see the parent repository's [README.md](https://github.com/isharax9/chess#readme).

## 📱 Live Screenshots (Samsung Galaxy S26 Ultra)

| Home Hub & Continue Game | Interactive Ratings | Live Matte-Dark Board |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01_home.png" width="250" alt="Home Hub"/> | <img src="docs/screenshots/02_rating_detail.png" width="250" alt="Rating Detail"/> | <img src="docs/screenshots/03_play_board_active.png" width="250" alt="Live Play Board"/> |

| Live Coaching Session | 6-Toggle Coach Settings | Review Summary & Skills |
| :---: | :---: | :---: |
| <img src="docs/screenshots/14_coach_session.png" width="250" alt="Live Coaching Session"/> | <img src="docs/screenshots/15_coach_settings.png" width="250" alt="Coach Settings"/> | <img src="docs/screenshots/16_review_summary.png" width="250" alt="Review Summary"/> |

| Guided Walkthrough | Analysis Jump (L-Arrows) | Profile & 3D Awards |
| :---: | :---: | :---: |
| <img src="docs/screenshots/17_review_walkthrough.png" width="250" alt="Guided Walkthrough"/> | <img src="docs/screenshots/18_analysis_jump.png" width="250" alt="Analysis L-Arrows"/> | <img src="docs/screenshots/09_profile_awards.png" width="250" alt="Profile & Awards"/> |

| 4 Apex AI Engine Profiles | Profile `(i)` Info Dialog | Puzzles Path |
| :---: | :---: | :---: |
| <img src="docs/screenshots/10_settings_ai_profiles.png" width="250" alt="Apex AI Profiles"/> | <img src="docs/screenshots/11_ai_profile_info.png" width="250" alt="Profile Info Dialog"/> | <img src="docs/screenshots/05_puzzles_path.png" width="250" alt="Puzzles Path"/> |

## ⚡ Highlights

- **100% Offline & Free** — All 20 adaptive Apex AI opponents, Play Coach, 126+ puzzles, 12 lessons, Game Review, and Analysis Lab run locally.
- **16 KB Page-Size Compliant** — Every `arm64-v8a` `.so` (`libstockfish_jni.so`, `libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) verified `0x4000` ELF-aligned and 16 KB zip-aligned for Android 15/16/17 devices.
- **Auto-Save & Continue Previous Game** — Unfinished games automatically persist and appear on Home for one-tap resumption.
- **4 Apex AI Profiles** — *Battery Saver*, *Balanced*, *Tournament Pro*, and *Grandmaster Max* with tappable `(i)` plain-English descriptions.
- **Automated Release Pipeline** — See [`.github/workflows/release.yml`](.github/workflows/release.yml) for automated unit tests, 16 KB alignment verification, APK/AAB builds, and `v*` GitHub Releases.

## 🧪 Running Tests & Building

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```
