# Reaction Mashup TV — UI and visual identity

## Design goal

Make Reaction Mashup TV feel as coherent and dependable as SmartTube, while improving clarity and giving the reaction-wall experience a distinct identity. The app should feel like one product: not SmartTube with an unrelated screen bolted on, and not a completely unfamiliar replacement UI.

The guiding balance is **SmartTube familiarity, clearer hierarchy, Reaction Mashup TV identity**.

## Visual identity

- Use the Reaction Mashup TV name consistently in the launcher, app header, sign-in, settings, empty states, dialogs and about screen.
- Create a recognisable app icon, Android TV banner and matching in-app logo/wordmark. Do not rely on the renamed text label as the only branding.
- Use the selected charcoal-and-green identity: charcoal base (#111613), raised charcoal surfaces (#1C2420 / #26332B), electric green accent (#39D98A), deeper green (#1D6B48), soft white primary text and muted sage secondary text. The shared tokens live in `smarttubetv/src/main/res/values/colors.xml`; screens should consume these tokens rather than inventing unrelated shades.
- Use a small, consistent palette: background/surface levels, primary text, secondary text, divider, focus/selection accent, warning and error. Maintain strong contrast at normal sofa viewing distance.
- Use one typography scale and consistent icon style, corner radii, tile spacing and control heights. Avoid decorative gradients, excessive glow, noisy borders and oversized branding.
- Keep branding visible but quiet. The content and original video remain the visual focus.

## Navigation and integration

- Preserve SmartTube's familiar Android TV interaction model, remote/D-pad navigation, back behaviour, playback controls and established screen patterns wherever practical.
- Integrate Reaction Wall as a first-class destination in the existing navigation and playback experience. Avoid a separate launcher-only utility that feels disconnected from the main app.
- Reuse existing app components, themes, dialogs, settings patterns and playback infrastructure where they fit. Extend shared components rather than creating visually inconsistent duplicates.
- Keep standard single-video browsing and playback working as before. Reaction features must be additive and must not break the existing SmartTube-derived experience.
- Provide a clear, predictable route into and out of Reaction Wall, with the current source video retained when moving between selection and playback.
- Keep sign-in, account state, preferences, error handling and settings consistent with the rest of the app.

## Screen hierarchy and behaviour

### Home and browsing
- Keep the familiar content-first browsing layout.
- Use consistent title, metadata, thumbnail and focus treatments.
- Give Reaction Wall a clear entry point and concise explanation, without crowding the home screen or displacing core browsing.

### Reactor selection
- Present verified candidates as a clean thumbnail grid/list with creator, video title and a compact match/confidence indicator.
- Make focused, selected and unavailable states visually distinct. Focus is not selection.
- Show the selected count and available device capacity; make add/remove, review and confirm actions obvious.
- Do not autoplay videos merely because a tile receives focus. Preview should be an explicit action.
- Preserve selection when opening details and returning. Explain why a candidate is rejected or unavailable in plain language.

### Reaction Wall
- Keep the original video unmistakably primary. Reactor tiles should be secondary and evenly spaced, with consistent gutters and restrained metadata.
- Reflow layouts cleanly for 1–16 reactors and different TV aspect ratios. Never shrink the original into an indistinguishable tile.
- Avoid persistent overlays over faces or important video content. Put controls in a predictable overlay or side panel and hide them when not in use.
- Provide clear but unobtrusive per-reactor states such as syncing, synced, buffering, low confidence and unavailable. Do not use colour alone to communicate status.
- Expose per-reactor mute/volume and replacement actions without filling every tile with permanent buttons.
- If device capacity is exceeded, explain the limit and offer a lower-load layout; never silently remove a selected reactor or degrade the original playback.

### Settings and account
- Group reaction-specific settings under a clearly named Reaction Wall section, while keeping common playback and account settings in their familiar locations.
- Use plain-language descriptions, sensible defaults and reversible controls. Distinguish settings that affect only reactor streams from those that affect the original.
- Keep QR/manual-code sign-in consistent with the inherited SmartTube flow where supported, but apply Reaction Mashup TV branding and explain account permissions accurately.

## TV usability and accessibility

- Design for a 10-foot viewing distance and remote control first; touch support is secondary.
- Every actionable control must have a visible focus state, logical D-pad order and predictable Back behaviour.
- Keep focus indicators strong and consistent; do not confuse focus with selected, playing or muted states.
- Use readable text sizes, high contrast, clear labels and large hit/focus targets. Avoid relying on tiny icons or colour alone.
- Keep common actions shallow and predictable. Use confirmation only for destructive or hard-to-reverse actions.
- Test on the target Digihome Android TV and at multiple resolutions/aspect ratios, not only in an emulator or phone preview.

## Motion and polish

- Use short, purposeful transitions for focus, selection, grid reflow and panel changes. Motion must not delay remote interaction.
- Avoid animations that obscure playback, cause frame drops or compete with the video.
- Loading, empty, error and offline states should all be designed, branded and actionable rather than showing raw technical failures.
- Keep spacing, alignment, thumbnail crops, text truncation and tile sizing consistent across screens.

## Implementation approach

1. Audit the inherited SmartTube theme, navigation, reusable components, focus handling and playback overlays before redesigning screens.
2. Establish shared brand tokens and assets: icon, banner, wordmark, colours, typography and component dimensions.
3. Apply the brand consistently to existing app chrome while preserving familiar SmartTube behaviour.
4. Integrate Reaction Wall and Reactor Selection into existing navigation and shared components.
5. Validate remote navigation, readability, visual consistency and playback performance on the target TV.
6. Only then add detailed animation and secondary polish.

## Acceptance criteria

- A user familiar with SmartTube can browse, navigate, sign in and use standard playback without relearning the app.
- Reaction Mashup TV is recognisable from its launcher icon/banner and consistent in-app identity, not just its app name.
- Home, browsing, settings, sign-in, selection and wall screens look like parts of the same application.
- Focus, selection, playing, muted and sync states are unmistakable from the sofa and with a remote.
- The original video remains visually primary in every wall layout.
- Reaction features do not regress standard browsing/playback or interrupt the original stream.
- The interface is tested on the actual target Android TV for D-pad navigation, legibility, layout and performance.

## Current status

This document defines the visual and interaction requirements. The current ReactionWallActivity is a functional layout preview with placeholder tiles, not a completed integrated UI. A full visual audit, central brand asset set, shared-component integration, reactor selection screen and on-device polish remain to be implemented and tested.
