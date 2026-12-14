# i keyboard (iOS 27 Liquid Keyboard)

Android Input Method Editor (IME) with Persian (`fa_IR`) and English (`en_US`) layouts, GPU-accelerated liquid/glass key effects, and automated APK builds via GitHub Actions.

## Direct Download

- **Latest APK:** https://github.com/MrMohammadAliSadeghi/i-keyboard/releases/latest/download/i-keyboard-latest.apk
- **All Releases:** https://github.com/MrMohammadAliSadeghi/i-keyboard/releases

## Project Structure

- `AndroidManifest.xml` — App manifest, permissions, and version metadata (`versionCode` / `versionName`)
- `src/` — Java IME service, layouts, word engine, preferences, and visual effect views
- `res/` — XML layouts, vector drawables, icons, themes, and key sound effects
- `assets/fonts/` — Bundled Persian and English fonts
- `scripts/build_apk.py` — Automated APK compiler and signer (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`)
- `.github/workflows/build-release.yml` — CI/CD workflow that builds and publishes a signed APK to GitHub Releases on every push to `main`

## Automated Releases

Every push to `main` (or tag `v*`) automatically builds a signed APK using the persistent repository signing key and publishes both `i-keyboard-v<versionCode>.apk` and `i-keyboard-latest.apk` as GitHub Release assets.
