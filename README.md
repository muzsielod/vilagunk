# Világunk

An offline-first, child-friendly Android exploration app about the scales of life and matter.

Children choose a subject, explore it by pinch-zooming and panning, tap interesting regions, and discover progressively smaller structures with short Hungarian explanations.

## Initial subjects
- Katicabogár (ladybug)
- Kutya (dog)
- Ember (human)
- Egysejtű (single-celled organism)

## Product principles
- Hungarian child-facing content.
- Image-first interface; descriptions stay in a collapsible bottom sheet.
- Continuous-feeling zoom across carefully authored scientific image layers.
- Accurate scale labels and clear distinction between photographs, illustrations, and scientific visualizations.
- Offline operation; no accounts, ads, analytics, or network permission in the initial app.
- Respectful, non-graphic human anatomy content.

## Development
- Native Android / Kotlin / Jetpack Compose
- Minimum Android version: 7.0 (API 24)
- Gradle Kotlin DSL
- GPL-2.0-or-later

The app now uses a local photo-atlas viewer rather than generated geometric scenes. The GitHub Actions build downloads the currently licensed starter atlas and packages it into the APK, so images work offline after installation. To prepare assets for a local Android Studio build, run:

```bash
bash scripts/download-photo-atlas.sh
gradle assembleDebug
```

The current atlas is intentionally incomplete: the ladybug has a full-animal photograph, a separate macro photograph, and a real elytron SEM image. The dog, girl, and paramecium have their own full-subject photographs; the girl subject also has a general human skin histology image. Missing zoom layers are not filled with unrelated images or repeated generic cells. The macro and SEM transitions are separate specimens/modalities, not falsely presented as one continuous photograph. See [ASSET_CREDITS.md](ASSET_CREDITS.md) for attribution and licensing.

## Build
Open the project in Android Studio or run `gradle assembleDebug`.

GitHub Actions builds a debug APK on pushes and pull requests.

## Android package identity and upgrade testing

The Android application ID is `hu.muzsielod.vilagunk`. Keep this ID unchanged for all future updates so Android recognizes later builds as updates to the same installed app.

During rapid development, keep `versionCode = 1` and `versionName = "0.1.0"` unchanged. Increase the version deliberately for the first public release and subsequent releases.

GitHub Actions reuses a cached CI debug signing key, allowing APKs from successive CI runs to update one another. Install the APK over the existing app; do not uninstall first, because uninstalling removes app data. The CI debug key is for testing only, not for publishing a production release. A locally built Android Studio debug APK uses the local machine's debug key and is not interchangeable with the CI-signed APK.
