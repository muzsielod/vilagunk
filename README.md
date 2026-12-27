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

The first milestone establishes the Android app shell and an interactive prototype. The final visual journey requires a curated, high-resolution image atlas for each subject and anatomical/material region; the prototype must not imply that a single photograph contains real microscopic detail.

## Build
Open the project in Android Studio or run `gradle assembleDebug`.

GitHub Actions builds a debug APK on pushes and pull requests.
