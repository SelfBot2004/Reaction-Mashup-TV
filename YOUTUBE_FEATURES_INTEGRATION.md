# YouTube feature integrations

This document tracks the integration of the selected viewer features into Reaction Mashup TV. Custom playback speeds are intentionally excluded.

## 1. Built-in audio equaliser

**Current code foundation:** `PlaybackAudioEffects` attaches Android's platform `Equalizer` effect to the active ExoPlayer audio session. It exposes band levels, centre frequencies, device presets and enable/disable controls. The effect is opt-in and fails closed on TVs whose audio HAL does not support it. The controller releases it when replacing or releasing the player.

**Remaining integration:** add a sofa-readable player/settings panel, named presets (Bass Boost, Vocal Boost, Treble Boost, Rock, Electronic, Classical), editable profiles and persistence. Preset names supplied by the device must be treated as optional; app-defined profiles should be available when the TV has no built-in presets. Test with tunneled playback both enabled and disabled because some TV audio paths bypass platform effects.

## 2. Volume normalisation

This must be implemented as loudness analysis and controlled gain, not as a permanently applied volume boost. Analyse short-term/integrated loudness where the playback pipeline exposes decoded audio, smooth gain changes to avoid pumping, cap boosts to protect noise and headroom, and reduce excessive programme levels. Keep the original soundtrack path untouched by default in Reaction Wall mode; normalisation must never cause the original soundtrack to be ducked by reactor commentary.

The current fork does not yet contain a verified decoded-audio analysis stage or reliable loudness metadata path. Do not label a fixed-gain control as volume normalisation. Advertisement handling is subject to the playback source and available metadata; do not claim cross-ad normalisation until tested.

## 3. Timestamp bookmarks

**Current code foundation:** `VideoBookmarkStore` provides a local, account-independent library with video ID/title, timestamp, bookmark name, optional description and creation time. It supports listing all bookmarks, filtering by video, and removing/clearing entries. Invalid or corrupt entries are ignored so the library cannot block playback.

**Remaining integration:** add a player action to bookmark the current playback position, a small name/description editor, a dedicated TV-friendly library screen, and click-to-open seeking. Store only local metadata; do not upload watch activity. Handle deleted/private/unavailable videos gracefully.

## 4. Viewer-created chapters

Community chapters require a shared service; local storage alone cannot provide cross-viewer voting or creator moderation. The feature should support timestamp/title submissions, duplicate and spam checks, vote changes, ranked suggestions, and creator controls to approve, reject or edit. Creator moderation must require verified ownership/authorisation, not merely a matching display name. Until a supported backend and identity/ownership check exist, submissions should be clearly labelled local drafts and must not appear as community-approved chapters.

## 5. Automatic chapter generation

Automatic chapters need a processing pipeline that can use permitted video transcripts and/or audio/visual scene analysis. Generate candidate boundaries and concise titles, remove near-duplicates, enforce minimum/maximum chapter lengths, and attach confidence scores. Let creators edit, regenerate or disable the result. Keep generated chapters distinct from creator-authored and community-approved chapters.

The app currently has no verified on-device or server-side chapter-generation pipeline. Do not claim that arbitrary YouTube videos can be analysed from the existing player stream. First build a provider interface and test on user-owned or properly licensed media, then connect a compliant transcript/analysis service if available.

## Integration order

1. Finish the equaliser player controls and persistence; validate audio-session attachment on the target TV.
2. Wire timestamp bookmark creation into playback and build the bookmark library with seek-to-time.
3. Add a volume-analysis prototype on local/licensed media; measure loudness stability and ensure the original soundtrack remains protected.
4. Define a chapter provider contract and local draft/review UI.
5. Add community submission/voting/moderation only after a shared backend and creator identity verification are available.
6. Add automatic chapter generation only after the transcript/media analysis source and creator edit/disable controls are working.

## Acceptance criteria

- Every new control is optional and disabled or neutral by default.
- Audio failures never stop or corrupt normal playback.
- Bookmarks survive app restarts and remain local unless the user explicitly exports them.
- Chapter sources are visibly labelled: creator, community-approved, viewer draft or automatically generated.
- No community vote or creator approval is simulated locally.
- No unsupported YouTube stream extraction, transcript access or creator-account permissions are assumed.
