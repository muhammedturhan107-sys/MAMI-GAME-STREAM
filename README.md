# MAMI GAME STREAM

Android companion app source project for configuring an on-screen Minecraft control layout.

## Current source snapshot

- Version: 0.1.0
- Target device noted during planning: Redmi 14C / Android 16
- Stack: Kotlin, Jetpack Compose, Android SDK
- Includes a control-layout data model, JSON profile encoding/decoding, a neon-themed editor UI, and an Android AccessibilityService that can dispatch touch gestures.

## Important limitations

This snapshot is a source prototype, **not a finished controller**. Android AccessibilityService gesture dispatch does not inject arbitrary keyboard events into another app, so WASD, Space, Shift, Ctrl, mouse buttons, and hotbar controls are not yet delivered to Minecraft. The preview/editor is not yet a true floating in-game overlay. MJLauncher package detection and launch integration are unverified. TikTok Live integration is not implemented.

The project has not been compiled into an APK or tested on a physical Redmi 14C. See [TEST-REPORT.md](TEST-REPORT.md) in the source archive.

## Source archive

The complete 0.1.0 source archive is provided as a downloadable ZIP in this repository's Releases/Assets once published, and the source files are being added to the repository.

## Next engineering step

Inspect the exact MJLauncher/MojoLauncher input and overlay APIs, then implement a supported integration path before claiming game-input functionality.
