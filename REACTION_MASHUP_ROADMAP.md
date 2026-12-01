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
2. [In progress] Add a separate reaction-wall mode without disturbing standard playback. The wall preview now has a dedicated original-video panel, a dynamic reactor grid supporting 1-16 slots, on-screen add/remove count controls and TV remote focus navigation. The tiles are still placeholders: source selection, video surfaces, real playback and audio mixing are not connected yet.
3. Build a playback coordinator and test two concurrent streams using local or properly licensed media, starting with the original plus one reaction.
4. Implement audio alignment, confidence scoring and drift correction.
5. Scale to 16 reactors where device decoder and memory capacity permit; add independent audio mixing and capability-based fallbacks.
6. Connect reaction discovery through a compliant and maintainable source.

## Audio fidelity and synchronization requirements

- The original video is the only master timeline and the only default soundtrack. Reactor audio starts muted so duplicate music cannot create echo, comb filtering or a hollow/tinny sound.
- Reactor commentary is opt-in, independently muted/levelled, and mixed with headroom; the original soundtrack must not be altered by default.
- Continuously monitor slave-player drift against the original player's media clock. Coordinate startup, pause/resume, seeks, buffering and speed changes; recover out-of-sync reactors by muting and resynchronizing them.
- Preserve the original audio path and channel layout where supported. Avoid unnecessary transcoding, forced mono, pitch/time processing, echo/reverb and clipping.
- Acceptance tests must measure A/V skew and long-run drift across startup, seek, pause/resume, buffering and source replacement. A claim of perfect sync on every TV/network is not technically honest; the goal is continuous detection and automatic recovery.
- Reactor speech should fade in/out automatically using voice-activity detection, with smooth transitions and manual overrides; all active reactors should be loudness-matched for consistent perceived speech level.
- Commentary should sit below the original music but remain intelligible. The original soundtrack stays the priority and is never ducked by default; optional gentle ducking can be enabled by the user.
- A layered fallback must protect the original playback: full wall → reduced resolution/frame rate/reactor count → audio-first or one-reaction mode → original-only safe mode. Failed/out-of-sync reactors are muted and isolated; the original audio must continue uninterrupted.
- See [REACTION_AUDIO_SYNC_DESIGN.md](REACTION_AUDIO_SYNC_DESIGN.md) for speech detection, loudness matching, multi-speaker handling and recovery rules.
- Detailed design and acceptance criteria: [REACTION_AUDIO_SYNC_DESIGN.md](REACTION_AUDIO_SYNC_DESIGN.md). These are requirements only; the wall currently remains a UI preview without connected playback or audio routing.

## Technical caution

Do not assume that the existing single-video YouTube playback path can be multiplied into 17 independent streams. Validate supported playback access, API terms, content rights, decoder capacity and audio routing before implementing the full experience.
