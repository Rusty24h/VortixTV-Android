# Android TV checks

Run the debug build and tests from the project root with a configured Android SDK and JDK.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

For a larger catalog run, use a fresh PowerShell session. The environment variable increases the generated playlist from 1,000 to 100,000 channels. Gradle can reuse a previous test result when only an environment variable changes. The clean task below clears the unit test results for that variant.

```powershell
$env:VORTIX_STRESS = '1'
.\gradlew.bat :app:cleanTestDebugUnitTest :app:testDebugUnitTest --max-workers=2
Select-String 'Local synthetic playlist' app/build/test-results/testDebugUnitTest/TEST-com.example.ViewingTransferTest.xml
```

The test parses the input, inserts the channels into an in-memory Room database and searches for the last channel. Its printed search time excludes insertion, remote control input, debounce and rendering.

## Remote checks

Use a disposable Android TV emulator with a test playlist. The Add Source dialog also offers Open-Stream Demo. Availability of its public streams varies.

1. Start with a cold process. Wait for the library. Confirm Play, Watch or Resume has focus. Press Up and OK to edit Home.
2. Hide a row, move it above the first row and check that its arrow stays focused. Save with Done, reopen the editor and check the order and visibility. Back discards unsaved changes.
3. Play a film for more than 30 seconds. Press Back to inspect Resume and any available decoder badges. Return Home, resume the film and check the timeline. Finish a film and confirm it leaves Continue Watching.
4. Enter a live channel number and press OK. Change channels rapidly, stop and check the actual channel against the last selection. Open Audio / Subs and More Tools. Back should close the panel while video continues.
5. With a recordable test stream, choose Record in More Tools. Verify playback advances and Stop Recording becomes available. Stop it and check the recording in DVR.
6. Exercise the guide with the D-pad. Switch groups, inspect a program, start a channel and return to the same row.

## Performance checks

Use a disposable AVD with a populated library. The benchmark build uses release optimization and the local debug signing key. Never distribute it. Record the AVD, GPU mode, Android runtime compilation status, source, library size and cache state with results. Allow the emulator to finish booting before taking timings. Avoid other host CPU workloads.

```powershell
.\gradlew.bat :app:assembleBenchmark --max-workers=2
adb -s emulator-5562 install -r -t app/build/outputs/apk/benchmark/app-benchmark.apk
adb -s emulator-5562 shell dumpsys package com.rusty24h.vortixtv | Select-String '\[status='
.\tools\Test-TvTiming.ps1 -Serial emulator-5562 -Launches 5 -HomeNavigation |
    Export-Csv -Path build/tv-startup.csv -NoTypeInformation
```

Each run force-stops the app. Report Android's launch classification and window time separately from HOME_READY, which starts at process creation and ends when the Home action is laid out and TV focus is requested. A fresh process can reuse an Android task. Keep first install, subsequent cold starts and any manually precompiled runs separate. The Home navigation probe resets app frame statistics and alternates Right and Left twelve times.

### Controlled 60 FPS stream

Generate a silent, moving H.264 counter once with FFmpeg including libx264 and drawtext. Start the loopback server after encoding. Its 30-minute sequence runs from server start, so restart it before each extended run.

```powershell
python tools/tv_signal.py --encode (Get-Command ffmpeg.exe).Source
python tools/tv_signal.py
```

In another terminal run `adb -s emulator-5562 reverse tcp:18765 tcp:18765`. Add the M3U URL `http://127.0.0.1:18765/lab.m3u` in the emulator. The playlist has five offset channels numbered 901 through 905. Start at Home with Watch or Play focused, with no dialog open. The switch test alternates Channel Up and Channel Down. Run it separately on public channels with different codecs or hosts. A local signal isolates decoder and UI behavior from provider delays.

```powershell
.\tools\Test-TvTiming.ps1 -Serial emulator-5562 -Launches 0 -Channel 901 -Switches 8 |
    Export-Csv -Path build/tv-switches.csv -NoTypeInformation
Start-Sleep -Seconds 15
.\tools\Test-TvPlayback.ps1 -Serial emulator-5562 -DurationSeconds 900 -IntervalSeconds 30 -RequireVideo |
    Export-Csv -Path build/tv-playback.csv -NoTypeInformation
adb -s emulator-5562 reverse --remove tcp:18765
```

FIRST_FRAME measures initial tuning. CHANNEL_CHANGE measures the remote Channel Up or Down press through the first rendered frame, including key queuing and debounce. Keep failed tunes in the report. The timing script stops on missing events.

VortixVideo emits cumulative Media3 decoder counters every ten seconds in benchmark builds. The sampler checks the process, foreground window, memory and UI frame totals. With `-RequireVideo` it also fails on a stopped or stalled decoder. Use intervals longer than ten seconds and a duration evenly divisible by the interval. Calculate sustained FPS from changes in Rendered and SampleMs. Report the initial drop count and the increase separately. Live HLS positions move with the playlist window and may jump backward.

On supported AVDs SurfaceFlinger also exposes short samples of actual SurfaceView presentation intervals. SurfaceFps and SurfaceGapsOver25ms cover only those windows. Blank values mean the surface was unavailable. Android UI frame counters cover Compose rendering separately from video. A static player overlay should draw very few frames. Verify the stream's native frame rate before comparing it with the display refresh rate.

### Deterministic recovery checks

The same loopback server has a synthetic Xtream catalog. Use a separate test library, the server URL `http://127.0.0.1:18765`, and the literal placeholder `lab` for both fields. Choose HLS for live playback. No provider account is involved.

* On channel 1, the server returns malformed HLS and a playable 30-second MPEG-TS alternative. Expect one Media3 3002 error followed by a second PREPARE, a FIRST_FRAME and an advancing counter.
* Switch to channel 2. The endpoint rejects the request and the source configuration stays unchanged. Verify that the UI presents the HTTP 403 error without an automatic loop of further PREPARE events.

To time switches while already in the full-screen player, use `-Launches 0 -AlreadyPlaying -Switches 8` with the timing script. Use working channels for the timing script. The deliberate failures above should be checked in the benchmark log.

## Windows code compatibility

With a trusted Windows source checkout and Node supporting TypeScript imports, set `VORTIX_WINDOWS_CODEC` to the absolute path of `electron/services/vtxSync.ts` and run the test below. It uses generated example profiles in memory and never loads a desktop profile store. The Windows test skips when the variable is absent.

```powershell
.\gradlew.bat :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests com.example.PortableSyncTest
```

The portable VTX1 format carries source profiles and an accent theme between the two codecs. Base64 provides no confidentiality. Treat a code like a password. Android still reads earlier compressed codes. Windows does not import Android-specific viewing history through this format.

## Backup checks

Full Android JSON backups include Home row settings, watchlist additions and up to 60 recent, visible viewing entries per profile. Episode progress uses the existing shared episode store and is transferred with the primary profile's series. The compact VTX1 code and phone remote export omit viewing history.

Load the matching source catalog on the destination before importing viewing data. M3U items require an unambiguous title within a source and media type. Other providers use external IDs. Profiles match by name and kids mode. Unmatched items are skipped, and newer local progress wins. If the import created a source, sync its catalog and repeat the import. Backups can include provider credentials and viewing history. Keep test backups private.
