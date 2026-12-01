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


### Exact version and performance identity

A reaction must match the **specific recording, edit or performance** currently playing. Matching the same song, artist, film, episode or event name is not enough. Treat version identity as a separate verification dimension, not as a small title-ranking bonus.

Build a version descriptor wherever the source and permitted metadata make it possible:

- Recording type: studio recording, official music video, live performance, live broadcast, acoustic session, rehearsal, cover, remix, mashup, instrumental, lyric video, official audio or other version.
- Exact performance identity: event/festival/show name, venue, city, date/year, tour/leg, broadcast or session identifier, and performer lineup where available.
- Release/edit identity: album/single release, edition, remaster/remix, radio edit, extended version, clean/explicit edit, alternate cut, director's cut, regional edit, dubbed/subtitled version or other known variant.
- Runtime and structure: duration, intro/outro, opening and ending cues, segment order, distinctive transitions and any known cuts.
- Stable platform video ID or canonical source URL, plus audio/visual fingerprints from multiple distinctive sections.

For music, for example, a reaction to the studio track must not be treated as a match for a live concert performance. A reaction to one live performance must not be substituted with a reaction to a different concert, festival, date, acoustic rendition or cover just because the song is the same. The same principle applies to alternate edits and versions of other media.

#### Version-aware search

- Include exact performance/release identifiers in search queries: event, venue, year/date, tour, session, version label and distinctive source title.
- Search for the precise source URL or video ID when the provider supports it.
- Expand to alternate spellings and known aliases, but do not silently broaden from one version to every version of the underlying work.
- If the source is a live show, explicitly search for reactions to that live show/performance, not generic reactions to the song.
- Keep broader same-work results in a separate possible-alternatives list; never mix them into the exact-match shortlist.


#### Description credits and song attribution

Use the candidate video's description as an additional structured source of evidence. Parse publicly available description text and supported metadata for:

- Explicit song credits, including track title, credited artist, featured artists and original songwriter where stated.
- Music identifiers such as ISRC, catalogue/release identifiers, album and release year where supplied.
- Links to the original song, official music video, live performance or source video.
- Performance credits such as event, venue, date, tour, session, broadcast and performer lineup.
- Chapter labels, pinned/creator-supplied credits exposed through supported interfaces, and other explicit source attribution where available.

Normalise spelling, punctuation, featured-artist formatting, aliases and common title variants, while retaining the original credit text for audit and display. Distinguish the credited composition/song from the actual recording or performance being reacted to.

Scoring and interpretation:
- A matching song title and artist is useful evidence that the candidate concerns the same work, but does not establish the same recording, edit or live performance.
- A description link to the exact source video/performance is stronger evidence than a plain song credit, but still verify the candidate's actual content where possible.
- Matching event, venue, date, tour or session credits can strengthen exact-performance confidence.
- Conflicting credits, multiple songs, medleys, covers, remixes or vague credit lines should reduce confidence or produce an explicit ambiguous/partial classification.
- Missing descriptions or missing credits are unknown evidence, not automatic rejection.
- Never auto-admit a candidate solely because its description credits the same song.

Show useful matched credits in the candidate review UI, for example: "Song credit matches" or "Live event credit matches", and clearly distinguish these from "Exact performance verified".

#### Version verification and admission gates

- Compare multiple audio-fingerprint windows against the actual source recording. Shared lyrics, melody or a common backing track are not enough to prove the same recording.
- Compare multiple visual scenes, camera angles, stage/background details, clothing, set list/order, on-screen graphics and performance cues when available. For other media, compare distinctive scenes and edit order.
- Check transcript/captions and metadata for performance or edition identifiers, but treat title/description claims as supporting evidence rather than proof.
- Require consistent evidence that the candidate contains the same specific version. If the evidence only proves the same song/work, classify it as **same work, different or unconfirmed version** and do not auto-add it.
- If a candidate reacts to several versions or switches between versions, mark the matching time ranges and only allow it under a clearly labelled partial/mixed-version approval.
- Never estimate a precise sync offset by matching a different recording of the same song. Similar tempo or lyrics can create false alignment.
- If the exact version cannot be established confidently, leave the candidate out of automatic wall population and ask the user to approve it as an alternative version if they want.

The user should be able to choose a strictness setting:
- **Exact version only (default):** same recording/performance/edit required; uncertain or different versions are excluded from automatic selection.
- **Allow close alternatives:** show different performances/edits in a separate review group, clearly labelled with the difference; never present them as exact matches.
- **Manual choice:** allow the user to select a different version deliberately.

Version identity is a hard gate for automatic selection. Familiarity, creator preference, popularity, high general similarity or a good sync estimate must never override it.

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


### Thumbnail-based reactor selection and wall confirmation

The candidate shortlist should lead into a dedicated, remote-friendly **Reactor Selection** screen. The user chooses the reactors; discovery does not silently fill the wall.

#### Browse and select
- Present verified candidates as a scrollable grid or horizontal browsing strip of thumbnail cards. Each card shows the video thumbnail, creator/channel, title, duration and a concise match/version status.
- Make the entire card focusable with Android TV D-pad navigation. Clearly distinguish keyboard/remote focus from selected state.
- Let the user tick/untick candidates without opening each video. Selected cards show a persistent checkmark and selection order; show a live selected count.
- Provide useful sort/filter controls such as best exact-version match, familiar creators, recurring compilation favourites, language, duration and channel. Filters must not weaken exact-version or playback eligibility gates.
- Where supported, allow a short preview or details view before selection. Do not autoplay a candidate merely because focus moves over its thumbnail.
- Prevent duplicate video IDs and clearly label partial matches, alternative versions and unverified candidates. Unverified or wrong-version candidates must not be presented as ordinary verified selections.
- Allow manual URL addition through a separate add-source action, then run it through the same verification and eligibility pipeline.

#### Review and confirm
- Provide a review step showing only the user's selected reactors, with remove/reorder/replace actions and the original video identified as the master.
- Display the selected count against the device's current tested capacity. If the user selects more than the current safe capacity, explain the limit and let them reduce the selection; do not silently degrade or drop selected videos.
- On confirmation, create the wall and automatically choose a balanced grid arrangement for the selected count. Keep the original video visually prominent and place reactors in evenly sized tiles with consistent gaps, aligned edges and sensible aspect-ratio handling.
- The layout should respond to screen size/orientation and selection count, avoiding awkward empty spaces and unnecessary tiny tiles. Preserve a stable, predictable reading/focus order.
- Let the user return to selection without losing their choices. During playback, support replacing or removing an individual reactor and then reflowing the grid without restarting the original video.
- Preserve the user's chosen selection for the current session. Do not assume that a previous selection remains suitable for a different original video.

#### Layout and playback safeguards
- The original video remains the master and must not be counted as one of the selected reactor slots.
- Automatic layout is presentation only: it must not change source-match verification, playback permissions or the device's tested concurrency limit.
- Prepare selected reactors muted and synchronise them before enabling commentary. If a selected stream fails, show the affected tile and offer a replacement; do not silently substitute a different creator/video.
- If the selected wall exceeds runtime capability, explain the safe maximum and offer a smaller layout. Preserve the original video and soundtrack at all times.
- Use the Android TV remote for browsing, selection, review, confirmation and in-wall controls; touch interaction can be supported on phone/tablet builds where applicable.

This is a required user-selection workflow. It is a design requirement until the selection screen, state management, grid layout and playback integration are implemented and tested.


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


## 13. Familiar creator preference from the user's watch history

The discovery ranker should optionally favour creators and channels the user has watched before, using only watch-history data the user has explicitly connected or supplied.

### Privacy and data access

- Do not assume the app can read YouTube watch history through the existing playback integration. Use an official, supported account connection/export or user-provided history file only where permitted.
- Explain what history fields are used and why. Request explicit opt-in before importing or using watch history for personalisation.
- Prefer processing locally on the TV/device or a user-controlled companion workflow. Retain only the minimum derived creator/channel preference data needed for ranking, not a permanent copy of the full watch history.
- Provide controls to pause personalisation, clear the derived creator profile, exclude individual channels, or disconnect/delete imported history.
- Never infer sensitive traits or build categories about the user from watched videos. Use watch history only to identify creator/channel familiarity for this feature.
- If history is unavailable or permission is withdrawn, revert cleanly to the standard discovery ranking.

### Familiarity score

For each candidate creator/channel, calculate a bounded familiarity score from available history signals:

- Whether the user has watched that creator/channel before.
- Recency of the last watch.
- Frequency of distinct watches over a capped time window.
- Whether the user has returned to the creator across multiple sessions.
- Optional positive feedback the user explicitly gives to a reactor in this app.

Use diminishing returns so repeatedly watching one creator does not dominate the ranking indefinitely. Recent and repeated viewing can increase familiarity, but a single accidental/short watch should contribute very little. Do not treat watch duration as an endorsement without sufficient evidence.

### Ranking integration

- Apply familiarity as a modest ranking bonus after hard eligibility and source-match checks.
- Initial tuning suggestion: familiarity may contribute up to 10% of the final ranking score, taken from the general metadata/popularity tie-breaker portion rather than weakening audio/visual source-match verification.
- Keep source-match confidence, offset consistency, playback availability and safety/eligibility as hard gates. A familiar creator must never outrank a candidate that does not actually react to the source.
- Show a discreet reason such as "You've watched this creator before" so the user can understand the preference.
- Add a ranking preference with options: Familiar creators, Balanced (default), and Discover new creators. The setting changes ranking only; it must not remove other valid candidates.
- Include a "not interested" and "don't prioritise this creator" action. Explicit user feedback should outweigh passive watch-history familiarity.
- Maintain creator diversity so a high familiarity score does not fill all 16 tiles with the same channel or group.

### Cold start and fairness

- If no watch history is connected, use the existing relevance-first ranking.
- New creators remain eligible and can rank highly on strong source-match evidence, quality and user feedback.
- Do not penalise small channels or creators simply because they have not appeared in the user's history.
- Measure whether familiarity improves approval rate without increasing false source matches or reducing creator diversity.


## Current implementation status

This document is a design specification. Reactor discovery, fingerprint verification, ranking, automatic wall population and candidate playback are not yet implemented. The existing wall remains a UI preview until the playback and discovery pipelines are built and tested.


### User-approved music-reactor preferences

The user has asked the discovery system to favour individual music-reaction creators found in their supplied YouTube watch history, while excluding reaction-compilation and mashup channels. This is a preference list for ranking, not a whitelist or a claim that every listed channel exclusively publishes music reactions.

Initial preferred individual channels (watch counts are appearances in the supplied history, not unique videos or endorsements):

| Creator/channel | History appearances |
|---|---:|
| InnaSoloMusic | 25 |
| The Wolf HunterZ | 26 |
| Double Take Reacts | 15 |
| The Vocalyst | 3 |
| AileenSenpai | 3 |
| Slashley | 3 |
| Abigirl Reacts | 3 |
| BabantheKidd | 2 |
| Lilly Jane Reacts | 1 |
| Kathryn Layne Reacts | 1 |
| Rebeka Luize Budlevska | 1 |
| Just Jen Reacts | 1 |
| The Fairy Voice Mother | 1 |
| Songs From A Suitcase | 1 |
| Tara Simon Studios | 2 |

Derek Brooks is explicitly excluded: the sampled watch-history entries show reaction compilations featuring other reactors, not Derek personally reacting. Compilation/mashup channels such as Mr Gosling, What a load of bollocks, Jangtin, Ace N Black, Kevsboldhead, REACTORS GOIN' CRAZY, Subbotin, WPS Reaction, Mosaic Reactions, Shotaholic, WonderMommaOG and Codebyfire_msx must not receive the individual-reactor preference boost.

Ranking behaviour:
- Give the listed individual channels a modest familiarity/preference boost when they are independently verified as reacting to the exact source video.
- The boost must never override source-match confidence, synchronisation, playback eligibility, creator blocks or user exclusions.
- Keep unlisted individual music reactors eligible; do not turn this preference list into a hard filter.
- Do not favour compilation/mashup channels under this preference, even if they appear frequently in watch history.
- Allow the user to remove or add preferred creators and reset the preference list.
- Treat this as a locally stored, user-approved preference profile; do not commit imported watch-history records or personal viewing data to the public repository in a production implementation.


### Frequently featured individual reactors from watched compilations

Keep a separate preference signal for individual reactors who recur inside reaction compilations. These are not compilation uploaders. The first provisional set below is based on repeat appearances in the descriptions/credits of three inspected music compilations from the user's watch history (Derek Brooks's DragonForce and Queen compilations, and Mr Gosling's ELO "Telephone Line" compilation). It is not yet an exhaustive frequency count across the user's full compilation watch history.

**Verified repeat appearances in the inspected compilations:**
- Alex Hefner
- King KTF
- No Life Shaq
- Trash Talkers
- The Charismatic Voice
- StaceyRPG
- Sing With Emma Today
- Jamel_AKA_Jamal

The first four appear in both the inspected DragonForce and Queen compilation credits. The Charismatic Voice, StaceyRPG and Sing With Emma Today appear in both the inspected Queen and ELO compilation credits. Jamel_AKA_Jamal appears in both the inspected DragonForce and ELO compilation credits.

Ranking rules:
- Give these reactors a provisional recurring-compilation preference boost, separate from the user's direct-watch-history familiarity boost.
- Increase the boost only after counting appearances across additional compilation credits; store a count and evidence/source references for each match.
- Count unique compilation videos, not repeated segments within one compilation.
- Resolve channel aliases carefully and do not merge similarly named creators without evidence.
- Never favour the compilation publisher itself under this signal.
- The preference boost applies only after a candidate is verified as an individual reactor responding to the exact currently playing source; it cannot override source-match, sync, playback, safety or user-block gates.
- Keep this list provisional and editable. Do not describe it as the definitive most-featured list until the relevant watched compilations have been inspected systematically.
