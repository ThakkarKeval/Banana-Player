# Architecture Overview

Banana Player renders native video frames directly into Flutter's GPU texture registry (`Texture` widget) without PlatformViews, using Pigeon-generated type-safe IPC channels defined in `pigeons/player_api.dart`.

## 1. Pigeon IPC Contract (`pigeons/player_api.dart`)

Generated outputs:
- Dart: `lib/src/player_api.g.dart`
- Kotlin: `android/src/main/kotlin/com/cavernlabs/banana/player/banana_player/PlayerApi.g.kt`
- Swift: `ios/banana_player/Sources/banana_player/PlayerApi.g.swift`

APIs:
- **`BananaPlayerHostApi`** (Dart -> Native): `create(PlayerConfig)`, `play`, `pause`, `setSource`, `seekTo`, `setVolume`, `getDuration`, `getPosition`, `getVideoQualities`, `setVideoQuality`, `setPlaybackSpeed`, `getSubtitleTracks`, `setSubtitleTrack`, `dispose`.
- **`BananaPlayerFlutterApi`** (Native -> Dart): `onPlaybackStateChanged`, `onPositionChanged`, `onVideoQualitiesChanged`, `onSubtitleTracksChanged`, `onSubtitleTextChanged`, `onError`.
- **Models**: `PlayerConfig`, `VideoQuality`, `SubtitleTrack`, `PlaybackState` (`idle`, `buffering`, `ready`, `ended`, `paused`).

## 2. Dart Layer (`lib/`)

- `lib/banana_player.dart`: Public barrel exporting `BananaPlayerController`, `BananaPlayerView`, `BananaSeekBar`, and Pigeon data types (`PlaybackState`, `PlayerConfig`, `SubtitleTrack`, `VideoQuality`).
- `lib/src/banana_player_controller.dart` (`BananaPlayerController extends ChangeNotifier`):
  - Maintains a static `_activeControllers` map keyed by `textureId` and a single shared `_GlobalFlutterApiHandler` registered once via `BananaPlayerFlutterApi.setUp(...)`.
  - **Pre-registration event buffering**: `_pendingNativeEvents` queues up to 16 events per `textureId` (max 32 texture IDs, 30s TTL) if native events arrive before `_hostApi.create(...)` finishes returning the `textureId` to Dart, then replays them in `_registerController`.
  - **Async init race protection**: Uses `_initGeneration` counter; if `dispose()` runs or a newer `initialize()` supersedes an in-flight `_hostApi.create(...)`, the orphaned native texture is immediately disposed via `_hostApi.dispose(textureId)`.
  - **Controls & normalization**: Clamps playback speed to `0.25..4.0`, validates finite numbers and non-blank URLs, normalizes local assets to `asset:///...`, clamps `seekTo` to `[0, duration]`, and resets `PlaybackState.ended` -> `PlaybackState.paused` when seeking backwards.
- `lib/src/banana_player_view.dart` (`BananaPlayerView`):
  - Wraps Flutter's `Texture(textureId: ..., filterQuality: ...)` using `ListenableBuilder`, plus an optional closed-caption overlay (`showSubtitles`, `subtitleTextStyle`, `subtitleDecoration`, `subtitlePadding`, `subtitleAlignment`, `subtitleBuilder`).
- `lib/src/banana_seek_bar.dart` (`BananaSeekBar`, `BananaSeekBarValue`):
  - Pure `package:flutter/widgets.dart` seek bar with active + buffered tracks, scrub tooltip, live badge, and direct widget/builder slots (`leading`, `trailing`, `customThumb`, `customTrack`, `timeLabel`, `overlay`, `builder`).

## 3. Android Engine (`android/src/main/kotlin/com/cavernlabs/banana/player/banana_player/`)

Modularized into single-responsibility components:
- `BananaPlayerPlugin.kt`: Implements `FlutterPlugin` and `BananaPlayerHostApi`. Owns `ConcurrentHashMap<Long, BananaPlayerInstance>` and serializes channel operations with engine teardown via `ReentrantLock` (`lifecycleLock`). Validates inputs (`url` non-blank, `volume` finite in `0..1`, `speed` finite `> 0`, valid `qualityId` or `"auto"`) and throws `FlutterError` (`player_not_found`, `invalid_argument`, `plugin_not_attached`, `flutter_api_null`). Releases `SurfaceTextureEntry` if `playerFactory.create(...)` throws.
- `BananaPlayerInstance.kt`: Contract interface enabling test fakes/mocks.
- `BananaPlayer.kt`: Wraps `ExoPlayer` (Media3) with `Surface(textureEntry.surfaceTexture())`, `DefaultLoadControl` (30s back-buffer, 50s min/max buffer), `DefaultHttpDataSource` (15s connect/read timeouts, cross-protocol redirects), `SeekParameters.CLOSEST_SYNC`, and a `CoroutineScope(SupervisorJob() + Dispatchers.Main)` polling position every `200ms` while playing. Disposal is idempotent (`isDisposed` guard).
- `MediaUriResolver.kt`: Resolves `asset://` (via `FlutterAssets.getAssetFilePathByName`), raw `/` paths (`Uri.fromFile`), and HTTP(S)/`file://` URIs.
- `PlayerTrackManager.kt`: Maps Media3 `Tracks` groups to `VideoQuality` (prepends synthetic `"auto"` option when video tracks exist) and `SubtitleTrack` (prepends `"off"` option when text tracks exist), applying `TrackSelectionOverride` and `setTrackTypeDisabled(C.TRACK_TYPE_TEXT, ...)`.
- `PlayerEventNotifier.kt`: Dispatches events onto `CoroutineScope` to `BananaPlayerFlutterApi`, throttling non-forced `notifyPosition` updates (`minPositionDeltaMs = 100L`, `bufferedDiff < 250L`).

## 4. iOS Engine (`ios/banana_player/Sources/banana_player/`)

- `BananaPlayerPlugin.swift`: Implements `FlutterPlugin` and `BananaPlayerHostApi`. Stores `[Int64: BananaPlayer]`, validates arguments identically to Android (`PigeonError` with `player_not_found` / `invalid_argument`), and cleans up all players on `detachFromEngine`.
- `BananaPlayer.swift`: Uses `AVPlayer` + `FlutterTexture` (`CVPixelBuffer` via `AVPlayerItemVideoOutput` and `CADisplayLink`) and `AVPlayerItemLegibleOutput` for closed captions.
  - Configures `AVAudioSession` (`.playback`, `.moviePlayback`).
  - Removes both `videoOutput` and `legibleOutput` observers in `removeItemObservers()`.
  - Clamps seeks (`max(0, positionMs)`) and guards seek completion callbacks with `[weak self]` + `!self.isDisposed`.
  - Sets `playbackState = .idle` when item status becomes `.failed`.
  - **Quality selection parity**: Prepends synthetic `"auto"` option when `AVURLAsset.variants` is non-empty; manual selection sets `preferredPeakBitRate` and `preferredMaximumResolution` on `AVPlayerItem` (whereas Android uses deterministic `TrackSelectionOverride`).
  - `dispose()` is idempotent via `isDisposed`.
