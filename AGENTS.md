# AGENTS.md

Guidance for AI coding agents and contributors working in **Ollie's Game Studio**.

## Purpose & Product Guardrails

Ollie's Game Studio is an offline, ad-free, paywall-free Android tablet app designed for a toddler. It provides a single horizontal-landscape hub hosting modular mini-games ("gamelets") behind a 3-second hold-to-unlock Parent Lock.

Keep these non-negotiable guardrails intact for every change:
- **100% offline**: Do not add `INTERNET` or other sensitive Android permissions, ads, analytics, tracking, accounts, or in-app web content. The sole allowed external link is the parent-only `ACTION_VIEW` browser link to GitHub Releases inside the unlocked Parent Settings pop-up (hidden whenever `isLocked == true`). Local persistence uses `SharedPreferences` only.
- **Toddler-safe UX**: Optimize for landscape tablet displays, large touch targets, crisp high-contrast visuals, and clear spoken audio labels.
- **Parent Lock integrity**: Never weaken or bypass the 3-second hold-to-unlock control or the `BackHandler` swallow when `isLocked == true`.
- **Sideload distribution**: This app is not distributed through the Play Store. APKs are published directly to GitHub Releases and sideloaded onto tablets.
- **Open-source CC0 assets**: Where possible, prefer lightweight open-source CC0 assets (bundled offline in `res/raw/` or `res/drawable/`) for efficiency and polish, and document source/license attribution in the repository. When suitable CC0 assets aren't readily available, keep offline procedural synthesis or vector artwork behind clean swappable interfaces.

### Audio Restraint & TTS Policy

- **Keep TTS to a minimum (default to zero speech)**: Only add TTS where spoken words clearly make learning sense (educational vocabulary or counting). For sensory, rhythm, physics, and tactile gamelets — and for repeated placement/fill actions — default to synthesized sound effects, musical notes, or animal sounds instead of speech.
- **Reserve TTS for educational vocabulary & counting**: Use speech for learning-pack labels (Animals, Colors, Shapes), alphabet letters and their words, animal names in Peek-a-Boo, spoken numbers during counting-focused play (Bubble Pop, Counting Jar), color/template selection in art pickers (speak on palette pick, not on every stroke, fill, or peg tap), and parent-only Settings voice previews (`Voice On` / `Voice Off`).
- **No action or navigation chatter**: Do **not** announce gamelet titles on open, lock/unlock transitions, or action buttons/events (`Dump!`, `Crash!`, `Hide Again!`, `Clear`, `Eraser`, `So tall!`, `Big pop!`, `Blank`). Use distinct synthesized sound effects (`playEffect` / `playNote`) instead.
- **Keep spoken labels bare and crisp**: Say `"Cow"` + moo, not `"Peek-a-boo! Cow!"`. Say `"Ten"`, not `"Ten! Yay!"`.
- **Separate display text from phonetic speech overrides**: Never put phonetic respellings (such as `"Dyno"` or `"die-noh"`) in visible UI or TalkBack `strings.xml` labels. Keep display strings natural (e.g., `"Dino"`), apply English-guarded overrides strictly in `SpeechPronunciation.kt` inside the speech layer, and audition new short nouns, abbreviations, or homographs on the target offline TTS voice.
- **No silent number wraparound**: Never fall back to `"One"` for counts outside `1..10`; use `formatCountForSpeech(resources, count)` from `NumberWordRes.kt` so endless counting speaks `"11"`, `"12"`, etc. cleanly.
- **Independent mute controls**: Changing `voiceMode` to `VoiceMode.OFF` must only stop/cancel pending speech — never stop sound-effect animal sounds when `soundEffectsEnabled == true`.

### Toddler Gamelet Feel & Physics

- **High visual prominence**: Foreground interactive targets (bubbles, blocks, jar items) must use saturated fills, crisp `InkNavy` outlines, and strong contrast against backdrop gradients — avoid faint, translucent shapes on pale cream backgrounds.
- **Endless & forgiving play by default**: Prefer endless, zero-penalty loops (e.g., Bubble Pop and Counting Jar both count endlessly past 10). Only enforce a fixed cap when pedagogically core and document it clearly.
- **Real pure-Kotlin physics over scripted tweens**: For stacking, dropping, tumbling, and container gamelets, write compact, deterministic pure-Kotlin fixed-timestep physics (`1/120s` substeps, zero external physics dependencies, zero timer/fail pressure for toddlers) so toys balance, tilt, jostle, and pour naturally.
- **Per-entity state for customizable toys**: When a gamelet offers item/style pickers (like Counting Jar's Stars / Marbles / Ducks), store the style on each spawned entity so toddlers can **mix and match** freely without retroactively transforming already-placed items.
- **Touch & Canvas hygiene**: Never key `pointerInput` on mutable tool state (e.g., active color/brush width) — read latest values with `rememberUpdatedState` at gesture start so multi-touch taps never discard live strokes. Avoid per-drag `O(n²)` `toList()` copies and scale brush strokes with `dp`, not raw `px`.

## Repository Map

| Path | Responsibility |
| --- | --- |
| `app/src/main/java/com/example/MainActivity.kt` | Edge-to-edge setup, `sensorLandscape` activity host, immersive system-bar toggle, owns `StudioAudioEngine` lifecycle and `SharedPreferencesStudioStore`. |
| `app/src/main/java/com/example/ui/OlliesStudioApp.kt` | Top-level state wiring, `StudioSettingsDialog` host, and `AnimatedContent` transition between hub and active gamelet stage (SFX-only open/lock/unlock). |
| `app/src/main/java/com/example/ui/StudioPreferences.kt` | Offline `SharedPreferences` persistence store for `soundEffectsEnabled`, `voiceMode`, `favoriteGameletIds`, and ordered `recentGameletIds` (zero permissions). |
| `app/src/main/java/com/example/ui/StudioViewModel.kt` | `StudioUiState` (`activeGameletId`, `isLocked`, `soundEffectsEnabled`, `voiceMode`, `selectedHubFilter`, `favoriteGameletIds`, `recentGameletIds`) and state transitions with optional persistence store. |
| `app/src/main/java/com/example/ui/hub/StudioHubCatalog.kt` | Pure-Kotlin Studio Hub filtering, category grouping, favorite toggling, recent ordering (`MAX_RECENT_GAMELETS = 6`), scroll-anchor resolution (`HUB_HEADER_ITEM_KEY` at index 0), and stale-ID pruning helpers. |
| `app/src/main/java/com/example/ui/hub/StudioHubScreen.kt` | Scrollable fixed 3-column `LazyVerticalGrid` hub with big visual-first toddler tiles, flat unfiltered `All` grid, scrollable header + filter chips (`All`, `Favorites`, `Recent`, 4 `GameletCategory` tabs) that collapse into a floating top-center tray toggle once scrolled past, warm empty states, non-parent-gated card Favorite stars, and subtle parent Settings button. |
| `app/src/main/java/com/example/ui/stage/GameletStageFrame.kt` | Shared wrapper for every gamelet: full-bleed `clipToBounds()` stage container under a hidden-by-default floating `68.dp` header overlay toggled via a top-center pull-tab, 3s hold-to-lock / hold-to-unlock (auto-collapsing on lock), and locked `BackHandler` swallow. |
| `app/src/main/java/com/example/ui/components/StudioSettingsDialog.kt` | Parent Settings pop-up: Sounds toggle, `Voice On` / `Voice Off` toggle, plain-text offline voice helper tip, app version, and external GitHub Releases link. |
| `app/src/main/java/com/example/ui/components/ToyComponents.kt` | Shared tactile UI primitives (`ToyBlockCard` with optional `contentDescription`, `ToyPillButton`, `holdToConfirm`, `HoldToLockButton`, `HoldToUnlockButton`, `SettingsIconButton`, `SparkleBurstOverlay`). |
| `app/src/main/java/com/example/ui/theme/` | Sunny Storybook Toybox palette (`Color.kt`), Material 3 theme (`Theme.kt`), `FredokaFontFamily` / `NunitoFontFamily` (`Type.kt`). |
| `app/src/main/java/com/example/audio/StudioAudioEngine.kt` | Natural-paced offline `TextToSpeech` controller (`VoiceMode.ON`/`OFF`, `1.0f` rate/pitch, `QUEUE_FLUSH` for rapid taps) paired with synthesized chimes, drum kit (`playDrum`), animal sounds, and `speakItemWithSound` (speech, then an `ItemSound`). |
| `app/src/main/java/com/example/audio/TtsVoiceSelector.kt` | Pure-Kotlin offline TTS voice selector filtering out network-required and `notInstalled` voices and ranking by locale (`en_US` > other `en` > device default), quality, latency, and name. |
| `app/src/main/java/com/example/audio/SpeechPronunciation.kt` | Pure-Kotlin English-guarded speech-only pronunciation override map (keeps display and TalkBack labels untouched in `strings.xml`). |
| `app/src/main/java/com/example/audio/PlayfulSoundSynth.kt` | Offline PCM marimba, drum kit (`DrumInstrument`, ordinal-indexed `Array<AudioTrack?>`), and playful chime synthesizer with cached pentatonic note slots and LRU-capped static `AudioTrack` slots (`MAX_CACHED_EFFECT_TRACKS = 8`) for frequent SFX (`POP`, `BLOCK_DROP`, `UNDO`, `SPARKLE`, `BOING`, `WATER_SPRINKLE`, `TRAIN_CHOO`, `BUS_HONK`, `FIRE_TRUCK_BELL`, `CROSSING_DING`, `CHOMP`, `SWITCH_CLICK`, `DOORBELL_CHIME`, `GEAR_CLICK`, `ZIPPER_ZIP`, `LATCH_SNAP`). |
| `app/src/main/java/com/example/audio/AnimalSoundSynth.kt` | Offline PCM animal and alphabet-object sound synthesizer behind `AnimalSoundBackend` (swappable for CC0 `SoundPool` clips). |
| `app/src/main/java/com/example/gamelets/GameletContract.kt` | Plugin interfaces: `GameletCategory`, `GameletDefinition`, `GameletAudioCallbacks`, `LearningCardItem`. |
| `app/src/main/java/com/example/gamelets/GameletRegistry.kt` | Central registry (`allGamelets`, 27 gamelets across 4 categories — 6 or 7 each) automatically consumed by the hub and stage frame. |
| `app/src/main/java/com/example/gamelets/FrameTicker.kt` | Shared `LaunchFrameTicker` composable with uniform `0.05f` clamped `dtSec` for animated/physics gamelets. |
| `app/src/main/java/com/example/gamelets/NumberWordRes.kt` | Shared `numberWordResIdOrNull` (1–10) and `formatCountForSpeech` (endless decimal speech for 11+). |
| `app/src/main/java/com/example/gamelets/coloring/` | Coloring Studio screen (dp-scaled brushes, multi-touch-safe live stroke list, SFX-only Eraser/Clear/Blank) and vector drawing templates. |
| `app/src/main/java/com/example/gamelets/learn/` | Animal Friends, Color Splash, Shape Playground, and reusable `TapToLearnGrid.kt`. |
| `app/src/main/java/com/example/gamelets/xylophone/` | Rainbow Xylophone screen, pure-Kotlin hit-testing/glissando tracker, and hub badge. |
| `app/src/main/java/com/example/gamelets/peekaboo/` | Peek-a-Boo Doors hide-and-seek screen (name + animal sound only, SFX-only Hide Again!), shuffle/reveal state logic, and hiding-spot illustrations. |
| `app/src/main/java/com/example/gamelets/bubbles/` | Bubble Pop sensory play screen (prominent high-contrast bubbles, endless counting + badge, giant split), simulation state, and hub badge. |
| `app/src/main/java/com/example/gamelets/blocks/` | Block Tower screen, `BlockTowerPhysics.kt` pure-Kotlin 2D rigid-body engine (convex SAT + 2-point clipping + Tetris compound shapes), dropper/Next preview state, and hub badge. |
| `app/src/main/java/com/example/gamelets/countingjar/` | Counting Jar 1–10 screen, pure-Kotlin circle physics + tilted pouring + per-item mix-and-match (`Stars`/`Marbles`/`Ducks`), and hub badge. |
| `app/src/main/java/com/example/gamelets/popup/` | Pop-Up Crank Toy screen (tap/spin crank buildup, ascending pentatonic melody, `BOING` reveal reusing animals + Dino/Star/Owl, SFX-only Tuck Back In!), pure-Kotlin state/drag tracker, and vector art. |
| `app/src/main/java/com/example/gamelets/garden/` | Garden Grow screen (5 soil mounds, Seed → Rain → Sun → Bloom via direct taps or tool cards, rising pentatonic chimes, SFX-only Fresh Garden), pure-Kotlin stage state machine, and vector art. |
| `app/src/main/java/com/example/gamelets/stickers/` | Silly Sticker Scene digital felt board (4 backdrops, 15 stickers reusing animals/dino/star/sun/cloud, tap-to-stamp, forgiving drag, z-order bounce, undo/one-tap clear, `MAX_STICKERS = 30` hard cap), pure-Kotlin state, and vector art. |
| `app/src/main/java/com/example/gamelets/minitown/` | Beep-Beep Track / Mini Town (looping arc-length LUT wooden track/road, Train/Bus/Fire Truck with offline SFX, Go!/Honk!/Cruise controls, 5 clickable scenery landmarks reusing barn cow & pond duck), pure-Kotlin state, and vector art. |
| `app/src/main/java/com/example/gamelets/paintbycolor/` | Paint & Fill calm tap-to-fill gamelet (5 chunky closed-polygon templates with pure-Kotlin ray-casting hit testing, zero wrong colors, per-template fills, Undo incl. post-clear restore, one-tap Clear, sparkle celebration) and vector art. |
| `app/src/main/java/com/example/gamelets/wash/` | Wash & Shine scrub-to-clean reveal gamelet (5 reused studio illustrations under Mud/Foam/Dust blobs, forgiving drag & tap erasure, 85% auto-finish with SFX-only sparkle + animated All Clean! banner, Play Again) and vector art. |
| `app/src/main/java/com/example/gamelets/sillyface/` | Silly Face Builder dress-up gamelet (5 customizable part categories, strictly zero-TTS / SFX-only `POP`/`SPARKLE`/`UNDO`/`BOING` on category cycles, `NONE`, Surprise!, Reset, and tickle), pure-Kotlin state, and vector art. |
| `app/src/main/java/com/example/gamelets/feedfriend/` | Feed the Hungry Friend dino feeding gamelet (tap or drag 7 snacks to clipped mouth target, bare food TTS + `CHOMP` + `SPARKLE` bounce, endless fed counter), pure-Kotlin state, and vector art. |
| `app/src/main/java/com/example/gamelets/drums/` | Toybox Drum Band multi-touch percussion pad (6 offline PCM instruments, bounded squash-stretch + ripples, strictly zero TTS), pure-Kotlin pointer tracker, and vector art. |
| `app/src/main/java/com/example/gamelets/busyboard/` | Toddler Busy Board Montessori screen (6 tactile gadgets: day/night light switch, doorbell, mathematically meshed gears, spring button, zipper, sliding latch; pure offline SFX and strictly zero TTS), pure-Kotlin state, and vector art. |
| `app/src/main/java/com/example/gamelets/fireflies/` | Firefly Lantern dusk meadow sensory gamelet (slow-drifting fireflies, bare endless counting into a glowing lantern, tap-to-release swirls, calm SFX scenery), pure-Kotlin state, and hub badge. |
| `app/src/main/java/com/example/gamelets/lilypadhop/` | Lilypad Hop calm pond sequencing gamelet (3 curving layouts, glowing next lilypad, ripples & pond scenery, strictly zero TTS), pure-Kotlin state, and hub badge. |
| `app/src/main/java/com/example/gamelets/shapetrain/` | Shape Sorter Train matching gamelet (drag or tap-then-tap shape blocks into waiting train cars, bare shape name once per pick/match, SFX-only engine toot/bounce/departure), pure-Kotlin state, and hub badge. |
| `app/src/main/java/com/example/gamelets/pegboard/` | Rainbow Pegboard `8×5` Montessori pegboard (optional guide pattern cards, Undo/Clear, palette-only bare color TTS, SFX-only pegs/patterns), pure-Kotlin state, and hub badge. |
| `app/src/main/java/com/example/gamelets/marblerun/` | Wooden Marble Run tabletop physics gamelet (`1/120s` circle-vs-segment/circle physics, toggleable diverter switch, chime pegs, per-entity marble styles, finish bell, strictly zero TTS), pure-Kotlin physics, and hub badge. |
| `app/src/main/java/com/example/gamelets/abcsoundboard/` | ABC Soundboard: alphabetical 9/9/8 A–Z board, bare "letter. word." speech followed by a unique sound per letter, reused art plus 8 vectors. |
| `app/src/main/java/com/example/gamelets/lettertrace/` | Rainbow Letter Trace: A–Z/a–z pen-stroke geometry (bubble letter, checkpoints and start hint share it), forgiving coverage state, and tracing canvas. |
| `app/src/main/java/com/example/gamelets/abcsoup/` | Alphabet Soup: `1/120s` pure-Kotlin swirl/collision physics, stir & scoop gestures, A–Z discovery strip, and pot art. |
| `app/src/main/res/values/strings.xml` | All user-facing and spoken labels. |
| `docs/screenshots/` | Optimized `960×600` landscape tablet screenshots (Hub, Favorites, Stage Controls, Parent Settings, and all 27 gamelets) embedded in `README.md`. |
| `app/src/test/` | JVM unit tests, Robolectric Compose UI tests (`robolectric.properties` pins `sdk=36`), and shared `TestDoubles.kt`. |
| `gradle/libs.versions.toml` | Centralized dependency and plugin version catalog. |
| `.github/actions/setup-android/action.yml` | Shared composite action for JDK 21, Gradle, and conditional Android SDK 37 setup. |
| `.github/workflows/ci.yml` | PR and manual validation (`build-and-test` required check, with docs-only fast path). |
| `.github/workflows/release.yml` | Automated `main` verification (`testDebugUnitTest`, `lintDebug`, `assembleRelease`) and signed GitHub Release publishing. |

## Adding a New Gamelet

1. Create a package under `app/src/main/java/com/example/gamelets/<name>/`.
2. Add user-facing and spoken string resources to `app/src/main/res/values/strings.xml`.
3. Implement the composable screen taking `audio: GameletAudioCallbacks` (do not instantiate `StudioAudioEngine` or `TextToSpeech` directly).
   - For tap-to-hear packs (e.g., Numbers, Vehicles, ABCs), reuse `TapToLearnGrid` and `LearningCardItem`.
   - For animated/physics gamelets, reuse `LaunchFrameTicker` and keep simulation math pure Kotlin for deterministic JVM testing.
   - Follow the **Audio Restraint & TTS Policy** and **Toddler Gamelet Feel & Physics** rules above.
4. Add one `GameletDefinition` entry to `GameletRegistry.allGamelets` — the Studio Hub grid, Parent Lock stage frame, immersive mode, and shared audio automatically pick it up.
5. Add descriptive `Modifier.testTag(...)` markers on interactive elements and cover state/logic with unit or Robolectric tests in `app/src/test/` (reusing `TestDoubles.kt`), including assertions that action buttons emit **no unexpected `spokenPrompts`**.
6. Update `README.md` (total count and the matching category `<details>` block) and add `docs/screenshots/gamelet-<id>.png` (plus refresh `docs/screenshots/hub.png` if visible in the top grid).

## Keeping README & Screenshots Up to Date

Whenever you **(1) add or remove a gamelet**, or **(2) visibly change** a gamelet, the Studio Hub, the Stage Controls overlay, or the Parent Settings dialog:
- Update the matching entry, counts, and audio/feature summary in `README.md` so documentation stays accurate to the code.
- Re-capture the affected `docs/screenshots/*.png` image(s) at landscape tablet resolution (`w1280dp-h800dp-land`, resized to `960×600`) and visually inspect them before committing. No emulator or `/dev/kvm` is required: use a temporary Robolectric Native Graphics test (`@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")` + `@GraphicsMode(GraphicsMode.Mode.NATIVE)`) with `LocalInspectionMode provides true` for the Hub mascot, `WindowInspector.getGlobalWindowViews()` for dialogs, and `TestDoubles.kt` fakes — then delete the temporary test before committing so no capture scaffolding is left in `app/src/test/`.
- Optimize PNGs before committing (256-color palette PNG for flat vector screens; lossless RGB PNG for gradient-heavy scenes like Bubble Pop, Firefly Lantern, Lilypad Hop, or sky backdrops) to avoid banding while keeping `docs/screenshots/` lightweight.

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
- **Robolectric**: `app/src/test/resources/robolectric.properties` pins `sdk=36` because Robolectric `4.16.1` does not yet support API 37. Because Robolectric bypasses Gradle repos and hits `repo1.maven.org` directly from the test JVM (triggering Sonatype `HTTP 429` limits on shared CI/VM IPs), `app/build.gradle.kts` defaults `robolectric.dependency.repo.url` to Google's Maven Central mirror (overridable via `-P`/`-D`) and `.github/actions/setup-android/action.yml` caches `~/.m2/repository/org/robolectric`.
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
