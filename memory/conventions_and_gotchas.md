# Conventions & Gotchas

## 1. Material Library Decoupling (Flutter 3.50+ / pub.dev 50/50 Score)

- **Core plugin (`lib/`)** must remain style-neutral and import **only** `package:flutter/widgets.dart` (plus `dart:*` and `package:flutter/services.dart` via Pigeon). Never import `package:flutter/material.dart` or `package:material_ui/material_ui.dart` in `lib/`.
- **`example/` and `test/`** must import `package:material_ui/material_ui.dart` instead of `package:flutter/material.dart` (deprecated in Flutter 3.50+ standalone Material decoupling).

## 2. Pigeon Code Generation

- Never hand-edit `lib/src/player_api.g.dart`, `PlayerApi.g.kt`, or `PlayerApi.g.swift`.
- Edit `pigeons/player_api.dart` and regenerate all three targets via:
  ```bash
  dart run pigeon --input pigeons/player_api.dart
  ```
- Re-run `dart format .` if generated Dart formatting needs alignment before CI checks.

## 3. Native Error Handling & Validation Contract

Both Android (`BananaPlayerPlugin.kt`) and iOS (`BananaPlayerPlugin.swift`) must stay aligned on typed exceptions:
- `player_not_found`: Any operation targeting an unknown/disposed `textureId`.
- `invalid_argument`: Blank URLs (`create`, `setSource`), non-finite or out-of-range volume (`create` requires `0.0..1.0`, `setVolume` requires finite), non-finite or `<= 0` playback speed, or unknown `qualityId` (anything other than `"auto"` or an active quality ID).
- `plugin_not_attached` / `flutter_api_null` (Android): Engine detached or uninitialized `FlutterApi`.

## 4. Playback & Lifecycle Invariants

- `BananaPlayerController.dispose()` and native `BananaPlayer.dispose()` must remain **idempotent**.
- Calling `initialize()` or `setSource()` on a disposed `BananaPlayerController` must throw `StateError`.
- `seekTo()` clamps negative positions to `Duration.zero` and positions past `duration` to `duration` (when `duration > Duration.zero`), and resets `PlaybackState.ended` to `PlaybackState.paused` when seeking backwards.
- Native `onPlayerError` (Android) / `.failed` item status (iOS) must reset playback state to `PlaybackState.idle` before emitting error details.

## 5. Testing Notes & Known Quirks

- **Dart unit & widget tests** (`flutter test`): Covers controller state, Pigeon channel routing, multi-player isolation, `BananaPlayerView`, and `BananaSeekBar` (`test/banana_player_test.dart`, `test/banana_player_integration_test.dart`).
- **Android unit tests** (`cd example/android && ./gradlew :banana_player:testDebugUnitTest`):
  - `android/build.gradle.kts` enables `unitTests.isIncludeAndroidResources = true` and `useJUnitPlatform()`, without Robolectric or `isReturnDefaultValues = true`.
  - As a result, `MediaUriResolverTest` (which invokes `android.net.Uri.parse` / `Uri.fromFile` directly on the JVM) currently fails with `RuntimeException: Method ... in android.net.Uri not mocked` unless Robolectric or default return values are added, and `BananaPlayerPluginTest.createReleasesTextureWhenPlayerFactoryFails` currently fails on `verify(textureEntry).release()`. Keep this in mind when interpreting Android JVM test runs.

## 6. Publishing Hygiene (`.pubignore`)

`.pubignore` intentionally excludes internal/non-published directories from `pub.dev` tarballs:
- `/memory/`, `/pigeons/`, `/doc/`, `/coverage/`, `FIXED_ISSUES.md`
- Unregistered platforms: `/windows/`, `/linux/`, `/macos/`
- IDE/build artifacts: `/build/`, `.dart_tool/`, `.idea/`, `.gradle/`, `*.iml`
