# Reaction Mashup TV — audio and synchronization design

## Non-negotiable audio behaviour

1. **One soundtrack only.** The original video's audio is the sole master music/programme track. Reactor players must start muted, and their embedded audio must remain muted unless the user explicitly enables that reactor's commentary. Never mix the original soundtrack from reactor copies into the master output.
2. **No accidental doubling.** If a reaction contains the same source audio, do not try to phase-cancel it. Keep that reactor's audio muted by default. Optional commentary must be isolated as a separate track/source where possible; otherwise expose a simple reactor mute/volume control and warn that the clip may contain duplicated source audio.
3. **No destructive processing on the master.** Do not apply pitch shifting, time stretching, echo, reverb, stereo widening, noise reduction, or aggressive compression to the original audio. Preserve the source channel layout and sample rate where the output device supports them. Avoid clipping with headroom on commentary buses.
4. **Commentary is secondary.** Start commentary muted or low, provide per-reactor gain and mute, use a limiter only on the combined commentary bus, and leave headroom before summing with the original soundtrack. The master music must not be ducked unless the user enables that option.
5. **Quality is source-limited.** Do not upsample a low-bitrate source and claim improved fidelity. Prefer the best supported source audio representation, avoid unnecessary transcodes, and expose the selected quality when diagnostics are enabled.

## Clock and drift-control model

- The original player is the single master clock and timeline. All reactor video and optional commentary sessions are slaves to its media position.
- Capture a common monotonic-clock timestamp when the master position is sampled. Compare each slave's expected media position (including its measured content offset) with the master timeline.
- Synchronize on initial load: prepare reactors muted, seek to the estimated matching offset, wait until ready, then start them against a common scheduled start time. Do not start each stream as soon as it individually buffers.
- Monitor drift continuously while the wall is active, not only at startup. Use lightweight periodic position checks and react to buffering, seeks, playback-speed changes, pause/resume, stream discontinuities, and master source changes.
- Use small playback-rate corrections only where the player and media support stable, pitch-preserving adjustment. Apply bounded corrections with hysteresis to avoid audible warble. For larger errors, re-seek the slave at a safe boundary and rejoin on a coordinated start. Never continually hard-seek on every check.
- If a reactor cannot remain aligned, mute its audio, mark it as out of sync, and retry/rebuffer it; do not let a badly aligned reactor produce an echo against the original.
- On master pause, seek, stall, speed change, or end, propagate the state to all slaves. On master resume, re-establish alignment before unmuting optional commentary.
- Use measured audio/video timestamps and decoder output latency where the platform exposes them. A wall-clock timer alone is not sample-accurate synchronization.

## Audio routing to prevent echo and thin/tinny sound

- Keep the original audio on one playback path only. Reactor video renderers must not output audio by default.
- Do not sum multiple copies of the same music. Phase cancellation between slightly delayed copies can make audio sound hollow, thin, or tinny; echo comes from the same duplication with a larger delay.
- Keep the original audio in its native channel layout where possible. Avoid forced mono, low-quality downmixing, unnecessary Bluetooth/transcode paths, and repeated sample-rate conversions.
- Mix optional commentary with controlled gain and headroom; prevent clipping and avoid aggressive EQ or noise suppression on the master soundtrack.
- A future audio settings panel should include Original soundtrack (always master), per-reactor commentary mute/volume, commentary master level, and an optional user-controlled source-audio ducking setting.

## Reliability and honest limits

- "Always perfectly synced" cannot be guaranteed across arbitrary streams, networks, TV decoders, HDMI/Bluetooth audio paths, and 16 concurrent video decoders. The implementation must continuously detect drift and recover rather than claim zero drift under every condition.
- Synchronization quality depends on reliable timestamps and seekability. Live streams, DRM/protected streams, adaptive manifests with discontinuous timelines, and streams without stable offsets may not be synchronizable.
- 16 reactors plus the original is a target layout, not a promise that every TV can decode 17 streams. Capability checks and graceful fallbacks are mandatory.
- Validate first with deterministic local/licensed test clips containing visible timecodes and sync markers, then test two streams, then increase concurrency. Record measured audio/video skew, drift over time, recovery time, dropped frames, buffering, CPU, memory, and audio clipping.
- Do not declare sync complete until automated tests cover startup alignment, long-run drift, pause/resume, seek, buffering, source replacement, playback-speed changes, and device output routes.

## Current implementation status

The existing ReactionWallActivity is a UI preview only. It does not yet create video players, read media timestamps, synchronize streams, or mix audio. This document defines acceptance criteria for the playback implementation; it does not claim those systems are already working.
