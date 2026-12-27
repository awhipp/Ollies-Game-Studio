# Ollie's Game Studio

Ollie's Game Studio is an offline, ad-free, paywall-free Android tablet app designed for a toddler. It presents a landscape-locked toybox hub hosting modular mini-games ("gamelets") protected by a 3-second hold-to-lock / hold-to-unlock Parent Lock.

## Install & Update (Parents)

This app is distributed directly via **GitHub Releases** (not the Play Store) using manual sideloading — no Obtainium or built-in in-app updater is used, keeping the app free of network and package-install permissions.

**Bookmarkable latest release link:**
<https://github.com/awhipp/Ollies-Game-Studio/releases/latest>

You can also open this link from the app when unlocked via **Settings (gear icon) → Check for updates**, which launches your tablet's browser outside the app and displays the currently installed version.

### First-time install
1. Open the link above on the Android tablet and download `ollies-game-studio-v<version>.apk`.
2. Tap the downloaded APK in your browser or Files app.
3. If prompted, allow **Install unknown apps** for that browser or Files app, then tap **Install**.

### Updating in place
1. Download the newer `ollies-game-studio-v<version>.apk` from `/releases/latest`.
2. Tap the downloaded APK and choose **Update**. **Do not uninstall** first.
3. Because every release APK is signed with the same persistent keystore and uses a monotonically increasing `versionCode`, Android updates cleanly in place.

*(Optional)* Each release also attaches `SHA256SUMS.txt` if you want to verify the APK checksum before installing.

## Development

See [AGENTS.md](AGENTS.md) for architecture, product guardrails, build/test commands, SDK requirements (`targetSdk = 35` intentional pin, `compileSdk = 37`), and branch/PR/release workflows.
