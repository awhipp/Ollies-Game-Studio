# Ollie's Game Studio

An offline, ad-free, paywall-free Android tablet toybox I built for my toddler. Ollie's Game Studio brings **27 gentle mini-games ("gamelets")** into one landscape-locked home screen, protected by a 3-second hold-to-lock / hold-to-unlock **Parent Lock**.

**[Download the latest APK →](https://github.com/awhipp/Ollies-Game-Studio/releases/latest)** · *Android 7.0+ (optimized for landscape tablets)* · *Zero ads, zero internet permission, zero accounts*

<p align="center">
  <img src="docs/screenshots/hub.png" alt="Ollie's Game Studio home hub showing the owl mascot, category filter chips, and colorful 3-column gamelet tiles" width="840" />
</p>

---

## Why Ollie's Game Studio?

I built Ollie's Game Studio because I wanted my toddler to have it — and to solve a headache I kept running into as a parent: constantly switching between separate apps and hunting down new ones just to get the simple activities I wanted, usually buried under noisy UIs, pop-ups, or subscriptions. Now all of those activities live together in one calm, predictable place you can hand over on a tablet with zero stress:

- **100% offline & private** — No `INTERNET` or other sensitive Android permissions, no ads, no analytics, no accounts, and no in-app purchases. Favorites, recently played games, and sound settings stay on the tablet in local storage (`SharedPreferences`).
- **Made for little hands** — Locked to landscape tablet orientation with oversized, high-contrast touch targets and chunky storybook outlines. Play is forgiving and endless — no timers, fail screens, or losing streaks.
- **Calm, intentional audio** — Tap actions, instruments, and physics toys use warm synthesized sound effects, musical notes, and animal sounds by default. Spoken voice is kept minimal and reserved for learning words and counting, with independent **Sounds** and **Voice** (`On` / `Off`) toggles.
- **A Parent Lock that stays put** — Hold for **3 seconds** to lock or unlock any game. While locked, the Back button is swallowed, Settings is hidden, and the game runs full-bleed behind a tiny top-center pull-tab.
- **Organized without clutter** — Filter the hub by **All**, **Favorites**, **Recent**, or any of 4 balanced categories (**Art**, **Learn**, **Music & Sensory**, and **Play & Surprise**), and star favorites right from the game tiles.

## A Quick Peek Inside

<table>
  <tr>
    <td width="33%" valign="top">
      <img src="docs/screenshots/stage-controls.png" alt="Bubble Pop with the collapsible top header expanded showing Studio back button, Settings icon, and Lock for Ollie button" width="100%" /><br />
      <strong>Full-bleed stage &amp; Parent Lock</strong><br />
      Tap the small top-center pull-tab to reveal <em>Studio</em>, <em>Settings</em>, and the 3-second hold <em>Lock for Ollie</em> button.
    </td>
    <td width="33%" valign="top">
      <img src="docs/screenshots/parent-settings.png" alt="Parent Settings pop-up showing Sounds toggle, Voice On mode button, offline voice tip, app version, and Check for updates link" width="100%" /><br />
      <strong>Parent Settings</strong><br />
      Toggle sound effects and spoken voice (<code>On</code> / <code>Off</code>), view the installed version, and jump to GitHub Releases.
    </td>
    <td width="33%" valign="top">
      <img src="docs/screenshots/hub-favorites.png" alt="Studio Hub filtered to Favorites showing three starred gamelet tiles" width="100%" /><br />
      <strong>Favorites &amp; Recent filters</strong><br />
      Star any tile for quick access — plus a <em>Recent</em> tab that remembers up to the last 6 games played.
    </td>
  </tr>
</table>

---

## Explore All 27 Gamelets

The Studio Hub includes **27 gamelets** across **4 categories** (6–7 games each). Expand any category below to browse screenshots, what kids can do, and how audio behaves.

<details>
<summary><strong>Art (7 games)</strong> — Coloring, stickers, tap-to-fill, washing, silly faces, pegboards &amp; letter tracing</summary>
<br />
<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-coloring.png" alt="Coloring Studio screenshot showing the Dino template with crayon strokes, color palette, brush sizes, Undo, and Clear" width="100%" /><br />
      <strong>Coloring Studio</strong> — <em>Draw freely &amp; color fun pictures</em><br />
      10 crayons, 3 brush sizes (Small, Medium, Jumbo), Eraser, Undo, Clear, and 6 sheets (<em>Blank, Dino, Sun, Rocket, Whale, Butterfly</em>).<br />
      <sub>Audio: Speaks color/template on pick; SFX-only while drawing, erasing, or clearing.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-stickers.png" alt="Sticker Scene screenshot showing the Sunny Park backdrop decorated with sun, cloud, dino, and duck stickers" width="100%" /><br />
      <strong>Sticker Scene</strong> — <em>Stamp &amp; move silly stickers</em><br />
      Digital felt board with 4 backdrops (<em>Farm, Ocean, Space, Sunny Park</em>) and 15 stickers. Tap to stamp, drag to arrange, up to 30 stickers per scene, with Undo &amp; Clear.<br />
      <sub>Audio: Animal sounds + bare sticker names; SFX-only Undo &amp; Clear.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-paintbycolor.png" alt="Paint and Fill screenshot showing the Rainbow template partially filled with red, orange, and yellow" width="100%" /><br />
      <strong>Paint &amp; Fill</strong> — <em>Tap parts to fill with color</em><br />
      Calm, zero-wrong-color tap-to-fill with 10 colors and 5 chunky templates (<em>Dino, Rainbow, Rocket, Whale, Butterfly</em>), per-template memory, Undo, and Clear.<br />
      <sub>Audio: Speaks color/template on pick; gentle chimes &amp; SFX on fill.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-wash.png" alt="Wash and Shine screenshot showing a friendly dino peeking out through mud spots with an 84 percent clean progress bar" width="100%" /><br />
      <strong>Wash &amp; Shine</strong> — <em>Scrub away mud &amp; bubbles</em><br />
      Scrub or tap away mud, foam, or dust to reveal 5 hidden friends (<em>Dog, Duck, Dino, Rocket, Whale</em>). Auto-finishes at 85% with a sparkle <em>All Clean!</em> celebration and prominent <em>Play Again</em> button, then advances to the next friend after 3 seconds.<br />
      <sub>Audio: Subject name/animal sound on pick; SFX-only scrubbing &amp; celebration.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-sillyface.png" alt="Silly Face screenshot showing a smiling face wearing a purple party hat, star glasses, and a button nose" width="100%" /><br />
      <strong>Silly Face</strong> — <em>Mix hats, glasses &amp; goofy smiles</em><br />
      Mix and match 5 categories (<em>Hats, Eyes, Nose, Mouth, Extras</em>), tickle the character to bounce, or hit <em>Surprise!</em> and <em>Reset</em>.<br />
      <sub>Audio: Sound effects only (no voice).</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-pegboard.png" alt="Rainbow Pegboard screenshot showing an 8 by 5 board with a Heart pattern guide partially filled with red, pink, and yellow pegs" width="100%" /><br />
      <strong>Rainbow Pegboard</strong> — <em>Pop bright pegs &amp; build fun patterns</em><br />
      Montessori-style 8×5 board with 8 peg colors, optional guide cards (<em>Blank, Heart, Sun, Boat, Flower</em>), Undo, and Clear.<br />
      <sub>Audio: Speaks color on palette pick; SFX-only peg taps &amp; pattern buttons.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-lettertrace.png" alt="Rainbow Letter Trace screenshot showing a giant bubble letter A partly traced in rainbow ink, with a color dock, side buttons, and an A to Z strip" width="100%" /><br />
      <strong>Rainbow Letter Trace</strong> — <em>Finger-paint big bubble letters</em><br />
      Trace <em>A–Z</em> or <em>a–z</em> with 7 colors or rainbow ink. A start dot and arrow show where to begin; covering about 80% of the letter (and part of every stroke) earns a sparkle. Undo, Clear, Prev, Next, and a jump-to-letter strip.<br />
      <sub>Audio: Speaks color on palette pick and the bare letter on strip pick or completion; SFX-only drawing and buttons.</sub>
    </td>
    <td width="50%" valign="top"></td>
  </tr>
</table>
</details>

<details>
<summary><strong>Learn (7 games)</strong> — Animals, colors, shapes, endless counting, gardening, shape matching &amp; the ABCs</summary>
<br />
<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-animals.png" alt="Animal Friends screenshot showing an 8-card grid with Dog, Cat, Cow, Duck, Lion, Elephant, Frog, and Monkey" width="100%" /><br />
      <strong>Animal Friends</strong> — <em>Tap friendly animals to hear them</em><br />
      8 big illustrated cards: <em>Dog, Cat, Cow, Duck, Lion, Elephant, Frog, Monkey</em>.<br />
      <sub>Audio: Bare animal name + synthesized animal sound.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-colors.png" alt="Color Splash screenshot showing friendly smiling paint splashes for Red, Orange, Yellow, Green, Blue, Purple, Pink, and Brown" width="100%" /><br />
      <strong>Color Splash</strong> — <em>Tap bright colors to learn names</em><br />
      8 cheerful paint splashes: <em>Red, Orange, Yellow, Green, Blue, Purple, Pink, Brown</em>.<br />
      <sub>Audio: Bare color name + musical note.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-shapes.png" alt="Shape Playground screenshot showing 8 smiling shapes: Circle, Square, Triangle, Star, Heart, Rectangle, Oval, and Diamond" width="100%" /><br />
      <strong>Shape Playground</strong> — <em>Tap fun shapes to hear each one</em><br />
      8 smiling chunky shapes: <em>Circle, Square, Triangle, Star, Heart, Rectangle, Oval, Diamond</em>.<br />
      <sub>Audio: Bare shape name + musical note.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-countingjar.png" alt="Counting Jar screenshot showing stars, marbles, and ducks tumbling inside a glass jar with the counter at 8" width="100%" /><br />
      <strong>Counting Jar</strong> — <em>Mix, drop &amp; count endlessly</em><br />
      Real circle physics! Drop and mix-and-match <em>Stars</em>, <em>Marbles</em>, and <em>Ducks</em> into the same jar, count endlessly past 10, and tilt to <em>Dump!</em>.<br />
      <sub>Audio: Bare spoken count + chime; SFX-only <em>Dump!</em>.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-garden.png" alt="Garden Grow screenshot showing five soil mounds progressing from bloomed pumpkin and strawberry to sprout, seeds, and empty soil" width="100%" /><br />
      <strong>Garden Grow</strong> — <em>Plant seeds, rain &amp; bloom</em><br />
      5 soil mounds moving from Seed → Rain → Sun → Bloom via direct taps or tool cards. Grows <em>Flower, Sunflower, Strawberry, Pumpkin,</em> and <em>Tulip</em>, with <em>Fresh Garden</em> reset.<br />
      <sub>Audio: Rising chimes + bare plant name on bloom; SFX-only reset.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-shapetrain.png" alt="Shape Train screenshot showing a colorful train with circle, star, and square cargo cutouts waiting for matching blocks" width="100%" /><br />
      <strong>Shape Train</strong> — <em>Match chunky shapes into train cars</em><br />
      Drag or tap-then-tap chunky blocks (from 8 shapes) into 3 waiting cargo cars. Completed trains toot and roll off to bring a fresh load!<br />
      <sub>Audio: Bare shape name on pick/match; SFX-only engine toot &amp; departure.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-abcsoundboard.png" alt="ABC Soundboard screenshot showing 26 alphabetical letter tiles with pictures and a banner enlarging E for Elephant" width="100%" /><br />
      <strong>ABC Soundboard</strong> — <em>Tap letters A to Z to hear them</em><br />
      26 tiles in alphabetical rows (<em>A–I, J–R, S–Z</em>), each pairing <em>Aa</em> with a picture and its own sound, from <em>Apple</em> to <em>Zipper</em>.<br />
      <sub>Audio: Bare &ldquo;letter. word.&rdquo; followed by that letter's sound; sound only when Voice is off.</sub>
    </td>
    <td width="50%" valign="top"></td>
  </tr>
</table>
</details>

<details>
<summary><strong>Music &amp; Sensory (6 games)</strong> — Xylophone, bubbles, drums, busy board, fireflies &amp; pond hopping</summary>
<br />
<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-xylophone.png" alt="Rainbow Xylophone screenshot showing 8 colorful wooden bars labeled C, D, E, G, A, C, D, E" width="100%" /><br />
      <strong>Rainbow Xylophone</strong> — <em>Tap &amp; slide rainbow bars to make music</em><br />
      8-bar C-major pentatonic marimba tuned so every combination sounds pleasant. Supports single taps and smooth sliding glissandos.<br />
      <sub>Audio: Musical notes only (no voice).</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-bubbles.png" alt="Bubble Pop screenshot showing bright glossy floating bubbles over a soft sky backdrop" width="100%" /><br />
      <strong>Bubble Pop</strong> — <em>Tap big bubbles &amp; count endlessly</em><br />
      High-contrast floating bubbles that pop with a sparkle (and giant bubbles that split into smaller ones) with an endless counter.<br />
      <sub>Audio: Pop SFX + bare spoken count.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-drums.png" alt="Drum Band screenshot showing 6 colorful percussion pads: Cymbal, Triangle, Tambourine, Snare, Boom Drum, and Woodblock" width="100%" /><br />
      <strong>Drum Band</strong> — <em>Tap &amp; jam on colorful drums</em><br />
      Multi-touch 6-pad kit (<em>Boom Drum, Snare, Cymbal, Woodblock, Tambourine, Triangle</em>) with bouncy squash-and-stretch ripples.<br />
      <sub>Audio: Synthesized drums only (no voice).</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-busyboard.png" alt="Busy Board screenshot in night mode showing light switch, doorbell, meshed gears, spring button, zipper, and sliding latch" width="100%" /><br />
      <strong>Busy Board</strong> — <em>Flip switches, spin gears &amp; slide latches</em><br />
      Montessori tactile board with 6 gadgets: day/night light switch, doorbell, spinning meshed gears, springy boing button, zipper, and sliding latch.<br />
      <sub>Audio: Tactile SFX only (no voice).</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-fireflies.png" alt="Firefly Lantern screenshot showing glowing fireflies drifting across a dusk meadow with two caught in the glass lantern" width="100%" /><br />
      <strong>Firefly Lantern</strong> — <em>Catch glowing fireflies &amp; count endlessly</em><br />
      Tap slow-drifting fireflies to gather them into the glowing lantern, tap the lantern to gently swirl them back out, or chime the moon, owl, and reeds.<br />
      <sub>Audio: Sparkle SFX + bare spoken count; chime-only scenery.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-lilypadhop.png" alt="Lilypad Hop screenshot showing pond ripples, a smiling frog, a glowing next lilypad, a lotus flower, duck, dragonfly, cattails, and cloud" width="100%" /><br />
      <strong>Lilypad Hop</strong> — <em>Hop across glowing pond lilypads</em><br />
      Guide a friendly frog along 3 curving pond layouts toward the lotus lilypad, with expanding water ripples and musical duck, dragonfly, cattails, and cloud scenery.<br />
      <sub>Audio: Musical notes &amp; pond SFX only (no voice).</sub>
    </td>
  </tr>
</table>
</details>

<details>
<summary><strong>Play &amp; Surprise (7 games)</strong> — Peek-a-boo, physics blocks, crank toy, mini town, dino feeding, marble run &amp; alphabet soup</summary>
<br />
<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-peekaboo.png" alt="Peek-a-Boo Doors screenshot showing 6 hiding spots with a cow and monkey revealed and a Hide Again button" width="100%" /><br />
      <strong>Peek-a-Boo Doors</strong> — <em>Tap hiding spots to find animal friends</em><br />
      6 colorful hiding spots (<em>barn, bush, cloud, gift, cottage, tent</em>) hiding animal friends to discover and tap again, plus <em>Hide Again!</em> to reshuffle.<br />
      <sub>Audio: Bare animal name + animal sound; SFX-only <em>Hide Again!</em>.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-blocks.png" alt="Block Tower screenshot showing colorful tilted wooden blocks stacked on a mat with Next preview and Turn, Drop, Crash buttons" width="100%" /><br />
      <strong>Block Tower</strong> — <em>Drop colorful blocks &amp; crash!</em><br />
      Real 2D rigid-body physics! Aim, <em>Turn</em>, and <em>Drop</em> 7 block shapes (including T and L blocks) with a <em>Next</em> preview — then swipe or hit <em>Crash!</em> to tumble them.<br />
      <sub>Audio: Block thuds &amp; chimes only (no voice).</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-popup.png" alt="Pop-Up Toy screenshot showing an open surprise box with a smiling yellow star popped out on a blue spring beside the crank handle" width="100%" /><br />
      <strong>Pop-Up Toy</strong> — <em>Crank &amp; pop surprise friends</em><br />
      Tap or spin the crank handle to build up an ascending melody until one of 11 surprise friends (8 animals + <em>Dino, Star, Rainbow Owl</em>) pops out. Tap <em>Tuck Back In!</em> to go again.<br />
      <sub>Audio: Ascending notes + bare friend name/sound; SFX-only <em>Tuck Back In!</em>.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-minitown.png" alt="Beep-Beep Track screenshot showing a miniature wooden loop track with a puffing train, barn cow, pond duck, crossing gate, tree, and cloud" width="100%" /><br />
      <strong>Beep-Beep Track</strong> — <em>Drive vehicles &amp; tap the town</em><br />
      Pick a <em>Train</em>, <em>Bus</em>, or <em>Fire Truck</em>, tap <em>Go!</em>, <em>Honk!</em>, or <em>Cruise</em>, and tap 5 town spots (<em>cloud, tree, barn cow, pond duck, crossing gate</em>).<br />
      <sub>Audio: Vehicle &amp; scenery SFX, cow/duck sounds, and bare vehicle labels on pick.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-feedfriend.png" alt="Feed the Friend screenshot showing a cheerful green dino smiling behind a tray of 7 colorful snacks" width="100%" /><br />
      <strong>Feed the Friend</strong> — <em>Feed bright snacks to a hungry dino</em><br />
      Tap or drag 7 snacks (<em>Apple, Banana, Carrot, Broccoli, Watermelon, Cookie, Strawberry</em>) into the dino's mouth for a big chomp, sparkle, and endless fed counter.<br />
      <sub>Audio: Bare snack name + chomp &amp; sparkle SFX.</sub>
    </td>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-marblerun.png" alt="Marble Run screenshot showing wood, glass, and star marbles rolling down wooden ramps past colorful chime pegs" width="100%" /><br />
      <strong>Marble Run</strong> — <em>Flip tracks &amp; roll musical marbles</em><br />
      Tabletop physics with a toggleable <em>Left / Right</em> diverter switch, colorful chime pegs, finish bell, and mix-and-match <em>Wood</em>, <em>Glass</em>, and <em>Star</em> marbles. Tap rolling marbles to make them hop!<br />
      <sub>Audio: Chime pegs &amp; finish bell SFX only (no voice).</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/screenshots/gamelet-abcsoup.png" alt="Alphabet Soup screenshot showing round letter tiles floating in a soup pot below an A to Z strip with A, B and C found" width="100%" /><br />
      <strong>Alphabet Soup</strong> — <em>Stir the pot &amp; scoop letters</em><br />
      Drag to stir the swirling broth and tap letters to scoop them onto the <em>A–Z</em> strip. Finding all 26 brings a sparkle and <em>Stir Again!</em><br />
      <sub>Audio: Bare letter name on scoop or strip tap; SFX-only stirring and buttons.</sub>
    </td>
    <td width="50%" valign="top"></td>
  </tr>
</table>
</details>

---

## Install & Update (Parents)

This app is distributed directly via **GitHub Releases** (not the Play Store) using manual sideloading — no third-party updater or built-in updater is used, keeping the app free of network and package-install permissions.

**Bookmarkable latest release link:**
<https://github.com/awhipp/Ollies-Game-Studio/releases/latest>

When unlocked, you can also open this page via **Settings (gear icon) → Check for updates**, which launches your tablet's browser outside the app and displays the currently installed version. *(This is the only external link in the app, and it is hidden whenever Parent Lock is active.)*

### First-time install
1. Open the link above on your Android tablet (Android **7.0+** / API 24+; landscape tablet recommended) and download `ollies-game-studio-v<version>.apk`.
2. Tap the downloaded APK in your browser or Files app.
3. If prompted, allow **Install unknown apps** for that browser or Files app, then tap **Install**.

### Updating in place
1. Download the newer `ollies-game-studio-v<version>.apk` from `/releases/latest`.
2. Tap the downloaded APK and choose **Update**. **Do not uninstall** first.
3. Every release APK is signed with the same persistent keystore and uses a monotonically increasing `versionCode`, so Android updates cleanly in place while keeping favorites and audio preferences.

*(Optional)* Each release also attaches `SHA256SUMS.txt` if you want to verify the APK checksum before installing.

---

## Development (Quick Reference)

### Requirements
- **JDK 21**
- **Android SDK 37** (`platforms;android-37.0`, `build-tools;36.0.0`, and `build-tools;37.0.0`)
- Gradle wrapper (included — Gradle 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01)
- **SDK levels**: `minSdk = 24`, `compileSdk = 37`, and **`targetSdk = 35` (intentional pin)** so Android 16/17 tablets keep `sensorLandscape` enforced. Do not bump `targetSdk` above `35` without verifying portrait/adaptive layouts.

### Common Commands

```bash
# Run local JVM unit + Robolectric Compose UI tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build a debug APK
./gradlew assembleDebug

# Build a local release APK (unsigned unless signing env vars are provided)
./gradlew -PversionCode=1 -PversionName=0.1.0 assembleRelease
```

### Architecture & Contributing

See [AGENTS.md](AGENTS.md) for the full repository map, product guardrails, audio/TTS policy, adding a new gamelet, screenshot/README maintenance rules, toolchain quirks, and the branch/PR/automated release workflow.
