# GeekedClient credits and licensing

The [MIT license](LICENSE) applies to GeekedClient's original code, shaders, build logic and documentation. Third-party components retain their own licenses. The code license does not grant rights to any logos, trademarks, third-party recordings or other artwork.

## Included components

| Component | Location | Terms |
| --- | --- | --- |
| Poppins 4.004, Medium, SemiBold and Bold | `src/main/resources/assets/geeked/font/` | Copyright 2020 The Poppins Project Authors. [SIL Open Font License 1.1](LICENSES/Poppins-OFL.txt) · [Upstream](https://github.com/itfoundry/Poppins) |
| Gradle Wrapper 9.2.1 | `gradlew`, `gradlew.bat`, `gradle/wrapper/` | [Gradle license](LICENSES/Gradle-LICENSE.txt) · [Notices](LICENSES/Gradle-NOTICE.txt) · [Checksums](https://gradle.org/release-checksums/) |

The compiled mod includes the GeekedClient license and Poppins license. The Gradle Wrapper is only used to build the project.

## Resources and services

- Textures, branding, and sound effects come from the GeekedClient project. Their inclusion does not place them under the MIT code license. The files under `assets/minecraft/` are interface overrides. The repository does not include Minecraft game binaries.
- Five Java files in `client/inspect` were reconstructed from GeekedClient 1.12.0 to preserve its inspection behavior. The inspection sounds also come from that release.
- The public build uses the Geeked badge and a generated silent Ogg cue for Griddy, Laugh It Up and Take the L. The original recordings and the Spotify badge are omitted. See `processResources` in `build.gradle` for the optional local file paths.
- Gradle resolves Minecraft, Yarn, Fabric Loader and Fabric API during the build. They remain subject to their own terms.
- Spotify and Minecraft are trademarks of their respective owners. GeekedClient is an independent project. Lyrics and cover art fetched at runtime belong to their respective rights holders. Synced lyric search uses [LRCLIB](https://lrclib.net/).

