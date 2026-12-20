# ♟️ Apex Chess — Offline On-Device Android Chess Suite

**Apex Chess** (`com.apexchess.app`) is a 100% offline, subscription-free Android chess application built with **Jetpack Compose**, **Apple/macOS-inspired Liquid Glass chrome**, bespoke animated vector artwork, **inbuilt mobile Voice TTS**, **piece-signature flagship LRA haptics**, **44.1 kHz Staunton wood acoustics**, and a native **ARM64 NEON + DotProd** Stockfish C++17 NNUE neural chess engine (**Apex AI**).

This repository (`isharax9/apex-chess-android`) is the Android application module integrated as the `android/` submodule of the parent engine monorepo **[`isharax9/chess`](https://github.com/isharax9/chess)** (see the parent repo README for a deep dive into the C++17 NNUE neural engine architecture & upstream Stockfish sync history).

- **Zero internet required** — All 20 bots, 9-level customizable Coach sessions, inbuilt Phone Voice TTS, 126+ tactical puzzles, 13 interactive lessons, Game Review, Analysis Lab, and JSON/PGN Backups run completely on-device.
- **Android 15 / 16 / 17 Ready** — 100% **16 KB ELF page-size aligned** (`0x4000` across every `arm64-v8a` shared library) and 16 KB zip-aligned, with flagship X-axis LRA haptic compositions calibrated directly on Samsung Galaxy S26 Ultra (`SM-S948B`).

---

## 📋 Release Changelog

### `v1.3.1` *(2026-12-21)* — Readable Hints, Uncut Scrollable Coach Advice & Airtight TTS Lifecycle *(Latest)*
- **Larger, High-Contrast Bot Game Hints**: Upgraded Bot-mode in-game hints from `labelSmall` to crisp `14.5sp` white text with a lightbulb icon inside a fixed-height scrollable banner (0px board shift) and tap-to-expand dialog.
- **Full, Never-Cut-Off Coach Advice & Game Review Explanations**: Removed `...` truncation across **Game Review**, **Live Coaching Sessions**, **Lessons**, and **Puzzles** — all Coach bubbles now scroll smoothly inside fixed-height cards and tap to open a full-text **Coach Advice** dialog.
- **Airtight TTS Stop & Muted Default**:
  - Default TTS settings (`coachVoiceEnabled` and `announceMovesEnabled`) are now **muted (`false`) by default** in Settings.
  - Instantly stops active TTS speech on Back navigation, tab switching, screen disposal (`PlayScreen`, `LessonPlayScreen`, `PuzzleSolveScreen`, `SettingsScreen`), app backgrounding (`onPause` / `onStop`), and toggling TTS off—preventing queued/async speech from leaking across windows.
- **Cleaner Learn Path**: Removed the duplicate featured Eval Bar card from Learn and placed the **Quick Guide** right inside Lesson `0. How the Eval Bar Works`.

### `v1.3.0` *(2026-12-20)* — One-Tap Backup & Restore, Interactive Eval Bar Tutorial, Multi-Bot Home Showcase & 9-Level Custom Coach
- **One-Tap Backup & Restore (JSON / PGN)** in Settings (`BackupManager`):
  - **Backup JSON**: Exports your complete local profile, Elo ratings, daily streak, bot crowns, puzzle & lesson progress, unlocked awards, settings, and every game (with full move-by-move reviews) via Android's native file picker—zero storage permissions required.
  - **Restore JSON**: Atomically validates and restores a saved Apex Chess backup with full foreign-key remapping and corrupt-file protection.
  - **Export All Games (`.pgn`)**: Exports your full game archive as a standard multi-game `.pgn` file.
- **Interactive Eval Bar Tutorial + Illustrated Quick Guide Sheet** inside Learn Lesson `0. How the Eval Bar Works`:
  - **Hands-On Lesson** (`lesson_00_eval_bar`): 4 interactive steps with a live animated `HorizontalEvalBar` reacting in real time as you play an opening push (`0.00 → +0.30`), win a Bishop (`+3.20`), capture a Queen (`+9.00`), and deliver forced Checkmate (`M1`).
  - **Illustrated Quick Visual Guide Sheet** (`EvalBarQuickGuideSheet`): Built directly into Lesson `0` via the header **Guide** chip and bottom **Quick Guide** button—plain-English 30-second cheat sheet with live visual bars for Dead Even (`0.00`), White Advantage (`+3.20`), Black Advantage (`-5.00`), Forced Mate (`M2`), and piece point values.
- **Animated Multi-Bot Showcase on Home**:
  - Replaced the single last-played bot icon on Home's **Play Bots** card with `AnimatedBotsShowcaseIllustration`—a smooth 3-portrait fanned carousel cycling through illustrated bots across all 5 tiers (`"20 AI Players"`).
- **Expanded 9-Level & Customizable Coaching Sessions** (`CoachSessionSetupSheet`):
  - Expanded **Play with Coach** from 4 fixed presets to **9 full-ladder tiers** (`Beginner 250`, `Novice 550`, `Casual 850`, `Intermediate 1150`, `Club 1400`, `Advanced 1700`, `Master 2050`, `Grandmaster 2600`, `Apex Max 3400+`).
  - Added full **Customize Coaching Session** setup sheet (accessible from Home, More, and Bots): pick any of the 9 levels, choose **Play As** (`White` / `Random` / `Black`), **Clock** (`Unlimited` / `10 min` / `15 | 10` / `5 min`), and **Coaching Style** (`Full Guidance`, `Balanced Coach`, `Challenge Mode`).

### `v1.2.1` *(2026-12-20)* — Genuine Distinct TTS Voices & Zero-Jitter Board Layout
- **Eliminated Duplicate / Fallback TTS Voices**: Filtered out uninstalled Android TTS catalog placeholders (`KEY_FEATURE_NOT_INSTALLED` / `notInstalled`) and bare locale aliases that silently fell back to the single default voice, leaving only genuinely installed, distinct offline US & UK voices with friendly names (`US · Aria`, `US · Maya`, `US · Leo`, `US · Noah`, `UK · Sophie`, `UK · Arthur`, etc.).
- **Zero-Jitter Board Stability**: Locked fixed header heights across Coach mode (`136.dp`), Bot/OTB Hint & Quip bar (`54.dp`), Puzzles (`78.dp`), and Lessons (`86.dp`) so the chessboard never moves vertically when Coach bubbles, hints, or action buttons appear.

### `v1.2.0` *(2026-12-20)* — Native Phone Voice TTS, Piece-by-Piece Flagship LRA Haptics & 44.1 kHz Staunton Acoustics
- **Inbuilt Mobile Voice TTS & Live Move Announcer**:
  - Added Android 11–17 `<queries>` TTS service discovery (`android.intent.action.TTS_SERVICE`) for reactive on-device engine & voice enumeration.
  - **Phone Natural** default preset (`1.00x` speed, `1.00x` pitch) preserves pure neural timbre with zero pitch distortion, plus **Warm Mentor**, **Crisp Analyst**, **Calm Master**, speed/pitch sliders, engine picker, and system **Phone Voices** shortcut.
  - **Spoken Move & Game Announcements** (`ChessSpeechFormatter`) calls out moves, captures, en passant, castling, promotions, checks, checkmates, and puzzle solves in natural English, alongside spoken Coach commentary and Lesson tips.
- **Piece-Signature Flagship LRA Haptic Engine (`ChessHapticsEngine`)**:
  - Hardware-calibrated on Samsung Galaxy S26 Ultra's flagship X-axis LRA (`8/8` hardware primitives: `TICK`, `LOW_TICK`, `CLICK`, `THUD`, `SPIN`, `QUICK_RISE`, `SLOW_RISE`, `QUICK_FALL` via `VibrationAttributes.USAGE_TOUCH`, with amplitude-waveform fallback for older phones).
  - **Unique physical weight & rhythm for every chess piece** across pickup, square-crossing drag detents, and landing:
    - ♙ **Pawn**: Light ivory tap & brisk two-beat opening stride.
    - ♘ **Knight**: Unmistakable 3-beat equine L-gallop (`TICK → LOW_TICK → CLICK`).
    - ♗ **Bishop**: Silky diagonal tuck & swift satin long-diagonal sniper glide.
    - ♖ **Rook**: Solid stone fortress drop & heavy rolling sweep ending in a deep LRA `THUD`.
    - ♕ **Queen**: Commanding `QUICK_RISE` regal surge + crisp sovereign double-lock.
    - ♔ **King**: Heaviest weighted monolith `THUD` + dignified settle.
  - **Tactical Choreography**: Mass-weighted Captures, En Passant swipe, two-piece Kingside/Queenside Castling, ascending Promotion burst, triple-beat Check heartbeat, Checkmate crescendo, and Illegal move refusal.
  - **Sound & Piece Haptics Studio** in Settings: Live motor hardware badge, 3-tier Haptic Strength (`Subtle` / `Balanced` / `Pro Crisp`), and interactive tap-to-feel bench for all 6 pieces and 5 tactical events.
- **44.1 kHz Physical-Modeling Staunton Wood Acoustics**: Upgraded `SoundEffectsPlayer` from 22.05 kHz sine waves to 44.1 kHz coupled board-cavity & hardwood contact transient synthesis per piece.
- **Board Themes & Profile Polish**: Dedicated **Board Themes & Notation** screen, lifelike illustrated portraits for all 20 bots, and custom **Profile Photo** upload.

### `v1.1.0` *(2026-12-20)* — Full Coaching Session, 3-Stage Game Review & 120Hz Motion
- Dual-bubble Live Coaching Session, 6-toggle Coach Settings sheet, horizontal evaluation bar, live suggestion & opponent threat arrows, progressive 3-step hints, refutation previews, 3-Stage Game Review with Opening/Middlegame/Endgame skill meters, Retry Mistakes drills, 120Hz piece lift arc, and 90° L-shaped Knight arrows.

### `v1.0.0` *(2026-12-20)* — Initial Signed Offline Android Release
- Native ARM64 NEON + DotProd Stockfish C++17 JNI engine (**Apex AI**), 16 KB ELF alignment (`0x4000`), 4 consumer-friendly AI profiles, 20 adaptive bots (`250–3400+` Elo), Auto-Save & Continue Previous Game, 126+ puzzles, 12 lessons, local Elo ratings, 15 3D unlockable awards, and automated GitHub Actions release CI/CD.

---

## 📱 Live Screenshots (Samsung Galaxy S26 Ultra)

### Play Bots & 9-Level Custom Coach, Interactive Eval Bar Tutorial & Quick Visual Guide (`v1.3.0`)

| 20 Lifelike Bots & 9-Level Coach | Customize Coaching Session | Lesson 0 · How the Eval Bar Works |
| :---: | :---: | :---: |
| <img src="docs/screenshots/12_bots.png" width="250" alt="20 Lifelike Bots and 9-Level Coach"/> | <img src="docs/screenshots/19_coach_customizer.png" width="250" alt="Customize Coaching Session Sheet"/> | <img src="docs/screenshots/20_learn_eval_bar.png" width="250" alt="Lesson 0 Interactive Eval Bar Tutorial"/> |

| Eval Bar Quick Visual Guide | Inbuilt Phone Voice TTS & LRA Studio | Piece Haptics Studio & Backup/Restore |
| :---: | :---: | :---: |
| <img src="docs/screenshots/21_eval_bar_guide.png" width="250" alt="Illustrated Eval Bar Quick Guide Sheet"/> | <img src="docs/screenshots/22_voice_tts_settings.png" width="250" alt="Inbuilt Phone Voice TTS Settings"/> | <img src="docs/screenshots/23_haptics_backup_settings.png" width="250" alt="Piece Haptics Studio and Backup Restore JSON PGN"/> |

### Home Hub, Interactive Ratings, Live Board & Board Themes

| Home Hub & Continue Game | Interactive Rating Detail | Live Matte-Dark Board |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01_home.png" width="250" alt="Home Hub with Liquid Glass & Continue Game"/> | <img src="docs/screenshots/02_rating_detail.png" width="250" alt="Interactive Rating Detail Sheet"/> | <img src="docs/screenshots/03_play_board_active.png" width="250" alt="Live Match Board"/> |

| Board Themes & Notation | Tactical Puzzles Path | Searchable Game History |
| :---: | :---: | :---: |
| <img src="docs/screenshots/24_board_themes.png" width="250" alt="Board Themes and Notation Settings"/> | <img src="docs/screenshots/05_puzzles_path.png" width="250" alt="Puzzles Winding Path"/> | <img src="docs/screenshots/07_review_hub.png" width="250" alt="Game History & Review Hub"/> |

### Live Coaching Session, 3-Stage Game Review & Analysis Lab

| Live Coaching Session | 6-Toggle Coach Settings | 3-Stage Review Summary & Skills |
| :---: | :---: | :---: |
| <img src="docs/screenshots/14_coach_session.png" width="250" alt="Live Coaching Session"/> | <img src="docs/screenshots/15_coach_settings.png" width="250" alt="Coach Settings Sheet"/> | <img src="docs/screenshots/16_review_summary.png" width="250" alt="Game Review Summary with Skills"/> |

| Guided Walkthrough & Skill Meter | One-Tap Jump to Analysis (L-Arrows) | Profile & 3D Awards |
| :---: | :---: | :---: |
| <img src="docs/screenshots/17_review_walkthrough.png" width="250" alt="Guided Game Review Walkthrough"/> | <img src="docs/screenshots/18_analysis_jump.png" width="250" alt="Analysis Lab with 90-degree Knight Arrows"/> | <img src="docs/screenshots/09_profile_awards.png" width="250" alt="Profile and 3D Embossed Awards"/> |

### 4 Friendly Apex AI Engine Profiles

| 4 Apex AI Engine Profiles | Tap `(i)` Profile Info Dialog |
| :---: | :---: |
| <img src="docs/screenshots/10_settings_ai_profiles.png" width="250" alt="4 Apex AI Engine Profiles"/> | <img src="docs/screenshots/11_ai_profile_info.png" width="250" alt="Tournament Pro Info Dialog"/> |

---

## ✨ Key Features

- **Apple / macOS Liquid Glass Chrome & Tactile Depth UI**: Frosted top bar & bottom navigation dock with sliding lens indicator, directional studio gradients, spring press physics, 3D extruded CTA buttons, animated multi-bot showcase on Home, custom profile photo upload, and 4 Board Themes (*Classic Emerald*, *Ocean Slate*, *Warm Walnut*, *Midnight Obsidian*).
- **Auto-Save & Continue Previous Game**: Every move auto-saves to DataStore and surfaces a highlighted **Continue Previous Game** card on Home to resume your exact position, clocks, and turn immediately.
- **20 Adaptive Apex AI Opponents (`250 – 3400+` Elo)**: 5 tiers (*Novice*, *Casual*, *Club*, *Master*, *Grandmaster & Apex AI*), bespoke illustrated portraits, distinct playstyles, live quips, trophy crowns, and Bullet / Blitz / Rapid / Unlimited clocks.
- **9-Level Customizable Coaching Sessions (Unlimited & Free)**: Real-time move classification badges (`Brilliant`, `Great`, `Best`, `Inaccuracy`, `Mistake`, `Blunder`), deterministic tactical motif explanations, 3-step progressive hints (*Idea → Piece → Exact Move*), threat & suggestion arrows, refutation previews, unlimited takebacks, and full session customization (*Level*, *Side*, *Clock*, *Guidance Style*).
- **Inbuilt Mobile Voice TTS & Live Move Announcer**: Uses your phone's installed offline neural voices to announce moves, checks, checkmates, Coach tips, and Lesson guidance cleanly.
- **Piece-Signature Flagship LRA Haptics & 44.1 kHz Staunton Wood Sound**: Unique hardware LRA waveforms and physically modeled wood acoustics for all 6 chess pieces and tactical events, testable in Settings' **Sound & Piece Haptics Studio**.
- **Full On-Device Game Review & Retry Mistakes**: WDL-calibrated Accuracy %, estimated performance Elo, interactive Advantage Graph, Opening/Middlegame/Endgame skill meters, best-line previews, PGN import/export, and interactive **Retry Mistakes** drills.
- **126+ Curated Puzzles, Daily Puzzle & "My Mistakes"**: Winding Wood → Master rank path (`400–2210` Elo), deterministic Daily Puzzle, personal puzzles mined automatically from your own reviewed games, and Apex AI alternate-win verification.
- **13 Interactive Guided Lessons & Eval Bar Tutorial**: Isometric diamond stepping-stone path led by the hands-on **How the Eval Bar Works** interactive lesson + **Illustrated Quick Visual Guide Sheet**.
- **One-Tap Backup & Restore (JSON / PGN)**: Save or restore your complete profile, Elo ratings, awards, bot trophies, settings, and reviewed games via Android's system file picker, or export all games as a `.pgn` archive.
- **4 Friendly Apex AI Engine Profiles**: *Battery Saver*, *Balanced*, *Tournament Pro*, and *Grandmaster Max* with plain-English `(i)` info dialogs.

---

## 🏗️ Architecture & Tech Stack

| Layer | Technology |
| :--- | :--- |
| **UI & Design System** | Jetpack Compose (Material 3), Custom Canvas Vector Art & 120Hz Animations, Navigation Compose |
| **Native Chess Core** | Official Stockfish C++17 + JNI (`libstockfish_jni.so`), NDK `r27c` (`27.3.13750724`), CMake `3.31.6`, NEON + DotProd (`arm64-v8a`), SSE4.1 (`x86_64`), **16 KB ELF Page Alignment (`-Wl,-z,max-page-size=16384`)** |
| **Rules & Domain** | Pure-Kotlin FIDE `MoveGenerator` (Perft-verified), FEN/PGN/SAN + Figurine SAN codecs, ECO Opening Book, Offline `TacticalDetector` & `CoachEngine`, WDL `GameReviewPipeline`, `PuzzleEngine`, `ProgressionEngine` |
| **Audio, Voice & Haptics** | 44.1 kHz Procedural Staunton Wood PCM Synthesizer, Hardware-Adaptive `ChessHapticsEngine` (`VibrationEffect.Composition` 8/8 LRA Primitives + Waveform Fallback), Native On-Device Android `TextToSpeech` + `ChessSpeechFormatter` |
| **Persistence & Backup** | Room SQLite (`v2` with lossless `MIGRATION_1_2`), Jetpack DataStore (`1.1.4`, 16 KB aligned), `BackupManager` (SAF JSON full archive & multi-game PGN export) |
| **Testing** | 29 JVM unit tests (`PerftTest`, `FenPgnSanTest`, `DomainEnginesTest`, `GameSkillsAnalyzerTest`, `ProgressionAndContentTest`, `AudioAndHapticsTest`, `BackupManagerTest`) + On-Device Hardware Instrumentation tests (`StockfishJniTest`, `S26UltraHardwareAudioHapticsTest`) |

---

## 🛠️ Building & Installing Locally

> **Note:** This module compiles the C++17 engine sources from `../src` in the parent monorepo. Clone via the parent repo with `--recurse-submodules`:

```bash
git clone --recurse-submodules https://github.com/isharax9/chess.git
cd chess
```

### Prerequisites
- **JDK 17**
- **Android SDK 35**, **NDK `27.3.13750724`**, **CMake `3.31.6`**

### One-Command Build, Install & Launch on Any Connected Phone
```bash
# Auto-detects connected USB/Wi-Fi device (or specify ANDROID_SERIAL=<device-id>)
./scripts/install.sh
```

### Direct In-Place Install (Preserves Existing App Data)
```bash
adb install -r android/app/build/outputs/apk/release/app-release.apk && \
adb shell am start -n com.apexchess.app/.MainActivity
```

### Run Unit Tests & Build APKs Manually
```bash
cd android
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

---

## 🚀 Automated CI/CD Pipeline

- **Submodule Workflow**: [`.github/workflows/release.yml`](.github/workflows/release.yml)
- **Parent Release Workflow**: [`isharax9/chess/.github/workflows/android-release.yml`](https://github.com/isharax9/chess/blob/master/.github/workflows/android-release.yml)
- Runs all 29 JVM unit tests, builds Debug/Signed Release APK & Play Store AAB, verifies **16 KB ELF alignment (`0x4000`)** on every `arm64-v8a` `.so`, and publishes GitHub Releases automatically on `v*` tags.

---

## 📄 License

Apex Chess's native chess engine core is powered by official Stockfish under the **GNU General Public License v3.0 (GPLv3)**. See the parent repository's [`Copying.txt`](https://github.com/isharax9/chess/blob/master/Copying.txt) for full license terms.
