# dTimer 1.0

Minimal, offline Android sleep timer.
Package `drained.sleeptimer`, min SDK 26, target SDK 37.
No internet permission, no ads, no analytics.

## Features
- Timer input: `90` (minutes), `1:30` (h:mm), `1:02:03`, `1h 30m`, `45s`, `+10`, `-5`.
- Quick Settings tile (default 30 min) and up to 4 template tiles.
- Home screen widget (resizable), notification with keyboard time input.
- Templates, warnings at 1/5/10 minutes, pausing or stopping media when the timer ends.
- English (default) and Azerbaijani, switch with the globe button.
- Font: bundled Minecraftia, or the system font from Settings.
- Settings export and import (JSON).

## Build
GitHub Actions builds the project on every push ("Android build" workflow).
The APK is in the run's **Artifacts** as `dTimer-apk` (`debug/` and `release/`).

## Signing (recommended before sharing)
The project includes `keystore/dtimer-debug.jks`, a shared key that anyone can read.
Anyone with that key can sign an APK that installs as an update of yours, so for a public
repository use your own release key:

Phone only: run the "Make signing key" workflow in the Actions tab, then copy the values from its log.
Delete the workflow run and `make-key.yml` afterwards.

Add these repository secrets (Settings → Secrets and variables → Actions):
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Keep `release.jks` outside the repository. After switching keys, uninstall the old app once.

## After installing
- Allow notifications.
- Settings → Media access (optional): lets the timer pause active media sessions.
- On first launch, the battery and autostart screens explain why they matter.
- Long-press or tap the Quick Settings tile and add `dTimer` from the tile editor.

## Limitations
- Media pausing depends on the app and on Android. It is not guaranteed for every player.
- Some phone brands stop background apps aggressively. Follow the autostart and battery steps.
- The notification's buttons use the system font.
