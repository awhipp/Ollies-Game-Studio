# AGENTS.md

Guidance for AI coding agents and contributors working in **Ollie's Game Studio**.

## Purpose & Product Guardrails

Ollie's Game Studio is an offline, ad-free, paywall-free Android tablet app designed for a toddler. It provides a single horizontal-landscape hub hosting modular mini-games ("gamelets") behind a 3-second hold-to-unlock Parent Lock.

Keep these non-negotiable guardrails intact for every change:
- **100% offline**: Do not add `INTERNET` or other sensitive Android permissions, ads, analytics, tracking, accounts, or in-app web content. The sole allowed external link is the parent-only `ACTION_VIEW` browser link to GitHub Releases inside the unlocked Parent Settings pop-up (hidden whenever `isLocked == true`).
- **Toddler-safe UX**: Optimize for landscape tablet displays, large touch targets, crisp high-contrast visuals, and clear spoken audio labels.
- **Parent Lock integrity**: Never weaken or bypass the 3-second hold-to-unlock control or the `BackHandler` swallow when `isLocked == true`.
- **Sideload distribution**: This app is not distributed through the Play Store. APKs are published directly to GitHub Releases and sideloaded onto tablets.
- **Open-source CC0 assets**: Where possible, prefer lightweight open-source CC0 assets (bundled offline in `res/raw/` or `res/drawable/`) for efficiency and polish, and document source/license attribution in the repository. When suitable CC0 assets aren't readily available, keep offline procedural synthesis or vector artwork behind clean swappable interfaces.

## Repository Map

| Path | Responsibility |
| --- | --- |
| `app/src/main/java/com/example/MainActivity.kt` | Edge-to-edge setup, `sensorLandscape` activity host, immersive system-bar toggle, owns `StudioAudioEngine` lifecycle. |
| `app/src/main/java/com/example/ui/OlliesStudioApp.kt` | Top-level state wiring, `StudioSettingsDialog` host, and `AnimatedContent` transition between hub and active gamelet stage. |
| `app/src/main/java/com/example/ui/StudioViewModel.kt` | `StudioUiState` (`activeGameletId`, `isLocked`, `soundEffectsEnabled`, `voiceMode`) and state transitions. |
| `app/src/main/java/com/example/ui/hub/StudioHubScreen.kt` | 2-column `LazyVerticalGrid` hub and subtle parent Settings button (gamelets always open unlocked). |
| `app/src/main/java/com/example/ui/stage/GameletStageFrame.kt` | Shared wrapper for every gamelet: single persistent `68.dp` header bar, 3s hold-to-lock / hold-to-unlock, locked `BackHandler` swallow. |
| `app/src/main/java/com/example/ui/components/StudioSettingsDialog.kt` | Parent Settings pop-up: Sounds toggle, Voice mode cycle, app version, and external GitHub Releases link. |
| `app/src/main/java/com/example/ui/components/ToyComponents.kt` | Shared tactile UI primitives (`ToyBlockCard`, `ToyPillButton`, `holdToConfirm`, `HoldToLockButton`, `HoldToUnlockButton`, `SettingsIconButton`, `SparkleBurstOverlay`). |
| `app/src/main/java/com/example/ui/theme/` | Sunny Storybook Toybox palette (`Color.kt`), Material 3 theme (`Theme.kt`), `FredokaFontFamily` / `NunitoFontFamily` (`Type.kt`). |
| `app/src/main/java/com/example/audio/StudioAudioEngine.kt` | Toddler-paced `TextToSpeech` controller (`QUEUE_FLUSH` for rapid taps) paired with synthesized chimes. |
| `app/src/main/java/com/example/audio/PlayfulSoundSynth.kt` | Offline PCM marimba and playful chime synthesizer with cached pentatonic `AudioTrack` slots. |
| `app/src/main/java/com/example/audio/AnimalSoundSynth.kt` | Offline PCM animal sound synthesizer behind `AnimalSoundBackend` (swappable for CC0 `SoundPool` clips). |
| `app/src/main/java/com/example/gamelets/GameletContract.kt` | Plugin interfaces: `GameletDefinition`, `GameletAudioCallbacks`, `LearningCardItem`. |
| `app/src/main/java/com/example/gamelets/GameletRegistry.kt` | Central registry (`allGamelets`) automatically consumed by the hub and stage frame. |
| `app/src/main/java/com/example/gamelets/coloring/` | Coloring Studio screen and vector drawing templates. |
| `app/src/main/java/com/example/gamelets/learn/` | Animal Friends, Color Splash, Shape Playground, and reusable `TapToLearnGrid.kt`. |
| `app/src/main/java/com/example/gamelets/xylophone/` | Rainbow Xylophone screen, pure-Kotlin hit-testing/glissando tracker, and hub badge. |
| `app/src/main/java/com/example/gamelets/peekaboo/` | Peek-a-Boo Doors hide-and-seek screen, shuffle/reveal state logic, and hiding-spot illustrations. |
| `app/src/main/java/com/example/gamelets/bubbles/` | Bubble Pop sensory play screen, pure-Kotlin bubble drift/sway/giant-split simulation, and hub badge. |
| `app/src/main/java/com/example/gamelets/blocks/` | Block Tower build-and-topple screen, pure-Kotlin stacking/crash kinematics, and hub badge. |
| `app/src/main/java/com/example/gamelets/countingjar/` | Counting Jar 1–10 drop-and-count screen, pure-Kotlin slots/bounce/explicit-dump state, and hub badge. |
| `app/src/main/res/values/strings.xml` | All user-facing and spoken labels. |
| `app/src/test/` | JVM unit tests and Robolectric tests (`robolectric.properties` pins `sdk=36`). |
| `gradle/libs.versions.toml` | Centralized dependency and plugin version catalog. |
| `.github/actions/setup-android/action.yml` | Shared composite action for JDK 21, Gradle, and conditional Android SDK 37 setup. |
| `.github/workflows/ci.yml` | PR and manual validation (`build-and-test` required check, with docs-only fast path). |
| `.github/workflows/release.yml` | Automated `main` verification (`testDebugUnitTest`, `lintDebug`, `assembleRelease`) and signed GitHub Release publishing. |

## Adding a New Gamelet

1. Create a package under `app/src/main/java/com/example/gamelets/<name>/`.
2. Add user-facing and spoken string resources to `app/src/main/res/values/strings.xml`.
3. Implement the composable screen taking `audio: GameletAudioCallbacks` (do not instantiate `StudioAudioEngine` or `TextToSpeech` directly).
   - For tap-to-hear packs (e.g., Numbers, Vehicles, ABCs), reuse `TapToLearnGrid` and `LearningCardItem`.
4. Add one `GameletDefinition` entry to `GameletRegistry.allGamelets` — the Studio Hub grid, Parent Lock stage frame, immersive mode, and shared audio automatically pick it up.
5. Add descriptive `Modifier.testTag(...)` markers on interactive elements and cover state/logic with unit or Robolectric tests in `app/src/test/`.

## Build & Test Commands

```bash
# Run local unit + Robolectric tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build debug APK (uses standard auto-generated debug keystore)
./gradlew assembleDebug

# Build release APK locally (unsigned unless KEYSTORE_PATH/STORE_PASSWORD/KEY_PASSWORD are set)
./gradlew -PversionCode=1 -PversionName=0.1.0 assembleRelease
```

## Toolchain & Known Quirks

- **Stack**: JDK 21, Gradle 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, configuration cache and build cache enabled, `android.nonTransitiveRClass=true`.
- **SDK levels**:
  - `minSdk = 24` (Android 7.0+).
  - **`targetSdk = 35` (Android 15) is intentional**: targeting API 36+ causes Android 16/17 tablets (`sw >= 600dp`) to ignore `android:screenOrientation="sensorLandscape"` (and API 37 removes the opt-out). Do **not** raise `targetSdk` above `35` unless layouts are explicitly updated and verified for portrait/adaptive orientations.
  - `compileSdk = 37` is kept so current AndroidX/Compose dependencies compile cleanly. Ensure `platforms;android-37.0`, `build-tools;36.0.0` (AGP 9.1.1 default), and `build-tools;37.0.0` are installed in the SDK.
- **Robolectric**: `app/src/test/resources/robolectric.properties` pins `sdk=36` because Robolectric `4.16.1` does not yet support API 37.
- **Identity (do not change casually)**: `namespace = "com.example"` and `applicationId = "com.aistudio.olliesgamestudio.kqxjmv"`. Changing `applicationId` breaks in-place updates on tablets that already have the app installed; ask the user before renaming.
- **Legacy AI Studio leftovers**: Unused plugins (`google-services`, `secrets`, `google-devtools-ksp`), commented dependencies in `app/build.gradle.kts`, `Theme.MyApplication`, unused `colors.xml` entries, `.env.example`, and `metadata.json` remain from the original export. Leave unrelated cleanup for dedicated PRs.

## Branching, PR, Versioning & Release Workflow

1. **Always use a feature branch** branched from latest `main`:
   - `feat/<short-name>` for new features/gamelets
   - `fix/<short-name>` for bug fixes
   - `chore/<short-name>` for tooling, CI, or maintenance
   - `docs/<short-name>` for documentation
   - Never commit or push directly to `main`.
2. **Commits**: Use Conventional Commits (e.g., `feat(gamelets): add numbers pack`, `fix(coloring): preserve strokes on undo`, `chore(ci): update gradle action`).
3. **Pull requests**: Open a PR targeting `main`. The `build-and-test` GitHub Actions check must pass before merging. Head branches are automatically deleted on merge.
4. **Automated releases & versioning**:
   - Every merge/push to `main` runs `.github/workflows/release.yml`.
   - Versions are derived automatically from the workflow run number: `versionCode = <run_number>`, `versionName = 0.1.<run_number>`, Git tag `v0.1.<run_number>`.
   - Releases are signed with a persistent self-signed keystore stored in GitHub Actions Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) so tablets update in place.
   - Artifacts published to GitHub Releases: `ollies-game-studio-v0.1.<run_number>.apk` and `SHA256SUMS.txt`.
5. **Secrets & scope hygiene**:
   - Never commit keystores (`*.jks`, `*.keystore`), `.env`, `google-services.json`, APKs, or AABs.
   - Keep changes minimal and scoped to the task; avoid unrelated refactors or renames in feature PRs.
