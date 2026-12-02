# Third-party notices and acknowledgements

This project is a derivative work based on the SmartTube Android TV application. It includes and adapts upstream source code and may include third-party libraries, submodules and assets. The following is a practical acknowledgement list, not a replacement for the copyright and licence files distributed with each component.

## SmartTube

- Project: [SmartTube](https://github.com/yuliskov/SmartTube)
- Main author / maintainer: [Yurii (@yuliskov)](https://github.com/yuliskov)
- Upstream contributors: [SmartTube contributors graph](https://github.com/yuliskov/SmartTube/graphs/contributors)
- Licence: MIT
- Copyright: Copyright (c) 2020-present yuliskov

The original [LICENSE](LICENSE) file is retained in this repository. The upstream project README specifically acknowledges:
- [@pixkk](https://github.com/pixkk) — SABR streaming and TV PoToken/challenge generation.
- [@Jupiops](https://github.com/Jupiops) — SABR CDN support.

These acknowledgements describe contributions credited by the upstream SmartTube project; they do not imply that those contributors worked on Reaction Mashup TV.

## Libraries, frameworks and build tooling

The Gradle build declares or includes components from the following projects. Their own licences and notices continue to apply:

- [Android Open Source Project / AndroidX](https://source.android.com/) — Android platform and AndroidX libraries, including TV/Leanback, media, annotation, RecyclerView, ConstraintLayout and Multidex components.
- [ExoPlayer](https://github.com/google/ExoPlayer) — media playback library and related extensions. This codebase includes local ExoPlayer modules/forks; consult the relevant module notices and source history.
- [Glide](https://github.com/bumptech/glide) — image loading and caching.
- [WebP decoder](https://github.com/zjupure/WebPDecoder) — WebP image decoding integration.
- [Kotlin](https://kotlinlang.org/) — language and runtime components used by the project.
- [Gradle](https://gradle.org/) and the [Android Gradle Plugin](https://developer.android.com/build) — build tooling.
- [JUnit](https://junit.org/), [Robolectric](https://robolectric.org/), [AndroidX Test](https://developer.android.com/training/testing) and [Espresso](https://developer.android.com/training/testing/espresso) — test dependencies.

The build also references networking, media-service, and other transitive components. Their exact versions and inclusion can vary by build variant and dependency resolution. The Gradle files and bundled module directories are the authoritative dependency record.

## Attribution requirements

- Do not remove or alter copyright headers in inherited source files.
- Keep the MIT licence text and upstream copyright notice with copies or substantial portions of SmartTube code.
- Retain each third-party component's licence and notice when redistributing it.
- Before publishing a release APK, generate and review a complete dependency licence report for the exact release variant, including transitive dependencies, native libraries, submodules and bundled assets. This acknowledgement page is not yet a verified exhaustive software bill of materials.

## Trademarks and content

SmartTube, Android, Android TV, Google and YouTube are names and/or trademarks of their respective owners. Their mention here is for attribution and compatibility context only. No endorsement or affiliation is implied.

Reaction videos, thumbnails, music and other YouTube media are not included as project-owned content by virtue of this source repository. Rights remain with their respective creators and owners.
