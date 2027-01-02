# Android feature map

All paths in this guide start at [com.example](../app/src/main/java/com/example). The application still builds as one Android app module. Files in the same package share internal components. Keep implementation details private when they have only one owner.

## Navigation and settings

* `MainActivity.kt` hosts the activity and `VortixTVRoot`. The TV sidebar and compact bottom navigation live in `TvNavigation.kt`.
* `VortixSettingsRoute.kt` collects settings state and connects user actions to the view model. `ui/screens/SettingsScreen.kt` owns the section selection, navigation rail and shared dialogs. Each section has a file such as `SettingsPlayback.kt` or `SettingsRemote.kt`. Shared rows and switches live in `SettingsControls.kt`.
* To change a simple preference, follow the callback from the section through the route to `ui/viewmodel/SettingsActions.kt`. The actions run in the view model's coroutine scope and write through `PreferencesRepository`. Operations with other effects, such as rescheduling guide updates, have their own handlers.

## Guide and player

* `ui/screens/LiveEpgScreen.kt` coordinates focus, remote input and guide selection. Look in `GuideRows.kt` for row rendering, `GuidePreview.kt` for preview video, `GuideCatchUp.kt` for archived programs and `GuideChannelDialogs.kt` or `GuideGroupDialogs.kt` for actions.
* `ui/screens/PlayerOverlayScreen.kt` owns the active player, playback lifecycle and remote actions. `PlayerMiniGuide.kt`, `PlayerQualityPicker.kt`, `PlayerSleepPrompt.kt` and `PlayerStatusOverlays.kt` receive state and callbacks from that screen. The mini-guide and the full schedule in `PlayerChannelsPreview.kt` are separate panels.
* Display refresh selection lives in `PlayerDisplay.kt`. Seek helpers, error formatting and benchmark-only decoder sampling live in `PlayerSeek.kt`, `PlayerErrors.kt` and `PlayerDecoderMetrics.kt`. Recovery decisions are in `player/PlaybackRecovery.kt`.

## State and data

* `ui/viewmodel/VortixViewModel.kt` connects UI state to the repository and owns the playback session. `PlaybackSubtitles.kt` holds subtitle bytes and rendering jobs for that session. `GlobalSearchController.kt`, `TraktController.kt` and `WebDavSyncController.kt` manage their own jobs and status flows in the same lifecycle scope.
* `ui/viewmodel/CatalogPresentation.kt` contains the list transformations for profiles, parental filtering and sort order. Its tests check that unchanged lists can be reused and a profile change leaves the original catalog intact.
* `data/repository/VortixRepository.kt` exposes catalog operations. `ProviderCatalogSync.kt` snapshots existing channel customizations, ingests provider data and restores matching state. The built-in demo library is in `OpenStreamDemo.kt`.

## Verification

Run `./gradlew :app:testDebugUnitTest` from the repository root. On Windows use `.\gradlew.bat :app:testDebugUnitTest`. The navigation test opens each settings section, and `CatalogPresentationTest` covers profile and ordering rules. For timing and extended playback, follow [TV testing](TV_TESTING.md). The startup and playback entry points referenced in `app/src/main/baseline-prof.txt` still live in their original files.
