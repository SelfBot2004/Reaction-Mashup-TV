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

## Technical caution

Do not assume that the existing single-video YouTube playback path can be multiplied into 17 independent streams. Validate supported playback access, API terms, content rights, decoder capacity and audio routing before implementing the full experience.
