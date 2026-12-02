# Reaction Mashup TV — Project Master Specification

Last reconciled: 2 December 2026. This file consolidates decisions from the project conversations and the current repository. Detailed engineering documents remain authoritative for implementation specifics.

## Product definition

Reaction Mashup TV is an Android TV app forked from SmartTube. Preserve the familiar SmartTube browsing, remote navigation, playback controls and established playback infrastructure while adding a dedicated reaction-mashup experience. Do not build a separate generic video player from scratch.

Primary repository: https://github.com/SelfBot2004/Reaction-Mashup-TV
Superseded idea repository: https://github.com/SelfBot2004/Youtube-Reaction-Mashup-ATV-idea
Upstream: https://github.com/yuliskov/SmartTube

The app must install alongside the normal SmartTube app without replacing it or conflicting with its package identity, data or updates. Preserve upstream copyright and licence notices and do not imply endorsement by SmartTube, Google or YouTube.

## Reaction wall — approved core experience

- Initial/default layout: one original/master video in the centre, surrounded by four reaction videos (a five-stream quad-wall composition).
- The original video is the visual and playback master. Reactors are supporting content.
- The original video's soundtrack is the clean, uninterrupted default soundtrack.
- Reactor commentary is a separate secondary audio mix. Each reactor has its own volume and mute control; reactors start muted until deliberately enabled.
- The original soundtrack must never be ducked, altered, phase-cancelled or degraded by reactor commentary or processing.
- User-approved scope allows the wall to grow from the initial four reactors towards a maximum of 16 reactors, but only after staged device capability testing. Do not promise 16 simultaneous streams on every TV.
- Responsive grid layout, clear tile states, readable TV-distance labels, D-pad navigation, predictable focus, and no autoplay merely because a tile is focused.
- Every reactor webcam/video must sit in its own distinct rounded tile with a consistent visible gap (charcoal gutter) between neighbouring tiles; never let adjacent feeds touch or visually merge. Use a subtle individual border, with a stronger accent border only for the focused tile. Keep spacing proportionate so tiles remain large and readable at TV distance.
- The original video does not count against the reactor count.

## Playback, audio and synchronisation requirements

- Original player is the master clock; reaction players are slaves.
- Estimate offsets before coordinated start; wait for readiness; continuously monitor drift.
- Correct small drift conservatively. Use safe reseek for larger drift; mute reactors that are materially out of sync or low-confidence.
- Propagate master pause, seek, stall, playback-speed changes, end-of-video and resume events to reactors.
- Account for output-route latency where possible.
- Detect timeline resets, inserted ads, seeks, speed changes, stalls, pause/resume and source replacement.
- Track each reactor's health/alignment with states such as Syncing, Synced, Correcting, Buffering, Low confidence and Parked.
- Speech-aware commentary gating is required: VAD with smooth attack/release/hangover; VAD is not source separation.
- Match reactor loudness using LUFS/RMS rather than peak-only matching; do not boost noise.
- When several reactors speak simultaneously, use fair gain/active-speaker limits and a limiter on the commentary bus only.
- Optional pause-to-talk mode: pausing the master freezes its picture and soundtrack while selected reactors continue; VAD gates their speech. Resuming the master realigns reactors muted before normal commentary resumes. An option may pause all streams.
- Fade the original soundtrack in over roughly 2–3 seconds at session start if enabled; no forced outro fade.
- Fallback ladder: full wall → lower reactor resolution/frame rate/count → audio-first reactions → single reaction → original-only safe mode. Preserve the original playback at every stage.
- Perfect synchronisation cannot be guaranteed on every TV, network or source; communicate low confidence rather than pretending.

See REACTION_AUDIO_SYNC_DESIGN.md.

## Device and performance target

Known target TV: Digihome 50T21UHDA, 50-inch 4K UHD, Android TV 11 (Cosmos), Ethernet. A reported speed test was 339.7 Mbps down, 107.6 Mbps up and 8 ms latency (London server); this is network headroom only and does not prove decoder concurrency. Exact SoC, RAM and simultaneous decoder capacity are unverified.

- Probe actual MediaCodec support and real decoder concurrency, not just advertised capability.
- Test staged stream counts: 1, 2, 4, 8, 16.
- Reserve decoder and bandwidth headroom for the original. Start high tile counts conservatively (e.g. 480p); promote only after sustained stability.
- Re-check thermal state, memory, output route, network quality, decoder errors and stream count.
- Preserve original quality above reactor quality.
- Test on the actual TV. Never infer exact chipset capability from board guesses.

## Reaction discovery and verification

- Automatically discover candidate reaction videos, but show the user a review/approval stage before adding them.
- Exact-version matching is a hard requirement: same song/video/version, live performance/venue/date, cover, remix or edit must be verified. Credits alone do not prove an exact match. Alternative versions are opt-in, not silent substitutions.
- Rank candidates by exact-match confidence, timing/alignment confidence, source quality, audio quality, and availability. User blocks and explicit selection override ranking.
- Familiar Creator Boost is a modest preference only (maximum 10%); it must never override exact-match, sync, playback, or user-exclusion gates.
- Familiar Creator Boost uses only watch history the user explicitly supplies or connects. Do not assume the app can automatically read YouTube watch history. Process locally where possible; keep derived creator preferences minimal and provide pause, clear, exclude, disconnect and delete controls. No sensitive-trait inference.
- Discovery modes: Familiar creators, Balanced (default), Discover new creators.
- Separate direct-watch creators from compilation publishers. Do not mistake compilation channels for reactors.
- User-confirmed direct-watch music reaction creators include: InnaSoloMusic, The Wolf HunterZ, Double Take Reacts, The Vocalyst, AileenSenpai, Slashley, Abigirl Reacts, Lilly Jane Reacts, Kathryn Layne Reacts, Rebeka Luize Budlevska, Just Jen Reacts, The Fairy Voice Mother, Songs From A Suitcase and Tara Simon Studios. BabantheKidd was lower-confidence. Lilly Jane Reacts was specifically confirmed by the user.
- Compilation channels/publishers are not direct reactor preferences; Derek Brooks was explicitly excluded as a compilation publisher.
- A preliminary cross-check of three watched compilation descriptions found repeat appearances by Alex Hefner, King KTF, No Life Shaq, Trash Talkers, The Charismatic Voice, StaceyRPG, Sing With Emma Today and Jamel_AKA_Jamal. This is provisional evidence, not a comprehensive ranking. Count unique compilation videos, resolve aliases, and never reward a publisher for listing its own contributors.
- Candidate picker: browse thumbnails with creator/title/match status; tick/untick; show selected count; review/remove/reorder/replace; confirm; auto-format a clean grid. No silent add/drop. Explain capacity limits and offer replacements on failure.

See REACTION_DISCOVERY_ALGORITHM.md.

## UI and branding

- User-approved palette:
  - Charcoal base #111613
  - Dark surface #1C2420
  - Raised surface #26332B
  - Electric green #39D98A
  - Deep green #1D6B48
  - Primary text #F4F7F5
  - Secondary text #AAB8AF
- Keep SmartTube familiarity but improve hierarchy, polish and app identity.
- Apply identity consistently to launcher icon, Android TV banner, wordmark, headers, browsing, sign-in, settings, dialogs, empty/error states and About screen.
- Sofa-distance readability, clear focus vs selected states, Android TV D-pad and Back behaviour, content-first layout and low-clutter overlays.
- Keep the original video visually primary in the wall.
- Palette resources and some screen styling are committed; a complete icon/banner/whole-app visual audit is not yet complete.

See UI_BRANDING_DESIGN.md.

## Account sign-in

- Investigate reusing the upstream SmartTube QR/user-code/browser flow if compatible with current Google OAuth policy and client registration.
- Never ask users to type a Google password into the TV app.
- Securely store tokens; no client secrets or private credentials in the public repository.
- Sign-out must clear tokens.
- The design is documented, but fork-specific OAuth configuration and end-to-end sign-in have not been verified.

See ACCOUNT_SIGN_IN_DESIGN.md.

## Selected additional YouTube-style features

Only these four are currently selected:
1. Built-in audio equaliser — bass/mids/treble, useful presets (Bass Boost, Vocal Boost, Treble Boost, Rock, Electronic, Classical), user profiles and saved custom settings. Device presets are optional; app presets should work where feasible.
2. Volume normalisation — actual loudness analysis and smoothed gain control between videos/channels; reduce excessive levels and cautiously lift quiet material without amplifying noise. Advertisement behaviour depends on source metadata and must not be claimed until tested. In Reaction Wall, never compromise the original master soundtrack.
3. Timestamp video bookmarks — save current timestamp with a custom name and optional description; local dedicated library; jump back to timestamp; handle unavailable/private/deleted videos. Local-only by default.
4. Automatic chapter generation — analyse permitted transcripts and/or owned/licensed media; propose boundaries/titles, confidence, deduplicate and enforce sensible chapter lengths; creator can edit, regenerate or disable. Do not assume arbitrary YouTube stream/transcript extraction is available.

Explicitly removed from scope:
- Custom playback speeds (former wishlist item #2).
- Viewer-created/community-submitted chapters, voting and creator moderation (former wishlist item #14).

See YOUTUBE_FEATURES_INTEGRATION.md.

## App identity, packaging and builds

- App name: Reaction Mashup TV.
- Application IDs currently configured:
  - default: com.selfbot2004.reactionmashtv
  - beta: com.selfbot2004.reactionmashtv.beta
  - stable: com.selfbot2004.reactionmashtv.stable
  - fdroid: com.selfbot2004.reactionmashtv.fdroid
- Side-by-side installation with ordinary SmartTube is a hard requirement and remains to be tested on the TV.
- Google/Firebase upstream config is guarded for the fork; verify no upstream project identity or credentials leak into the app.
- Both current-head GitHub Actions workflows passed at commit `0116773` on 2 December 2026. The dedicated Android TV workflow passed the reaction sync/parser tests, diagnostic-server tests, Android TV lint and `ststableDebug` APK compilation; its APK artifact was published. The separate beta workflow also passed lint and `stbetaRelease` compilation and uploaded ARM64, ARMv7, x86 and universal APK artifacts. The TV universal APK was downloaded and inspected as a 44 MB artifact. These are debug/test builds, not release-signed builds.
- The APK builds use the Android debug signing key because no project release keystore is configured. Release signing/update identity and on-TV installation/side-by-side verification remain outstanding. VirusTotal scanning was skipped because no API key is configured.
- User has no PC and primarily works from Android; use GitHub/cloud builds and phone-friendly steps.

## Current implementation reality (do not overstate)

- SmartTube source fork, app-name/package changes, roadmap/design documents and GitHub Actions are present.
- ReactionWallActivity contains an experimental connected playback path: it borrows the current SmartTube master surface, resolves independent YouTube reaction sources and attaches separate ExoPlayer sessions. It defaults to four visual reaction slots and currently caps active reaction players at two pending hardware testing.
- Synchronisation follows the master playback clock with bounded speed correction, large-drift seeks and manual per-reactor offsets. The wall is available from the current-video context menu. This is code-level functionality, not yet a device-verified feature.
- Equaliser: platform Equalizer wrapper and player-session attachment code exist; no complete TV UI, custom-profile persistence or device validation yet. Some TV/tunneled audio paths may bypass platform effects.
- Bookmarks: local persistence model exists; it is not yet wired to the live player action or library UI.
- Volume normalisation: design/requirements only; no genuine loudness analysis pipeline yet.
- Automatic chapters: design/requirements only; no generation provider/pipeline or creator controls yet.
- Discovery, thumbnail picker, Familiar Creator Boost and sign-in are largely design/algorithm work, not finished user-facing implementations.
- Do not describe any of these foundations as completed features until wired, built and tested.
- The current-head cloud build now passes, but Reaction Wall playback code must not be described as stable until master-surface lifecycle, one/two-stream playback, audio isolation and seek/pause recovery are exercised on the target TV.

## Development order / gates

1. [Passed 2 December 2026] Keep the current branch compiling; both current-head cloud builds are green, and the Android TV APK artifact has been inspected. Continue guarding this baseline with every subsequent commit.
2. [Pending device test] Verify app installs alongside SmartTube on the target TV without package, data, playback or update conflict.
3. Finish the four-reactor default wall UI and source selection experience.
4. Integrate the original player as master, then one independent reactor player using local/owned/licensed test clips. Validate lifecycle and resource ownership before expanding.
5. Prove clean original audio plus one separately controlled reactor commentary stream; then test four streams and drift correction.
6. Test staged device/network limits and fallback behaviour on the Digihome TV. Only then consider 8/16 reactors.
7. Build verified candidate discovery, exact-version matching and user approval picker.
8. Implement the four selected additional features in order: equaliser UI/profiles; bookmark action/library; volume-analysis prototype; automatic chapter provider and controls.
9. Complete branding, sign-in, privacy, release signing, update identity, compatibility and regression tests.

## Non-negotiable engineering and trust constraints

- Do not claim unrestricted 17-stream YouTube playback or undocumented stream extraction is supported/allowed.
- Respect source access, YouTube/API terms, copyright and content rights. Start multi-stream tests with local, user-owned or properly licensed media.
- Do not sacrifice the original stream to keep reactors alive.
- Fail safely to original-only playback.
- No passwords, API secrets, private keys or signing credentials in source control.
- Distinguish requirements/design, code foundation, compiled build, device-tested feature and release-ready feature in every status report.
