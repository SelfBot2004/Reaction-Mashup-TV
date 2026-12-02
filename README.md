<p align="center">
  <img src="assets/reaction-mashup-tv-logo.svg" alt="Reaction Mashup TV" width="620">
</p>

<p align="center">
  <strong>One video. Multiple reactions. One shared viewing experience.</strong>
</p>

<p align="center">
  An open-source Android TV project exploring synchronised reaction viewing, built on the SmartTube codebase.
</p>

<p align="center">
  <a href="https://github.com/SelfBot2004/Reaction-Mashup-TV/actions"><img alt="GitHub Actions" src="https://img.shields.io/github/actions/workflow/status/SelfBot2004/Reaction-Mashup-TV/build-tv-apk.yml?label=TV%20build"></a>
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-39D98A.svg"></a>
  <a href="https://github.com/SelfBot2004/Reaction-Mashup-TV"><img alt="Platform: Android TV" src="https://img.shields.io/badge/platform-Android%20TV-26332B.svg"></a>
  <a href="https://github.com/SelfBot2004/Reaction-Mashup-TV/issues"><img alt="Issues" src="https://img.shields.io/github/issues/SelfBot2004/Reaction-Mashup-TV"></a>
</p>

---

## About

**Reaction Mashup TV** is an independent, open-source Android TV application project. The idea is to let viewers watch an original video alongside multiple creators reacting to that same video, arranged in a single reaction wall.

The project is based on [SmartTube](https://github.com/yuliskov/SmartTube), retaining its Android TV-oriented foundation while developing a distinct reaction-viewing experience and visual identity.

The intended experience puts the original video at the centre, with individually framed reaction feeds around it. The original video's soundtrack remains primary; each reactor is intended to have independent mute and volume controls.

### Visual identity

The interface uses a charcoal-and-green palette designed for television viewing:

| Token | Colour | Use |
|---|---|---|
| Charcoal | `#111613` | Main background |
| Dark surface | `#1C2420` | Panels and cards |
| Raised surface | `#26332B` | Elevated controls |
| Electric green | `#39D98A` | Focus and primary accent |
| Deep green | `#1D6B48` | Secondary accent |
| Soft white | `#F4F7F5` | Primary text |
| Muted sage | `#AAB8AF` | Secondary text |

Each reaction feed is designed as its own rounded tile, with visible charcoal spacing between neighbouring feeds and a clearer accent outline for the focused tile.

## Project status

<sub>Pre-release development — not a finished or production-ready app.</sub>

The repository currently contains the SmartTube-derived Android TV application foundation and an early Reaction Wall preview. The preview includes a layout, placeholder reactor tiles and remote-navigation work.

**The full multi-video experience is not implemented yet.** Real simultaneous reaction playback, reliable cross-stream synchronisation, independent commentary mixing, automatic reaction discovery and device-capacity scaling remain development work. Do not treat screenshots, design documents or preview tiles as proof that those features are operational.

The first engineering milestone is a real original video plus one independent reaction stream. The wall will only expand after playback, audio behaviour and device limits have been tested.

## Planned experience

- A central original video with separate reaction tiles around it.
- Per-reactor mute and volume controls, with reactors muted by default.
- Synchronisation against the original video's playback timeline.
- A reaction selection and review flow, with user approval before adding feeds.
- Responsive layouts that adapt to the TV's actual decoding and performance capacity.
- A TV-first interface with D-pad navigation and clear focus states.
- Further playback tools such as an audio equaliser, volume normalisation, timestamp bookmarks and automatic chapter generation.

These are product goals, not a claim that every item is already available.

## Platform and development

- **Target:** Android TV and compatible Android TV devices.
- **Primary interface:** television remote / D-pad.
- **Language and build:** Android project using Gradle, Java and Kotlin components.
- **Repository:** [SelfBot2004/Reaction-Mashup-TV](https://github.com/SelfBot2004/Reaction-Mashup-TV)
- **Upstream project:** [yuliskov/SmartTube](https://github.com/yuliskov/SmartTube)

Builds and implementation status can be followed through [GitHub Actions](https://github.com/SelfBot2004/Reaction-Mashup-TV/actions), the [commit history](https://github.com/SelfBot2004/Reaction-Mashup-TV/commits/master) and the [roadmap](REACTION_MASHUP_ROADMAP.md).

## Credits and acknowledgements

Reaction Mashup TV is an independent fork and adaptation of the open-source **SmartTube** project. This project would not exist without that work.

- **Yurii ([@yuliskov](https://github.com/yuliskov))** — creator and principal developer of SmartTube, whose codebase provides the foundation for this project.
- **SmartTube contributors** — thanks to everyone who has contributed code, fixes, translations, testing and community support. See the [upstream contributor history](https://github.com/yuliskov/SmartTube/graphs/contributors).
- **[@pixkk](https://github.com/pixkk)** — credited by SmartTube upstream for SABR streaming and TV PoToken/challenge-generation contributions.
- **[@Jupiops](https://github.com/Jupiops)** — credited by SmartTube upstream for SABR CDN support.
- **Open-source library and tooling authors** — including the AndroidX / Android Open Source Project teams, the ExoPlayer project, Glide, the WebP decoder project, Kotlin, Gradle and the testing-library maintainers. See [Third-party notices](THIRD_PARTY_NOTICES.md) and the dependency declarations in the Gradle build files.
- **YouTube and Google** — referenced only as platform/service names where relevant. They do not sponsor, endorse or maintain this project.

The Reaction Mashup TV name, visual system and original project-specific code are separate from SmartTube. Please see the notices below for licence and trademark details.

## Licence and legal notices

The inherited SmartTube source is distributed under the **MIT License**. The upstream copyright and licence notice is retained in [LICENSE](LICENSE). Original upstream notices must remain with the portions of code they cover.

Third-party components retain their own copyright and licence terms. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). This project does not claim ownership of upstream SmartTube code or third-party libraries.

**Reaction Mashup TV is not affiliated with, endorsed by, or sponsored by SmartTube, Google or YouTube.** Android, Android TV, Google and YouTube are names/trademarks of their respective owners. YouTube content remains the property of its respective creators and rights holders. Users are responsible for ensuring that their use of content complies with applicable terms and law.

## Contributing and contact

Bug reports, feature proposals and code contributions are welcome. Please check the [roadmap](REACTION_MASHUP_ROADMAP.md) and existing [issues](https://github.com/SelfBot2004/Reaction-Mashup-TV/issues) before opening a new issue.

When contributing, preserve upstream copyright headers and third-party notices. Clearly identify any new assets, libraries or code copied from another project, and include the applicable licence information.

---

<p align="center">
  <sub>Reaction Mashup TV · Independent open-source Android TV project · Built on SmartTube</sub>
</p>
