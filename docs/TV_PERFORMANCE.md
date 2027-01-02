# Android TV performance checks

All measurements are from a temporary Android 16 TV emulator with a 1920 × 1080 display at 60 Hz, 2 GiB guest RAM and host GPU acceleration. The Windows host has four physical CPU cores. Runs use the locally signed, optimized benchmark APK. The app data and source accounts used in each private test were isolated in a disposable emulator. No account details are required to read these results.

The targets are Home ready in less than 3 seconds after a cold start, video visible in less than 2 seconds after a channel key, and sustained 60 FPS for a 60 FPS source. See [TV testing](TV_TESTING.md) for the commands. Times in this report include user-facing delays. They do not represent a guarantee across devices or providers.

## Diagnostic runs before the last provider changes

The two-core emulator used the default Android install compilation state. The demo library recorded three cold Home timings of 1.759, 1.130 and 1.308 seconds. Two additional launches classified by Android as warm were excluded. Five of six switches between the public HLS and Widevine DASH channels came in under two seconds. The slowest took 2.119 seconds. A 12-key Home navigation run recorded 37 janky frames out of 126. UI animation and decoded video are measured separately.

| Source | Live entries | Import | Cold Home, 4 runs | Initial video | Channel switches under 2 s |
| --- | ---: | ---: | ---: | ---: | ---: |
| Xtream | 57,188 | 29.10 s | 1.44–2.02 s | 2.27 s | 4/6 |
| Stalker, MAG254 | 43,356 | 27.06 s | 1.85–2.91 s | 1.92 s | 3/6 |

Xtream reached the catalog stage in 19.29 seconds. Guide processing and finalization added 9.80 seconds. The sixth switch failed on a malformed manifest after 11.42 seconds. Stalker finished live-channel ingestion in 16.81 seconds. Featured movies and series added 5.11 seconds, then EPG processing added another 5.13 seconds. The slowest Stalker switch spent 0.52 seconds before Media3 preparation and 3.54 seconds from preparation to the first frame. This latter interval includes networking, buffering and decoding.

### Regional playback

The two playlist tests used a VPN endpoint in India. These are responses from the tested sources, with no inference about why the upstream server rejected particular requests.

* Playlist A imported 25 HLS entries in 0.91 seconds with no playlist-level DRM declarations. Both sampled channels received HTTP 403. Automatic retries stretched the failures to 13.95 and 14.09 seconds.
* Playlist B imported 1,554 entries in 9.91 seconds, including 1,439 with DRM metadata. A non-DRM 1080p25 stream opened in 3.69 seconds with zero drops during the sample. Another returned HTTP 474. All six sampled ClearKey entries received HTTP 450 before a frame was rendered. This does not establish ClearKey playback latency.
* The public [GitHub test M3U](https://github.com/trial/m3u/blob/main/test.m3u) also imported successfully in a separate run. The first two HLS entries played. The third returned HTTP 404 and the app displayed its offline warning.

### Extended playback comparison

These earlier runs use the same 720p60 silent HLS counter. Both kept the original foreground process playing at every 30-second sample for 15 minutes. App UI frame totals stayed flat while the controls were hidden. The figures exclude initial decoder startup and use actual elapsed sample times.

| Guest CPUs | Decoder FPS | Frames rendered | Frames dropped | Sampled display gaps over 25 ms | Peak sampled PSS |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 2 | 55.49 | 49,972 | 4,062 | 514 / 3,902 | 80.0 MiB |
| 4 | 49.53 | 44,632 | 9,583 | 783 / 3,904 | 85.9 MiB |

The four-core run overlapped opening the VPN client on the host. That interval experienced pronounced frame loss. The CPU count alone cannot explain the difference. Multiple launches also exceeded three seconds in this configuration. The normal two-core AVD remains unchanged. The earlier eight-switch tests on the local signal ranged from 0.84 to 1.04 seconds with two CPUs and 0.78 to 1.07 seconds with four.

## Retest after the playback and catalog changes

These measurements precede the codebase refactor. They used the default two-core Android 16 TV emulator and the normal install compilation state. No forced ahead-of-time compilation was used. Cold startup ends when Home has focus. Switch time starts at the channel key and ends at the first rendered frame, including debounce.

| Source | Live entries | Import | Cold Home | Switches under 2 s | Switch range |
| --- | ---: | ---: | ---: | ---: | ---: |
| Local 720p60 HLS | — | — | 1.131–1.254 s (5/5) | 8/8 | 0.583–0.764 s |
| Xtream | 57,188 | 28.157 s | 1.297–2.629 s (4/4) | 2/6 | 1.194–7.541 s |
| Stalker | 43,356 | 23.600 s | 1.308–2.370 s (4/4) | 3/6 | 1.656–3.727 s |

All 13 cold starts met the three-second target. The private sources met the two-second switch target on 5 of 12 attempts. Xtream reached player preparation in 175–212 ms. One slow switch included a network connection failure (Media3 error 2001) before playback recovered. The preparation-to-frame interval includes network, buffering and decoder work. These trials cannot isolate the contribution of each.

The first local tune took 0.852 seconds. On the same local signal, a 15-minute run rendered 52,409 frames over 900.559 seconds (58.20 FPS) and dropped 1,621 frames (3.00%). Startup frames were excluded. All 31 samples found the same foreground process. Peak sampled PSS was 77,901 KiB. With controls hidden, the UI frame count stayed at 209. Of 3,897 sampled display intervals, 332 exceeded 25 ms. The separate 12-key Home navigation check reported 22 janky frames out of 130, a median of 18 ms and a 95th percentile of 34 ms. Neither test established stable 60 FPS.

### Recovery and DRM checks

* A controlled local Xtream fixture returned a malformed HLS manifest (Media3 error 3002). One switch to the provider's MPEG-TS transport produced a first frame at 1.797 seconds. A separate HTTP 403 stopped after one attempt in 3.379 seconds.
* The built-in public ClearKey demo reached first frame in 1.496 and 3.047 seconds. Both attempts then failed after about 7.7 seconds with Media3 error 6006 and `MediaCodec.CryptoException`. Sustained ClearKey playback remains unverified. The private playlist's HTTP 450 responses occurred before playback and are a separate failure.

## Verification after the feature refactor

The optimized build ran on a fresh read-only instance of the two-core TV emulator with the same local 720p60 HLS source. Importing five channels took 295 ms. This check used the local signal only. The private-source results above are from the preceding build.

| Check | Result |
| --- | --- |
| Cold Home, five Android-classified cold starts | 2.597, 1.302, 1.175, 1.110 and 1.155 s |
| Home navigation, 12 directional keys | 16 of 132 frames janky, median 17 ms, p95 28 ms |
| Initial tune | 1.716 s |
| Channel changes, eight remote presses | 0.610, 0.562, 0.648, 0.587, 0.650, 0.675, 0.627 and 0.594 s |
| Continuous playback | 53,915 frames rendered in 900.449 s, 59.88 FPS |
| Decoder losses | 110 dropped (0.20%), 2 skipped |
| Slowest ten-second interval | 55.29 FPS |
| Sampled display intervals over 25 ms | 64 of 3,902 |
| Peak sampled PSS | 79,126 KiB |

The first three minutes were extended without restarting the player. The 15-minute calculation uses the first 91 consecutive ten-second decoder counters, excluding startup. All 31 health samples within that window found the app focused, and the UI frame counter stayed at 236 while controls were hidden. These results show fewer drops than the preceding run. They do not establish a locked 60 FPS or isolate the effect of the refactor from changes in host load.

The D-pad opened the mini-guide, moved focus from groups to channels and tuned the chosen channel. The full guide retained selection after returning from playback. Search returned all five channels. Changing the preferred stream output from HLS to MPEG-TS with the remote persisted across a forced stop and cold restart. The emulator recorded no VortixTV crash entries.

The debug and optimized benchmark APKs built successfully. All 69 tests passed with no skips, including the 100,000-entry catalog test, the Windows codec round trip with synthetic profiles and settings navigation. See the [Android feature map](ANDROID_ARCHITECTURE.md) for the new file locations.
