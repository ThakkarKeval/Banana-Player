# Banana Player — Project Memory

This folder stores durable project memory for **Banana Player** (`banana_player`), a cross-platform Flutter video player plugin powered by **AndroidX Media3 (ExoPlayer)** on Android and **AVFoundation (`AVPlayer`)** on iOS, communicating over **Pigeon** and rendering to Flutter `Texture` surfaces.

## Quick Facts

- **Package Name**: `banana_player`
- **Current Package Version**: `0.0.9` (declared in `pubspec.yaml` and `ios/banana_player.podspec`)
- **Android Namespace / Group**: `com.cavernlabs.banana.player.banana_player`
- **Example App ID**: `com.cavernlabs.banana.player.banana_player_example`
- **Registered Plugin Platforms** (`pubspec.yaml`): `android`, `ios` (stub `linux/`, `macos/`, `windows/` directories exist in repo from template, excluded in `.pubignore`)
- **License**: MIT (`LICENSE`)
- **Author**: Keval Thakkar (`thakkarkpt123@gmail.com`)

## Memory Index

- [architecture.md](architecture.md) — Cross-platform architecture, Dart/Kotlin/Swift components, Pigeon IPC bridge, lifecycle/concurrency invariants, and platform behavioral differences.
- [dependencies_and_tooling.md](dependencies_and_tooling.md) — SDK targets, Gradle/AGP/Kotlin/Media3/Pigeon/Dart package versions, version-pinning locations, and CI workflow.
- [conventions_and_gotchas.md](conventions_and_gotchas.md) — Code style rules (Material decoupling, Pigeon regen, error codes), build/test quirks, and publishing hygiene.
