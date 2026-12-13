# MAMI GAME STREAM · 0.5.0

Android source project: Kotlin + Jetpack Compose. Target Android 16 / API 36; minimum Android 8.0 / API 26.

Included: neon interface, editable Minecraft control layout profile, X/Y/opacity controls, JSON profile persistence, Android overlay settings shortcut, MJLauncher/PojavLauncher launch-intent lookup.

Limitations: this is a control-layout/profile manager, not yet a live in-game controller. It does not inject keyboard or mouse input into Minecraft, does not provide a floating in-game overlay, and does not integrate TikTok Live. Android Accessibility gesture dispatch cannot send arbitrary keyboard events to another app. No screen-capture protections are bypassed. Physical Redmi 14C testing has not been performed.

Build with JDK 17, Gradle 8.11.1 and Android SDK Platform 36 using `gradle assembleDebug`.


Build pipeline revision: #5 — project files are stored directly in the repository.
