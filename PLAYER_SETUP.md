# PLAY MAX supplied video player integration

This change carries the user-provided Apple TV-style Media3 player into the new PLAY-MAX-NEW-APP project only.

## Files
- `app/src/main/java/com/playmax/app/PlayerActivity.kt`
- `app/src/main/res/layout/activity_player.xml`
- `app/src/main/res/layout/custom_player_controls.xml`
- `app/src/main/res/drawable/bg_glass.xml`

## Existing app connection
The new app already launches `.PlayerActivity` with `PlayerActivity.EXTRA_URL` and `PlayerActivity.EXTRA_TITLE`. The manifest declares the player as a non-exported landscape activity. The player activity uses the AppCompat no-action-bar theme.

## Dependencies
The project includes Media3 ExoPlayer, Media3 UI, AppCompat and AndroidX Core in `app/build.gradle.kts`.

## Included controls
- Back button and movie title
- Audio and subtitle track picker
- 10-second rewind and forward, central play/pause
- Progress bar, elapsed/duration display
- Playback speed and screen lock
- Tap/double-tap, brightness and volume gestures

No legacy repository or legacy app code is used by this change. Build and physical-device playback testing remain necessary before release.
