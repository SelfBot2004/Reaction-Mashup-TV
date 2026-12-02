# Project master specification

For the consolidated record of approved product decisions, exclusions, device constraints and verified implementation status, see [PROJECT_MASTER_SPEC.md](PROJECT_MASTER_SPEC.md). Keep this file and the detailed design documents aligned with it.

# Reaction Mashup TV

Reaction Mashup TV is an independent project based on the open-source SmartTube Android TV client.

## Upstream and attribution

- Upstream project: https://github.com/yuliskov/SmartTube
- Preserve the upstream MIT licence and all existing copyright notices.
- This project is not affiliated with or endorsed by SmartTube, Google, or YouTube.

## Branding progress

- Android TV launcher name: Reaction Mashup TV
- In-app browse title: Reaction Mashup TV
- Generated APK filenames: ReactionMashupTV
- Internal Java/Kotlin package names are intentionally unchanged for now to avoid breaking upstream integrations and provider authorities.
- Android application IDs have been separated from SmartTube for the default, beta, stable and F-Droid build variants. This allows both apps to be installed side by side.
- Release signing and update identity still need their own configuration before distribution. Firebase configuration, if used, must match the new application IDs.

## Product direction

The intended reaction wall supports **1 to 16 reactor videos**, alongside one original video:

- The original video is the master timeline and primary soundtrack.
- Reactor tiles automatically rearrange into a compact grid as the count changes, up to 16.
- Each reactor is intended to have independent volume and mute controls.
- Users will be able to add, remove and replace reactors.
- Candidate reaction discovery will require user approval and replacement controls.
- Audio matching will estimate each reaction's offset against the original.
- Drift monitoring and correction will keep reactions aligned during playback.
- The layout should adapt to TV capabilities; devices that cannot decode all streams must fall back to fewer or lower-resolution reactors.

## Implementation sequence

1. Complete app identity migration: application IDs, Firebase configuration decision, launcher icon/banner, release signing and update channel.
2. [In progress] Add a separate reaction-wall mode without disturbing standard playback. The wall preview now has a dedicated original-video panel, a dynamic reactor grid supporting 1-16 slots, on-screen add/remove count controls and TV remote focus navigation. Reactor tiles now have consistent outer spacing, visible charcoal gutters, rounded individual frames and a stronger focus border. The tiles are still placeholders: source selection, video surfaces, real playback and audio mixing are not connected yet.
3. [In progress] Build the two-stream playback path. `ReactionPlayerSession` owns one independent ExoPlayer instance, its own `PlayerView`, muted-by-default audio, independent gain, explicit lifecycle/release handling and drift correction (small temporary speed corrections, larger safe seeks). `ReactionPlaybackCoordinator` now follows the existing SmartTube `PlayerEngine` as the master clock, periodically synchronises registered reaction sessions, follows master play/pause/speed and supports immediate resync after seeks. `ReactionWallActivity` detects the existing playback view without replacing the original player, starts/stops the coordinator with the Activity lifecycle, and releases it on exit. `ReactionMediaSourceResolver` has now been added: it uses SmartTube's existing YouTube format-info service and `ExoMediaSourceFactory` to resolve a video ID into a DASH, SABR, live manifest or progressive `MediaSource`, with main-thread callbacks and cancellation/release handling. The resolver is not yet wired to tile selection, and actual reaction sessions are still not attached to the wall. There is still no reaction-source picker or original-video surface inside the wall. This integration has not been verified on a TV. Next: connect a selected YouTube ID to a resolver and `ReactionPlayerSession`, attach it to a real tile, then verify two simultaneous video surfaces.
4. Implement audio alignment, confidence scoring and drift correction.
5. Scale to 16 reactors where device decoder and memory capacity permit; add independent audio mixing and capability-based fallbacks.
6. Implement the reactor discovery pipeline: compliant search connectors, candidate verification, source-offset estimation, ranking, user approval and automatic replacement.

## Audio fidelity and synchronization requirements

- The original video is the only master timeline and the only default soundtrack. Reactor audio starts muted so duplicate music cannot create echo, comb filtering or a hollow/tinny sound.
- Reactor commentary is opt-in, independently muted/levelled, and mixed with headroom; the original soundtrack must not be altered by default.
- Continuously monitor slave-player drift against the original player's media clock. Coordinate startup, pause/resume, seeks, buffering and speed changes; recover out-of-sync reactors by muting and resynchronizing them.
- Preserve the original audio path and channel layout where supported. Avoid unnecessary transcoding, forced mono, pitch/time processing, echo/reverb and clipping.
- Acceptance tests must measure A/V skew and long-run drift across startup, seek, pause/resume, buffering and source replacement. A claim of perfect sync on every TV/network is not technically honest; the goal is continuous detection and automatic recovery.
- Reactor speech should fade in/out automatically using voice-activity detection, with smooth transitions and manual overrides; all active reactors should be loudness-matched for consistent perceived speech level.
- In pause-to-talk mode, pausing the original freezes its picture and stops its soundtrack while selected reactor video/commentary continues; resynchronise reactors before returning to normal playback.
- Fade the original soundtrack in over 2–3 seconds at the start of a new session; do not add an outro or end fade.
- Commentary should sit below the original music but remain intelligible. The original soundtrack stays the priority and is never ducked by default; optional gentle ducking can be enabled by the user.
- A layered fallback must protect the original playback: full wall → reduced resolution/frame rate/reactor count → audio-first or one-reaction mode → original-only safe mode. Failed/out-of-sync reactors are muted and isolated; the original audio must continue uninterrupted.
- See [REACTION_AUDIO_SYNC_DESIGN.md](REACTION_AUDIO_SYNC_DESIGN.md) for speech detection, loudness matching, multi-speaker handling and recovery rules.
- Detailed design and acceptance criteria: [REACTION_AUDIO_SYNC_DESIGN.md](REACTION_AUDIO_SYNC_DESIGN.md). These are requirements only; the wall currently remains a UI preview without connected playback or audio routing.


## Target TV profile and adaptive stream quality

- Current test target: **Digihome 50T21UHDA**, 50-inch 4K UHD panel, Android TV 11 (Cosmos), connected over Ethernet.
- The reported Google speed test was **339.7 Mbps download, 107.6 Mbps upload and 8 ms latency**. This is ample network headroom if the measurement was taken on the TV itself; it does not establish the TV's video-decoder or memory capacity.
- Available third-party board references associate this model with a Vestel 17MB170 mainboard, but the exact SoC, RAM and simultaneous hardware-decoder limits are not yet verified. Do not infer 16-stream capability from the board identification alone.
- Start reactor streams at **480p** for the initial 16-tile profile. Promote to **720p** only when runtime tests show stable frame delivery, memory/CPU headroom, low buffering and acceptable sync. Keep the original video at the best sustainable quality and prioritise it over reactor resolution.
- Adapt quality per device and load: reduce reactor resolution/frame rate or active decoder count before degrading the original. A selected/focused reactor may receive a higher resolution when resources allow. Record actual supported decoder counts during testing rather than hard-coding an assumed maximum.
- Test 1, 2, 4, 8 and 16 reactors on the actual TV, measuring dropped frames, decoder failures, buffering, sync drift, memory and thermal behaviour. Ethernet improves connection consistency but cannot remove decoder or CPU limits.


## Automatic detection and adaptive operation

- The wall should auto-detect Android TV model/build, memory pressure, available hardware video decoders and supported codec profiles, then validate real concurrent decoder capacity with a staged test. Reported codec support alone is not enough to assume a given number of simultaneous streams.
- Measure live network performance from the TV's actual playback path: throughput, latency/jitter where available, stalls, time-to-first-frame and rebuffering. Treat external speed-test figures as context, not a guarantee.
- Automatically choose the highest stable reactor quality and count while reserving resources for the original. Start high-count walls conservatively at 480p; promote to 720p only after sustained healthy playback. Reduce reactor load before reducing original quality.
- Re-check on output-route changes, network degradation, thermal/memory pressure, decoder errors and stream-count changes. Use hysteresis/cooldowns and gradual recovery to avoid quality oscillation.
- Continuously validate each reaction's content alignment using timestamps plus audio fingerprint/correlation and visual scene checks where available. Track per-reactor offset confidence, drift, A/V skew, buffering, dropped frames and decoder health.
- Detect wrong-scene alignment, timeline discontinuities, ad insertion, source changes, pause/resume, seeks and speed changes. Recalculate offsets when the master source/timeline changes; never blindly reuse stale offsets.
- Automatically mute and resynchronise an out-of-sync reactor; park it after repeated failures. A single failed tile must never interrupt the original video or soundtrack.
- Display unobtrusive per-tile sync/health status and the current automatic quality/concurrency mode. Low-confidence matches must remain muted or request user correction rather than guessing.
- See [REACTION_AUDIO_SYNC_DESIGN.md](REACTION_AUDIO_SYNC_DESIGN.md) for the detailed calibration, matching, monitoring and recovery design. These remain design requirements until implemented and tested.

## Reactor sourcing and discovery

- Find reactions to the exact original video using title/creator/transcript query expansion and permitted platform search sources.
- Require exact-version matching: a live-show source must match that specific performance (not the studio track or another concert), and alternate edits/releases/recordings must be distinguished. Uncertain versions stay out of automatic selection and appear separately as labelled alternatives for user approval.
- Use song/artist credits, original-source links and any credited event/venue/date in candidate descriptions as additional evidence. A song-credit match alone must never prove an exact recording or live performance; verify the actual candidate content as well.
- Verify candidates using multiple independent signals: metadata/transcript sequence, multi-window audio fingerprints, visual scene matching and consistent editorial offsets.
- Rank by verified source match and offset confidence first; popularity is only a minor tie-breaker. Deduplicate re-uploads and diversify creators.
- Optionally apply a modest, opt-in familiarity boost to creators/channels in the user's connected or supplied watch history. Keep source verification as a hard gate, explain the boost, and provide controls to pause/clear it or discover new creators.
- Require user approval for candidates without high-confidence verification. Unavailable or unsupported videos must not be inserted into the wall.
- Continuously re-check source alignment after admission; mute and park candidates that drift, show the wrong section or repeatedly fail.
- See [REACTION_DISCOVERY_ALGORITHM.md](REACTION_DISCOVERY_ALGORITHM.md) for the complete algorithm, scoring, compliance rules and test plan. This is a design specification, not an implemented feature.


- Add a dedicated **Reactor Selection** screen: browse verified reaction thumbnails, tick/untick individual candidates, see a selected count, review/remove/reorder choices, then confirm.
- On confirmation, automatically arrange the chosen reactors into a clean, evenly spaced grid sized for the selection and actual device capability. Keep the original video prominent and master; it is not counted as a reactor slot.
- Support D-pad navigation and clear focus/selection states on Android TV. Let users replace/remove a reactor during playback and reflow the grid without restarting the original.
- Never silently add, replace or drop a reactor. Explain capacity limits and preserve the original playback if a selected stream fails.


## Selected YouTube feature integrations

The current selected viewer features are: built-in audio equaliser, volume normalisation, timestamp bookmarks and automatic chapter generation. Viewer-created/community-submitted chapters have been removed from scope. Custom playback speeds are also excluded.

See [YOUTUBE_FEATURES_INTEGRATION.md](YOUTUBE_FEATURES_INTEGRATION.md) for implementation status and acceptance criteria.

## Google/YouTube account sign-in

- Provide a SmartTube-style TV sign-in screen with both a scannable QR code and a short manual user code.
- Let the user complete authorisation on their phone/computer browser; the TV should detect approval and finish sign-in automatically.
- Never ask the user to enter their Google password into the app. Use only supported authorisation methods, least-privilege scopes and secure Android token storage.
- Reuse and validate the inherited SmartTube sign-in flow where compatible with the fork's package identity and current Google authorisation policies.
- Include expiry/retry, cancel, sign-out, reconnect and revoked-access handling. Do not promise access to unsupported Google account data.
- See [ACCOUNT_SIGN_IN_DESIGN.md](ACCOUNT_SIGN_IN_DESIGN.md) for the security requirements and end-to-end acceptance tests. This is a design requirement; fork-specific login has not yet been verified end-to-end.

## Technical caution

Do not assume that the existing single-video YouTube playback path can be multiplied into 17 independent streams. Validate supported playback access, API terms, content rights, decoder capacity and audio routing before implementing the full experience.


## UI quality and brand integration

- The interface direction is **SmartTube familiarity, clearer hierarchy, Reaction Mashup TV identity**: retain the proven Android TV navigation and playback patterns while making the fork feel like one cohesive product.
- Apply the Reaction Mashup TV identity consistently across launcher icon/banner, in-app header, browsing, settings, sign-in, dialogs, empty/error states and Reaction Wall. Renaming the app alone is not considered complete branding.
- Keep the current dark, TV-friendly foundation and restrained green accent as the initial direction; centralise colour, typography, spacing, icon and component tokens rather than hard-coding styles screen by screen.
- Integrate Reaction Wall and Reactor Selection into the existing navigation and shared UI components. Do not make them feel like disconnected utilities or regress standard SmartTube-derived browsing and playback.
- Prioritise sofa-distance readability, D-pad focus order, clear focus versus selection states, predictable Back behaviour and low-clutter overlays.
- Keep the original video visually primary in every wall layout. Reactor tiles, sync states and controls must be consistent, readable and unobtrusive.
- Audit inherited SmartTube themes/components first, then establish shared brand assets and tokens, integrate screens, and test on the actual Digihome TV before adding decorative polish.
- See [UI_BRANDING_DESIGN.md](UI_BRANDING_DESIGN.md) for the detailed screen, interaction, accessibility and acceptance requirements. This is a design specification; the current wall activity remains a preview and has not yet been fully integrated or visually audited.

## Selected YouTube feature integrations

The selected wishlist features are being integrated into the existing playback app (custom playback speeds were removed from the selection):

- **Built-in equaliser:** initial Android audio-effect backend added and attached to the active ExoPlayer audio session. User-facing controls, named profiles and persistence remain to be implemented. Some TV audio paths may not expose platform effects.
- **Volume normalisation:** design and implementation requirements documented. No loudness analyser is wired yet; a fixed gain boost will not be presented as normalisation.
- **Timestamp bookmarks:** local bookmark storage added for video ID/title, timestamp, name and description. Player action, editor and dedicated library screen remain to be connected.
- **Automatic chapters:** requires a permitted transcript/audio/visual analysis pipeline and creator edit/disable controls. Not implemented yet.

See [YOUTUBE_FEATURES_INTEGRATION.md](YOUTUBE_FEATURES_INTEGRATION.md) for the integration sequence, technical boundaries and acceptance criteria.
