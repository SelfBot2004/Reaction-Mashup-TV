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

The intended feature is a five-video reaction wall:

- One original video as the master timeline and primary soundtrack.
- Four reaction videos around the original.
- Independent volume and mute controls for each reaction.
- Candidate reaction discovery with user approval and replacement.
- Audio matching to estimate each reaction's offset against the original.
- Drift monitoring and correction during playback.

## Implementation sequence

1. Complete app identity migration: application IDs, Firebase configuration decision, launcher icon/banner, release signing and update channel.
2. [In progress] Add a separate reaction-wall mode without disturbing standard playback. A first Android TV wall preview screen is now registered as a separate launcher entry; it has a 2x2 central original-video tile with four corner reaction tiles, D-pad focus navigation and a preview status bar. Video surfaces, source selection, real playback and audio mixing are not connected yet.
3. Build a playback coordinator and test two concurrent streams using local or properly licensed media, starting with the original plus one reaction.
4. Implement audio alignment, confidence scoring and drift correction.
5. Add four-reaction audio mixing and device-capability fallbacks.
6. Connect reaction discovery through a compliant and maintainable source.

## Technical caution

Do not assume that the existing single-video YouTube playback path can be multiplied into five independent YouTube streams. Validate supported playback access, API terms, content rights, decoder capacity and audio routing before implementing the full experience.
