# Building Stash Android Player

Use JDK 17 and the checked-in Gradle wrapper. Install the Android SDK 37.2 platform and Build Tools 36.0.0. Keep SDK 35 for testing upgrades from earlier versions. The app targets Android 17 and runs on Android 10 or newer.

```bash
sdkmanager "platforms;android-35" "platforms;android-37.2" "build-tools;36.0.0"
./gradlew --no-daemon :app:assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Its application ID ends in `.debug`. Keep signing material and local SDK paths out of source control.

## Project structure

- `:domain` contains Kotlin models and selection rules shared across library screens. It runs on the JVM.
- `:design` contains the MIUIX theme, typography, icons, scale policy, sheets, dialogs and action controls. UI strings live in the app’s default Korean, English, Simplified Chinese and Traditional Chinese resources.
- `:app` hosts the Android lifecycle, Navigation 3 tab stacks and feature screens. The application owns the settings repository, credential protection and Media3 sessions. Room 3 and DataStore keep local state scoped to the connected account.
- `core/network` holds the Stash GraphQL client, HTTP policy and response handling. Media and thumbnail requests use the same server boundary. The app asks for local network permission when a local connection needs it.

The version catalog in `gradle/libs.versions.toml` specifies plugin and library versions. The Android modules use the Kotlin compiler built into AGP. The Compose compiler and the Kotlin JVM module use the matching Kotlin version.

## Verification

The development checkout includes unit tests, Android instrumentation and release tooling. The public source archive includes the production modules and build configuration.

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
./gradlew --no-daemon :domain:test :design:testDebugUnitTest :design:lintDebug :app:assembleRelease :app:lintRelease --warning-mode all
python3 -B -m unittest discover -s scripts/release
git diff --check
```

Use a dedicated emulator for instrumented tests. Build both APKs with the same test flag. This adds a separate application ID so a developer’s debug profile stays intact.

```bash
./gradlew --no-daemon -PisolatedTests=true :app:assembleDebug :app:assembleDebugAndroidTest
adb -s "$SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$SERIAL" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
```

### Media tests

AndroidJUnitRunner counts skipped assumptions in the reported total. Prepare the fixtures before running the relevant tests. Keep all media, authentication, captures and logs out of source control. Use disposable data for tests that change a library.

Prepare a silent 24-second portrait clip and a 95-second landscape clip with audio. The player and Shorts tests use them for zoom, captions, audio focus, media buttons, completion, seek and undo. `PlayerSourceRecoveryTest` also needs a ten-second transport stream from the same landscape clip. Its local server disconnects the direct source and serves a fallback HLS playlist.

```bash
test_app=gomeng.dev.stashplayer.uitest.debug
fixture_dir=$(mktemp -d)
adb -s "$SERIAL" shell run-as "$test_app" mkdir -p files
ffmpeg -loglevel error -f lavfi -i 'testsrc2=size=360x640:rate=30:duration=24' \
  -an -pix_fmt yuv420p -c:v libx264 -g 30 -movflags +faststart "$fixture_dir/test.mp4"
adb -s "$SERIAL" shell -T run-as "$test_app" tee files/device-short-fixture.mp4 \
  < "$fixture_dir/test.mp4" >/dev/null
ffmpeg -loglevel error -f lavfi -i 'testsrc2=size=848x480:rate=30:duration=95' \
  -f lavfi -i 'sine=frequency=440:sample_rate=48000:duration=95' -c:a aac \
  -pix_fmt yuv420p -c:v libx264 -g 60 -movflags +faststart "$fixture_dir/player.mp4"
adb -s "$SERIAL" shell -T run-as "$test_app" tee files/device-player-fixture.mp4 \
  < "$fixture_dir/player.mp4" >/dev/null
ffmpeg -loglevel error -i "$fixture_dir/player.mp4" -t 10 -map 0:v:0 -map 0:a:0 \
  -c copy -f mpegts "$fixture_dir/segment.ts"
adb -s "$SERIAL" shell -T run-as "$test_app" tee files/device-player-segment.ts \
  < "$fixture_dir/segment.ts" >/dev/null
adb -s "$SERIAL" shell run-as "$test_app" wc -c \
  files/device-short-fixture.mp4 files/device-player-fixture.mp4 files/device-player-segment.ts
adb -s "$SERIAL" shell am instrument -w -r \
  -e notClass gomeng.dev.stashplayer.core.player.ExactSeekPlaybackTest,gomeng.dev.stashplayer.feature.shorts.ShortsLifecycleTest \
  "$test_app.test/androidx.test.runner.AndroidJUnitRunner"
rm "$fixture_dir/test.mp4" "$fixture_dir/player.mp4" "$fixture_dir/segment.ts"
rmdir "$fixture_dir"
```

Use `-w -r` for machine-readable results and inspect the final status of every test. Code 1 starts a test and code 0 passes it. Check for negative status codes, missing methods and zero-test selections. Run the whole `CompactControlsAccessibilityTest` class to include both font scales in each language.

Capture `SeekOutput:I` from the selected emulator during `DelayedVideoOutputTest`. Time is relative to the player entering READY. In each `held` record for 600 and 1,200 ms, `rendered`, `resumed` and `audio` must still be -1. In the matching `released` record, both resumption and audio progress must follow or coincide with the first rendered frame. A successful test of rapid, ordinary seeks alone cannot verify that condition.

After staging the clips, run `PlayerZoomViewportTest` on an emulator that supports rotation. The test checks the decoded portrait frame immediately after a paused seek and again after 400 ms. The other two cases exercise the four corners at 4×, position, volume, lock and subtitles. For an additional split-screen check, run a single corner test with `-e playerSplit true` and use Recents to put the activity in split screen within 75 seconds. To return focus to the test window, tap the blank margin to the right of the 320 dp pane. Tapping the video also toggles its controls.

```bash
adb -s "$SERIAL" shell am instrument -w -r -e playerRotation true \
  -e class gomeng.dev.stashplayer.feature.player.PlayerZoomViewportTest \
  "$test_app.test/androidx.test.runner.AndroidJUnitRunner"
```

`ExactSeekPlaybackTest` and `ShortsLifecycleTest` each read and delete `cache/seek-test.json` once. Run them separately, supplying a fresh file each time. For a local stream, use a seekable clip with audio and video lasting at least 90 seconds. Point `uri` at the clip and set `headers` to an empty JSON object. For an authorized test account, pipe the JSON to the app privately and omit all header values and URLs from the logs. Remove the cache file if a run is interrupted.

For example, serve the non-sensitive landscape clip as `pattern.mp4` from a loopback HTTP server with byte range support. With host port 51855 free for the test server, run the following in a subshell. The port mapping belongs to this test only.

```bash
(
  set -eu
  adb -s "$SERIAL" shell run-as "$test_app" sh -c "'test ! -e cache/seek-test.json'"
  adb -s "$SERIAL" reverse --no-rebind tcp:51855 tcp:51855
  trap 'adb -s "$SERIAL" shell run-as "$test_app" rm -f cache/seek-test.json; adb -s "$SERIAL" reverse --remove tcp:51855' EXIT
  adb -s "$SERIAL" shell run-as "$test_app" mkdir -p cache
  for suite in core.player.ExactSeekPlaybackTest feature.shorts.ShortsLifecycleTest; do
    printf '%s\n' '{"uri":"http://127.0.0.1:51855/pattern.mp4","headers":{}}' |
      adb -s "$SERIAL" shell -T run-as "$test_app" tee cache/seek-test.json >/dev/null
    result=$(adb -s "$SERIAL" shell am instrument -w -r -e rotateOnSeek true \
      -e class "gomeng.dev.stashplayer.$suite" "$test_app.test/androidx.test.runner.AndroidJUnitRunner")
    printf '%s\n' "$result" | grep '^INSTRUMENTATION_STATUS_CODE:'
    printf '%s\n' "$result" | grep -q '^INSTRUMENTATION_STATUS_CODE: 0'
    printf '%s\n' "$result" | grep -q '^OK (1 test)'
    adb -s "$SERIAL" shell run-as "$test_app" sh -c "'test ! -e cache/seek-test.json'"
  done
)
```

Check all ten fixed `SeekTiming` targets and the five `touch=` inputs for the rendered first frame, resumed audio, timestamp error and largest gap between consecutive frames. The rapid input measures the last of two consecutive double taps. On a rotatable phone emulator add `-e rotateOnSeek true` to request the opposite orientation at that commit. Look for `touch=rapid-rotate` followed by `moving=true`. The Compose test host uses the same orientation change policy as MainActivity. A direct stream test does not open the watch route or update server history. Report synthetic and server measurements separately. The optional `-e coldServerStartup true` extends the initial prepare timeout only. After the tests, remove only the fixtures from the isolated test app.

```bash
adb -s "$SERIAL" shell run-as gomeng.dev.stashplayer.uitest.debug rm -f \
  files/device-short-fixture.mp4 files/device-player-fixture.mp4 files/device-player-segment.ts cache/seek-test.json
```

### Account switch across processes

The regular run opens the local test data twice within one process. To check a process restart, run the two phases below on the same test package. The first writes private test files and a temporary key alias. The second checks both accounts on the primary and fallback routes and removes the test data.

```bash
account_id=$(uuidgen)
for phase in seed reopen; do
  adb -s "$SERIAL" shell am instrument -w \
    -e class gomeng.dev.stashplayer.core.network.AccountSwitchRaceTest \
    -e accountPhase "$phase" -e accountFixture "$account_id" \
    "$test_app.test/androidx.test.runner.AndroidJUnitRunner"
done
```

## Release build

The tag workflow signs the APK, publishes a filtered source snapshot and attaches the APK to the release. For a local signed build, supply `ANDROID_SIGNING_KEYSTORE_BASE64`, `ANDROID_SIGNING_STORE_PASSWORD`, `ANDROID_SIGNING_KEY_ALIAS` and `ANDROID_SIGNING_KEY_PASSWORD` through a secret store, then run `./gradlew --no-daemon :app:assembleRelease`. A build without signing credentials produces an unsigned APK.

For an upgrade, keep the application ID and signing identity, increment the Android version code and choose a version name higher than every installed release. The in-app updater compares numeric version name components. Validate the in-place upgrade with saved profiles, library items, history and playlists before publishing changes to storage.
