# Reaction Mashup TV — audio and synchronization design

## Non-negotiable audio behaviour

1. **One soundtrack only.** The original video's audio is the sole master music/programme track. Reactor players must start muted, and their embedded audio must remain muted unless the user explicitly enables that reactor's commentary. Never mix the original soundtrack from reactor copies into the master output.
2. **No accidental doubling.** If a reaction contains the same source audio, do not try to phase-cancel it. Keep that reactor's audio muted by default. Optional commentary must be isolated as a separate track/source where possible; otherwise expose a simple reactor mute/volume control and warn that the clip may contain duplicated source audio.
3. **No destructive processing on the master.** Do not apply pitch shifting, time stretching, echo, reverb, stereo widening, noise reduction, or aggressive compression to the original audio. Preserve the source channel layout and sample rate where the output device supports them. Avoid clipping with headroom on commentary buses.
4. **Commentary is secondary.** Start commentary muted or low, provide per-reactor gain and mute, use a limiter only on the combined commentary bus, and leave headroom before summing with the original soundtrack. The master music must not be ducked unless the user enables that option.
5. **Quality is source-limited.** Do not upsample a low-bitrate source and claim improved fidelity. Prefer the best supported source audio representation, avoid unnecessary transcodes, and expose the selected quality when diagnostics are enabled.


## Pause-to-talk reaction mode

- Treat a user pause on the **original/master video** as a distinct talk-over state, not as a normal pause for every player.
- Freeze the original picture and stop its soundtrack immediately. Do not let the original music continue underneath the reactor while the source is paused.
- In talk-over mode, allow the selected reactor video(s) to continue so their reaction and commentary can play. Their embedded source/music audio must remain suppressed wherever speech-only separation is available; otherwise use the existing conservative mute/full-audio choice and clearly indicate the limitation.
- Use voice-activity detection on the reactor commentary: fade speech in smoothly when the reactor starts talking and fade it out during silence. Preserve breaths and sentence endings with a short hangover; do not hard-cut syllables.
- When the user resumes the original video, re-align reactor playback to the master timeline while muted, then return to normal synchronized playback and the normal commentary mix. If a reactor cannot be aligned, keep it muted or paused rather than introducing echo.
- Provide a clear setting for this behaviour, because some users may prefer all reaction streams to pause together. The default reaction-first mode should be the behaviour described above.

## Intro and ending treatment

- At the beginning of a wall session, fade the **original soundtrack** in over approximately 2–3 seconds, then play it at its normal level. This is a simple audio fade, not an added intro clip or music bed.
- Do not add an outro, end card, outro music, or automatic fade-out. At the end of the source video, stop naturally and leave the original ending intact.
- Do not repeat the 2–3 second fade on every reactor tile or on every minor rebuffer; use it only at the start of a new playback session (and after an explicit restart if appropriate).

## Clock and drift-control model

- The original player is the single master clock and timeline. All reactor video and optional commentary sessions are slaves to its media position.
- Capture a common monotonic-clock timestamp when the master position is sampled. Compare each slave's expected media position (including its measured content offset) with the master timeline.
- Synchronize on initial load: prepare reactors muted, seek to the estimated matching offset, wait until ready, then start them against a common scheduled start time. Do not start each stream as soon as it individually buffers.
- Monitor drift continuously while the wall is active, not only at startup. Use lightweight periodic position checks and react to buffering, seeks, playback-speed changes, pause/resume, stream discontinuities, and master source changes.
- Use small playback-rate corrections only where the player and media support stable, pitch-preserving adjustment. Apply bounded corrections with hysteresis to avoid audible warble. For larger errors, re-seek the slave at a safe boundary and rejoin on a coordinated start. Never continually hard-seek on every check.
- If a reactor cannot remain aligned, mute its audio, mark it as out of sync, and retry/rebuffer it; do not let a badly aligned reactor produce an echo against the original.
- On master pause, seek, stall, speed change, or end, propagate the state to all slaves. On master resume, re-establish alignment before unmuting optional commentary.
- Use measured audio/video timestamps and decoder output latency where the platform exposes them. A wall-clock timer alone is not sample-accurate synchronization.


## Automatic device, network and stream calibration

Calibration must happen on the actual TV and repeat when the device, output route, stream load or network conditions materially change. Do not choose quality from the internet speed test alone.

### Device capability discovery

- Read Android build/device identifiers and available memory through supported Android APIs; record the TV model, Android version, RAM class and relevant system capability signals for diagnostics.
- Query Android `MediaCodecList` for decoder MIME types, hardware/software status, supported profiles, sizes and frame rates. Prefer hardware decoders for reactor video.
- Probe actual decoder creation and sustained playback with controlled test clips. Codec capability declarations are not proof that 17 concurrent decoder instances can run simultaneously.
- Start with a conservative load test, increasing concurrent streams in steps while measuring decoder creation failures, dropped frames, render latency, memory pressure and thermal throttling. Stop increasing when the original stream or audio continuity is affected.
- Detect output route changes (TV speakers, HDMI/ARC, Bluetooth where exposed) and re-check audio latency/calibration. Keep original audio continuity as the priority.
- Store a device capability profile locally, but revalidate after OS updates, app updates, output changes or observed performance regressions.

### Network quality measurement

- Measure actual throughput, round-trip latency, jitter, packet loss where measurable, DNS/connect time, time-to-first-frame, rebuffer frequency and sustained bitrate for the active streams.
- Treat the user's speed-test result as a useful baseline, not a guarantee of per-stream throughput. A test performed on another device or network path may not represent the TV.
- Use Ethernet link state when available; do not assume Ethernet guarantees low packet loss or sufficient sustained throughput to every content host.
- Estimate aggregate demand from the selected stream bitrates plus headroom. Avoid launching all reactors at maximum quality at once.
- Re-measure during playback using passive stream statistics where possible. Avoid constant heavy speed tests that consume bandwidth and disrupt playback.

### Automatic quality and concurrency selection

- Start the original at the best stable supported quality. Start reaction streams at a conservative 480p profile for high tile counts; allow 720p or higher only when device and network measurements show sustained headroom.
- Determine the safe reactor count by a staged probe (for example 1, 2, 4, 8, then 16), not by assuming the target count will work. Keep one decoder and sufficient memory/network headroom reserved for the original.
- Adjust reactor resolution, frame rate and active video count independently where supported. Focused/selected tiles may receive higher quality; background tiles can use lower resolution/frame rate or paused video while retaining only safe audio.
- Prefer reducing reactor load before lowering the original's quality. Do not oscillate quality: use thresholds, hysteresis, minimum dwell times and cooldowns.
- Reassess after repeated stalls, decoder errors, frame drops, thermal pressure, network degradation or changes in the number of reactors. Restore quality gradually after a sustained healthy period.
- Show a concise status such as Auto 480p / Auto 720p, active reactor count and a simple reason when quality or concurrency is reduced. Allow manual override, but keep a safe automatic fallback.

## Continuous synchronization detection and correction

Each reactor needs its own health and alignment state, not just a single global "synced" flag.

### Establishing the match

- Estimate the reaction's source offset using multiple independent clues where available: media timestamps/duration, known source metadata, audio fingerprint similarity/cross-correlation, and visual scene/frame similarity.
- Prefer audio matching that uses short-lived fingerprints/features rather than storing or uploading raw audio. Run matching locally where practical and respect platform/content restrictions.
- Compare multiple windows across the clip to reject false matches caused by repeated music, silence, intros, or similar-looking scenes. Record offset confidence and uncertainty.
- If confidence is low, do not guess and unmute. Ask for user correction or keep the reactor muted/parked until a reliable alignment is found.
- Distinguish a reaction's editorial delay from playback drift: the intended content offset is stable, while drift is the changing difference from that offset.

### Runtime monitors

- Compare master and reactor media positions on a common monotonic clock, accounting for playback speed, measured content offset, buffering and known output latency.
- Track per-reactor A/V skew, media-position error, drift slope, buffer health, time since last good sync, dropped frames, decoder errors and matching confidence.
- Detect discontinuities: seek, pause/resume, playback-speed change, ad insertion, live/DVR window shift, adaptive-stream timeline reset, source replacement, stall, reconnect and end-of-stream.
- Use audio cross-correlation/fingerprint checkpoints at suitable intervals to detect a reactor that is playing the wrong section even if its reported timestamps appear plausible. Use visual scene matching as a secondary check when audio is unavailable or ambiguous.
- Do not treat speech activity as proof of sync. VAD controls commentary gating; content matching and timestamps determine alignment.
- Detect duplicate soundtrack leakage by comparing reactor audio against the master soundtrack. If similarity suggests the reactor is outputting the original music, mute that reactor audio rather than attempting phase cancellation.

### Correction and recovery policy

- Small, stable drift: apply a bounded, pitch-preserving playback-rate correction only if supported and inaudible; otherwise use a controlled micro-seek at a safe point.
- Medium drift or uncertain alignment: mute the affected reactor, buffer and seek it to the calculated target position, then rejoin at a coordinated start.
- Large drift, wrong-scene match or repeated failure: park that reactor, release resources if needed, and continue the original plus healthy reactors.
- On master pause-to-talk, freeze the original and stop its soundtrack while selected reaction playback continues. On resume, align reactors muted before restoring normal synchronized playback.
- On master seek or source change, invalidate stale offsets and re-run matching rather than applying an old offset to a new timeline.
- Use bounded retry/backoff and cooldowns. A failing reactor must never cause the master to pause, stutter or lose audio.
- Present unobtrusive per-tile states such as Syncing, Synced, Correcting, Buffering, Low confidence or Parked, with a useful reason in diagnostics.

### Acceptance thresholds and test evidence

- Define measurable tolerances for audio/video skew and media-position drift, then validate them on the target TV and its actual audio output path. Do not label a reactor Synced solely because its player reports ready.
- Test startup, long sessions, pause-to-talk/resume, manual seek, speed change, buffering, network loss/recovery, ad/timeline discontinuity, source replacement, simultaneous speech and HDMI/ARC output.
- Test the calibration system under controlled local/licensed clips with visible timecodes, known audio markers and known editorial offsets.
- Log aggregate and per-reactor results without collecting unnecessary personal data. Diagnostics should be exportable by the user for troubleshooting.
- Automatic detection is best-effort: if timestamps, source matching or output latency are unavailable, state that confidence is limited and fall back safely instead of claiming exact sync.

## Audio routing to prevent echo and thin/tinny sound

- Keep the original audio on one playback path only. Reactor video renderers must not output audio by default.
- Do not sum multiple copies of the same music. Phase cancellation between slightly delayed copies can make audio sound hollow, thin, or tinny; echo comes from the same duplication with a larger delay.
- Keep the original audio in its native channel layout where possible. Avoid forced mono, low-quality downmixing, unnecessary Bluetooth/transcode paths, and repeated sample-rate conversions.
- Mix optional commentary with controlled gain and headroom; prevent clipping and avoid aggressive EQ or noise suppression on the master soundtrack.
- A future audio settings panel should include Original soundtrack (always master), per-reactor commentary mute/volume, commentary master level, and an optional user-controlled source-audio ducking setting.

## Speech-aware reactor audio and consistent levels

- Reactor commentary should use voice-activity detection (VAD) so a reactor's audio fades in when speech is detected and fades out during silence. Use short attack and release envelopes with a small hangover to avoid chopping syllables, breaths or sentence endings. Never gate the original soundtrack.
- VAD is a speech detector, not a guarantee that every utterance is recognised. Provide a per-reactor manual mute/override and a global commentary enable switch. If detection confidence is low, prefer a conservative smooth fade over abrupt cuts.
- Where possible, separate speech from the reaction video's embedded source/music track. If separation is unavailable or unreliable, do not pretend VAD can isolate speech from overlapping music; offer the reactor fully muted or a clearly labelled full-audio option, with the duplicate-source warning.
- Bring all enabled reactors to a consistent *perceived speech loudness* using measured loudness (for example gated LUFS/RMS over speech-active windows), not identical raw peak values. Apply slow, bounded gain adjustment and peak limiting on the commentary bus to avoid pumping and clipping. Never boost noise or quiet room tone just to match a target.
- Keep commentary clearly below the original soundtrack by default, but intelligible. Use a configurable target relationship and test it on TV speakers; do not hard-code a single dB value for every source, room or output device. The music remains the anchor and is not automatically ducked by default.
- Optional gentle music ducking may be offered as a user setting: lower the original only slightly while speech is active, with smooth attack/release, and restore it between phrases. It must be off by default unless the user selects it; preserve the source signal and avoid audible pumping.
- When several reactors speak at once, prevent the combined commentary bus from becoming overpowering. Use fair per-speaker gain, a configurable active-speaker cap/priority policy, and a limiter. Do not simply sum 16 individually normalised signals at full level.

## Layered fallback and recovery strategy

Fallback is part of the core design, not an afterthought. The system should choose the highest-quality mode that passes device and stream health checks, then step down gracefully when needed:

1. **Full wall mode:** original plus the maximum number of reactors the device can sustain, with continuous sync monitoring and speech-aware commentary.
2. **Reduced-load mode:** lower reactor resolution/frame rate, reduce simultaneous active video decoders, or pause/off-screen-decode fewer tiles while preserving the original at the best supported quality.
3. **Audio-first mode:** keep the original video and soundtrack uninterrupted; retain selected reactor commentary audio only when its timing and source separation are reliable, while showing still/paused reactor tiles or fewer moving videos.
4. **Single-reaction safe mode:** original plus one best-synchronised reactor. Disable other reactors until resources recover.
5. **Original-only safe mode:** if timing, decoder, network, or audio integrity cannot be maintained, mute all reactor audio and continue the original video and soundtrack without interruption.

- Detect resource pressure and stream failures using dropped frames, decoder errors, buffering duration, memory/CPU signals where available, and sync confidence. Apply hysteresis and cooldowns so the layout does not repeatedly switch modes.
- Keep the original player highest priority. Never sacrifice its audio continuity to keep extra reactors alive.
- A failed reactor must be isolated: mute it immediately, stop/release its decoder if necessary, then retry with backoff. One bad stream must not destabilise the whole wall.
- On recovery, prepare and align a reactor while muted; only restore its video/audio after it passes readiness and sync checks. If it fails repeatedly, leave it parked and explain why.
- Provide a visible, non-intrusive status such as Full / Reduced / Safe mode, reactor sync status, and a reason when the system steps down. Let the user retry or pin a lower-load mode.
- If the app cannot confidently distinguish speech from duplicate source audio, default to mute rather than risk echo or phasey/tinny sound.

## Reliability and honest limits

- "Always perfectly synced" cannot be guaranteed across arbitrary streams, networks, TV decoders, HDMI/Bluetooth audio paths, and 16 concurrent video decoders. The implementation must continuously detect drift and recover rather than claim zero drift under every condition.
- Synchronization quality depends on reliable timestamps and seekability. Live streams, DRM/protected streams, adaptive manifests with discontinuous timelines, and streams without stable offsets may not be synchronizable.
- 16 reactors plus the original is a target layout, not a promise that every TV can decode 17 streams. Capability checks and graceful fallbacks are mandatory.
- Validate first with deterministic local/licensed test clips containing visible timecodes and sync markers, then test two streams, then increase concurrency. Record measured audio/video skew, drift over time, recovery time, dropped frames, buffering, CPU, memory, and audio clipping.
- Do not declare sync complete until automated tests cover startup alignment, long-run drift, pause/resume, seek, buffering, source replacement, playback-speed changes, and device output routes.

## Current implementation status

The ReactionWallActivity remains a UI preview and is not yet connected to playback. Two playback foundation classes have now been added:

- `ReactionPlayerSession` owns an independent ExoPlayer and PlayerView, starts muted, exposes per-reactor gain/mute, and can follow a supplied master position and offset. It uses a small bounded playback-rate correction for moderate drift and a seek for larger drift.
- `ReactionPlaybackCoordinator` accepts the existing SmartTube `PlayerEngine` as the master, periodically synchronises registered reaction sessions, follows master play/pause/speed, and can be asked to resynchronise after a seek.

These classes are not yet wired into ReactionWallActivity, do not discover or prepare reaction sources, and have not been compiled successfully or tested on a physical TV at the time of this update. The implementation also does not yet provide shared scheduled startup, measured offset confidence, speech detection/source separation, commentary mixing, output-latency calibration, decoder-capability scaling, or the full recovery state machine. This document remains the acceptance specification; the new classes are only the first playback-control foundation.
