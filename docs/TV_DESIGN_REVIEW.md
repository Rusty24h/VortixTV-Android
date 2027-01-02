# VortixTV interface review

## Direction

* **Product** — People watch live channels and manage their own TV libraries with a remote.
* **Character** — Quiet, precise, legible at a distance.
* **World** — A broadcast monitor in a dim room. The image carries the colour and the controls stay easy to find.
* **Moments** — Real channel identities on Home and the actual contents of a playlist in Settings.
* **Signature** — A channel number in a fixed position identifies the station even when artwork is missing.

## Findings from the TV emulator

* Settings navigation mixed routine playback controls with installation and maintenance.
* Long summaries under each section repeated the controls below and truncated on narrow screens.
* Small, tracked capitals made section labels look like secondary information.
* Outlined chips, bright status badges and keyboard focus competed for attention.
* Playback forced the viewer to cross several choices per row. Buffer size spilled onto a second line.
* The decoder readout put a green codec list ahead of the controls.
* The playlist page mixed service credentials with everyday source actions.
* The source summary exposed device identifiers and compressed the useful channel counts into small text.
* The default Home artwork repeated the same initial for different stations with similar names.
* Shared buttons changed size on focus, and strong outlines gave secondary actions the weight of primary ones.

## Layout and materials

On TV, keep the main navigation at the edge. Group related settings in a single column and give the remaining width to their values. On phones, categories scroll horizontally above a full-width list.

```text
TV      │ Settings           │ Playback
        │ Playlists          │ Streaming
        │ Playback           │ Stream format            HLS  ›
        │ TV guide           │ Buffer size           Normal  ›
        │ Subtitles          │ External player          Off  ›
```

Use the existing Outfit headings and Plus Jakarta Sans controls. Use tabular figures for comparable counts. The default palette uses canvas `#06080D`, surface `#13161D`, primary text `#F6F8FC`, secondary text `#B6BFCC`, muted text `#96A1B2` and the viewer's chosen Vortix accent. Preserve custom focus colours.

An early layout kept all the settings choices visible. At TV distance the repeated buttons obscured which values were saved. A single value per row with an on-demand picker makes the selection easier to read and leaves the bright fill for the remote cursor.

## Changes by pass

1. **Spacing.** Align the section and detail headings within 52 dp. Standard preference rows start at 56 dp and grow for large text. Put 16 dp between the label and a switch.
2. **Colour.** Use neutral surfaces and quiet separators in Settings. The focus fill follows the viewer's chosen highlight. A subtler background marks the open section when the cursor is elsewhere.
3. **Icons.** Use a consistent 20 dp outline set in the section rail. Label playlist actions so the viewer can distinguish edit, sync and delete from a distance.
4. **Copy.** Cut the repeated subtitle under each section name. Shorten activation, refresh, remote and subtitle labels. Keep the technical information a viewer needs to troubleshoot playback.
5. **Type.** Replace spaced capitals and miniature codec text with sentence-case headings and legible values. Use tabular numerals for the source totals.
6. **Layout.** Put playback and guide controls directly below playlists. Move Trakt and TMDB to a dedicated section. Group streaming choices ahead of decoder diagnostics. On a compact display, the shortcuts and playlist actions wrap independently.
7. **Details.** Give each preference one current value. In a picker a check marks the saved value while a solid fill shows where OK will act. The playlist summary leaves credentials and device identifiers out of view. Deleting a playlist requires confirmation.
8. **Visuals.** Keep real station logos and programme artwork. If a live station has no logo, use its channel number when available. The same treatment appears in the featured area and on the shelf. No generated imagery is required.
9. **Motion.** Remove spring enlargement from shared TV buttons, cards, filter chips and icon buttons. The remote cursor changes fill or outline in place.

## Remote behaviour

Use Up and Down to browse categories. Right or OK enters the chosen category on an English TV layout. The horizontal direction mirrors in right-to-left layouts. OK on a value opens the picker. Choose an option or press Back to dismiss it. Back from the detail pane returns to the open category.

## Verification

The debug build passed 70 tests with no skips. These include the 43 language bundles, the settings section traversal, reopening a changed stream format, and a compact 360 dp playlist view with Arabic, right-to-left layout and 125% text size. The compact test checks the actions and confirmation flow. It does not establish visual quality for every locale.

On a disposable 1080p Android TV emulator the English rail fit all 13 entries at the default scale. The D-pad opened Playback and the guide settings. Back returned to the chosen category. A changed stream format survived installing the updated debug build over the previous one. Dismissing the buffer picker preserved the saved value and restored focus. The remote opened the delete confirmation with Cancel focused. The test playlist was still available in the live guide afterwards. The emulator recorded no app crashes.

These were interface checks using a local five-channel signal. The performance figures from earlier builds in [TV performance](TV_PERFORMANCE.md) predate this visual pass.

## Home, guide, player and library

The first emulator review found duplicate years in film titles, a full row of sort choices above the catalog, repeated live badges and tiny program times in the guide. A short rolling stream could look like a film that was about to end. Radio animated a meter before a station was playing.

The design keeps the station or title as the main point of reference. Home gives the most space to the featured image. The guide prioritizes reading across a row. The player keeps the center of the picture clear. The catalog gives that space to the posters.

1. **Spacing.** Align channel numbers in a fixed column. Use 16 dp gaps between posters and keep the TV controls inside the existing safe area.
2. **Colour.** Use graphite behind the content, white for titles and the viewer’s accent for active values and elapsed time. Keep recording and favorite indicators distinct.
3. **Icons.** Give secondary actions like saving a title, changing channels and opening search accessible names. Leave the main action visible as a verb.
4. **Copy.** Show the year once and strip a matching episode number prefix only when it repeats the displayed number. Use the names supplied by the playlist.
5. **Type.** Use tabular times, larger guide labels and the same heading scale across destinations.
6. **Layout.** Keep category navigation beside four posters at 960 dp. Move playlist and sort choices into pickers. Show seasons and episodes ahead of discovery links. The DVR overview shows populated sections and keeps each section available in the menu.
7. **Details.** A check marks the saved choice. Focus follows the remote and returns to the menu when it closes. Display the current program using the global and per-channel offsets. Keep a separate seek control for seekable playback.
8. **Visuals.** Show the provider’s artwork when available. Missing posters use the existing optional metadata lookup, with its low-memory and request limits. Leave unmatched titles readable. Station numbers follow the viewer’s visibility setting.
9. **Motion.** Keep focus changes in place and remove the idle Radio animation.

### Emulator run

The disposable 1080p Android TV emulator used the built-in demo playlist, a TV remote and touch input. Playback included a movie, an episode in season two and channel 201. A title without artwork remained browsable. Search for *Sintel* returned a live channel and a movie. The guide navigated from a channel to the current programme and then to the next slot. The season and movie screens preserved playback position.

The final debug build passed 76 tests with no skips. The new checks cover poster and episode titles, progress and seek controls, playlist selection, focus restoration and DVR history confirmation. On the emulator, choosing Top rated put the 8.5 film first. Reopening the picker focused Top rated and Back returned to the sort control. The same focus restoration worked for the stream format in Settings. Both touch and D-pad playback returned to channel 201. The DVR rail opened the section picker control with All focused. Clear history opened with Cancel focused. Dismissing it preserved the history entry. Radio and Multi-View were checked for navigation and layout only.

The timing script recorded these cold launches with the demo library populated. Times run from process creation until Home has an actionable item. The optimized run preceded the final changes to fallback text, Search thumbnails, guide selection and DVR focus and confirmation.

| Build | Home ready in milliseconds |
| --- | --- |
| Debug | 5380, 4991, 5026 |
| Optimized benchmark | 1074, 1089, 1054, 1714 |

The first unpopulated debug launch after boot took 8080 ms to display its window. That is a different measurement from Home readiness with a populated library.

During the optimized build, Android reported input timeouts in the emulator keyboard and then the debug app while typing a search. The captured main thread was waiting in Android’s frame renderer. The same input worked on the optimized build and two debug installs after compilation. No further timeout or app crash appeared in the logs. The root cause remains unconfirmed. No private provider, synchronization, channel-switch timing or sustained playback benchmark was run for this interface review.

Review method adapted from [Unslop by Damir Sokolovsky](https://heydamir.design/unslop), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
