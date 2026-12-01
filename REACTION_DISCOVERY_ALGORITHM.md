# Reaction Mashup TV — reactor discovery algorithm

## Goal

Find reaction videos that respond to the exact source video currently playing, verify that they contain the same source material, estimate their editorial delay, and offer a ranked shortlist for the reaction wall.

Discovery is a candidate-finding system, not an automatic guarantee that a video is a genuine reaction. A candidate must pass source-match and playback checks before it is treated as synchronised.

## 1. Source video fingerprint

When the user opens an original video, build a source descriptor from information lawfully and reliably available through the selected playback/source integration:

- Canonical source/video identifier and canonical URL, where available.
- Exact title, creator/channel, description, upload date, duration and category.
- Available captions/transcript and distinctive phrases, with timestamps.
- Available chapter names, tags and public metadata.
- Audio fingerprint features sampled from several sections, where permitted.
- Visual keyframe fingerprints sampled from scene changes, where permitted.
- A stable source fingerprint/version so results can be cached and invalidated if the source changes.

Do not rely on title alone. Titles may be abbreviated, translated, misspelled, or reused.

## 2. Query generation

Generate a compact set of diverse queries, prioritised from precise to broad:

1. Exact source title in quotes + reaction terms: "title" reaction, "title" reacts, "title" reacts to.
2. Exact source creator + distinctive title phrase + reaction terms.
3. Distinctive transcript phrase in quotes + reacts/reaction.
4. Source ID or canonical URL when the search provider supports URL matching.
5. Known alternate title, episode name, event name, guest names or common abbreviations.
6. Broader natural-language semantic query describing the source content + reaction/watch-along terms.

Use language variants and common spelling/title variants where useful. Avoid exploding into hundreds of near-identical queries. Deduplicate query strings and cap the search budget per source.

## 3. Candidate discovery connectors

- Use supported platform search APIs, official search interfaces, or explicitly permitted search providers.
- Respect each provider's terms, quotas, authentication, age/content restrictions and robots/access controls.
- Do not scrape private pages, bypass DRM, evade rate limits, defeat access controls, or assume undocumented YouTube endpoints are supported.
- Store provider name, candidate URL/ID, retrieval time and the fields returned by that provider.
- If a provider cannot lawfully or reliably supply candidate metadata or playback, mark that connector unavailable rather than inventing a result.
- Allow the user to paste a candidate URL manually; validate it through the same pipeline.

## 4. Candidate normalisation and early filtering

For each candidate:

- Canonicalise URL and platform video ID; remove tracking parameters where safe.
- Deduplicate identical IDs and canonical URLs.
- Normalise title, channel, language, duration and publication date.
- Reject unavailable, private, deleted, region-blocked or unsupported media before wall admission.
- Exclude the original video itself, mirrors with no meaningful commentary, obvious compilations unrelated to the source, and candidates already present in the wall.
- Detect likely duplicates from the same creator or re-uploads using metadata and content fingerprints.
- Apply user filters for language, creator/channel exclusions, minimum/maximum duration, live streams, shorts, explicit content and other content preferences.
- Never infer that a candidate is suitable from title text alone.

## 5. Source-match verification

Verification should use independent signals. Each signal returns a score and confidence; unavailable signals are marked unknown, not treated as a mismatch or a match.

### A. Metadata and transcript evidence

- Compare source title/creator/episode identifiers with candidate title, description and transcript.
- Search candidate transcript for distinctive source phrases and compare their sequence, not just isolated common words.
- Use semantic similarity as a discovery hint only; it is not proof that the same footage appears.
- Identify explicit statements such as "watching", "reacting to" or source credits as supporting evidence, not conclusive evidence.

### B. Audio fingerprint matching

- Where technically and legally permitted, compute compact local audio fingerprints for several source windows and compare them with candidate audio.
- Search for multiple matching windows at different points in the source, not a single opening segment.
- Estimate the candidate's editorial offset and match confidence for each window.
- Handle music-only intros, silence, reused soundtracks, reaction speech over source audio, pitch/volume changes and background noise as possible ambiguity.
- Do not upload or retain raw audio solely for discovery when local feature matching is sufficient. Follow platform rights, privacy and retention rules.
- If the reactor's audio includes the original soundtrack, mark it as possible duplicate-source audio. Do not mix it into the master soundtrack.

### C. Visual scene matching

- Where permitted, sample candidate frames and compare visual features against source keyframes.
- Require matches across multiple distinct scenes where possible.
- Use scene order and approximate time progression to distinguish a real reaction from a thumbnail, trailer, review or unrelated video.
- Treat visual similarity as supporting evidence: the same film/game/event can appear in many unrelated videos.

### D. Offset consistency

- For each matched window, estimate source timestamp and candidate timestamp.
- Compute candidate editorial delay as candidate timestamp minus source timestamp, using a consistent sign convention.
- Check that several windows imply approximately the same offset, allowing for edits, pauses and jump cuts.
- Detect reaction edits, skipped sections, speed changes and split-screen layouts.
- If offsets conflict significantly, lower confidence or classify the candidate as partially matching rather than forcing a single offset.

## 6. Candidate scoring and ranking

Use a configurable weighted score, with confidence and evidence coverage kept separately. Example initial weights (to be tuned against a labelled test set):

- 35% multi-window audio fingerprint match.
- 25% multi-scene visual match.
- 15% transcript sequence match.
- 10% source metadata/title/creator match.
- 10% offset consistency across matched windows.
- 5% playback availability and stream health.

The score is not a probability until calibrated against labelled examples. Do not show a percentage sign or claim certainty until calibration data supports it.

Apply hard gates:
- Unsupported/unavailable playback: cannot be added.
- No credible source evidence: do not auto-select.
- Low or conflicting offset confidence: park for manual review.
- Duplicate soundtrack leakage: commentary muted unless a reliable speech-only track is available.
- Repeated sync failure: remove from active wall and retain as a rejected/parked candidate.

Rank candidates by verified source-match confidence first, then offset consistency, commentary intelligibility, stream quality, recency where relevant, and diversity. Popularity/views should be a minor optional tie-breaker, never the main relevance signal.

## 7. Diversity and wall assembly

- Avoid filling all 16 tiles with the same channel, same group, re-upload, or near-identical edit.
- Offer a diversity setting: relevance-first, balanced creators, or user-picked.
- Do not penalise a small creator solely for low views or subscriber count.
- Prefer candidates with distinct commentary and good source coverage.
- Build a ranked queue larger than the visible wall so failed or rejected candidates can be replaced quickly.
- Fill only as many tiles as the device's automatic capability profile can sustain.
- Start each new candidate muted; only enable commentary after source-match, sync, audio-duplication and playback checks pass.

## 8. User approval and controls

- Default to a review strip/shortlist showing title, creator, duration, source-match confidence label, estimated offset, language, quality and why it matched.
- User can approve all, approve individual candidates, reject, block a channel, replace a tile, or paste a URL.
- Clearly distinguish verified, probable, partial match and unverified candidates.
- Explain missing evidence and allow manual offset correction.
- Remember user choices locally where appropriate, with controls to clear discovery history and blocked channels.
- Do not silently add borderline matches or autoplay restricted/age-gated material.

## 9. Continuous verification after admission

Discovery is not finished when a candidate is added. During playback:

- Re-check alignment at multiple points using media timestamps and content fingerprints where available.
- Track per-candidate sync confidence, drift, buffering, dropped frames, decoder errors and source availability.
- Detect wrong-scene transitions, ad insertions, timeline resets and source changes.
- If content no longer matches, mute and park that reactor; do not let it continue with misleading commentary or duplicate music.
- On recovery, re-estimate offset and rejoin muted after sync checks.
- Feed user approvals/rejections and measured false matches into ranking calibration, but do not train on private content without explicit permission.

## 10. Failure handling

- Search provider unavailable: use remaining permitted connectors and offer manual URL input.
- No strong matches: show "No verified reactions found"; offer broader search terms or manual candidates rather than filling tiles with guesses.
- Partial source match: mark the matched source range and allow manual approval; do not claim the entire video is aligned.
- Candidate cannot be synchronised: show reason, park it and move to the next ranked candidate.
- All candidates fail: keep the original-only experience stable.

## 11. Privacy, rights and platform compliance

- Use only metadata, playback and matching methods permitted by the source platform and applicable law.
- Respect copyright, licences, creator restrictions, privacy and platform terms. A publicly discoverable URL does not automatically grant permission to download, rehost, extract or rebroadcast a video.
- Do not bypass DRM, paywalls, age gates, private access, geographic controls or rate limits.
- Prefer official embed/playback integrations and user-provided sources where supported.
- Keep matching local where practical; minimise retained metadata and provide clear controls for cached results.
- Never claim that the discovery system has permission to reuse a reaction video simply because it can find it.

## 12. Implementation stages and tests

1. Implement query generation and one compliant search connector; support manual URL input.
2. Build candidate normalisation, deduplication and user approval UI.
3. Add transcript/metadata evidence and clearly labelled heuristic ranking.
4. Add local audio fingerprint matching on licensed test clips.
5. Add visual scene matching and editorial-offset estimation.
6. Integrate candidate health checks with the playback coordinator and continuous sync monitor.
7. Test on a labelled set of true reactions, unrelated reviews, trailers, compilations, re-uploads, partial reactions and false-positive titles.

Measure precision (especially false positives), recall, offset error, time-to-discovery, connector failures and playback success. Optimise for precision: a smaller shortlist of genuine reactions is better than a full wall of unrelated videos.

## Current implementation status

This document is a design specification. Reactor discovery, fingerprint verification, ranking, automatic wall population and candidate playback are not yet implemented. The existing wall remains a UI preview until the playback and discovery pipelines are built and tested.
