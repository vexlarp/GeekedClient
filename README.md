# GeekedClient

A client-side Fabric mod for **Minecraft Java 1.21.11**. Customize the HUD, bring Spotify lyrics into the world, or fly through Blossom’s moonlit sky.

![GeekedClient’s Game tab over a snowy mountain range at Minecraft GUI Scale 3](docs/game-menu.png)

## Install

1. Set up Minecraft 1.21.11 with Java 21, Fabric Loader 0.19.5 or later, and Fabric API for 1.21.11.
2. Download the latest [GeekedClient JAR from Releases](https://github.com/vexlarp/GeekedClient/releases/latest) and place it in your instance’s `mods` folder. Keep only one version of GeekedClient installed. The [changelog](CHANGELOG.md) lists what is new. You can also [build the JAR from source](#build-from-source).
3. Start the Fabric profile. Press **Right Shift** to open the menu. Left-click a module to toggle it or right-click to configure it. Press **B** for emotes.

## Try it in game

| Menu | What to try |
| --- | --- |
| **Game → Atmosphere** | Pick a sky: Blossom, Nebula, Aurora, Galaxy, Eclipse or Sunset. Adjust clouds and fog, plus Blossom’s moon and petals. |
| **Game → Stream mode** | Set a frame cap and reduce visual effects. The default cap is 120 FPS. A lower Minecraft limit still takes priority. |
| **Player** | Preview wings and inspection animations, then drag the preview to rotate it. |
| **HUDs → Media → Spotify HUD** | Enable Lyrics, select **Up close 3D** and choose a solid colour or gradient. |
| **Settings → Layout** | Try the top, side and compact layouts. The menu and Geeked HUD keep the same pixel scale when you change Minecraft’s GUI Scale. |

The public build keeps the emote animations and uses silent cues for Griddy, Laugh It Up and Take the L. It uses the Geeked badge on the Spotify card. See [credits and resource notes](THIRD_PARTY.md).

## Spotify and lyrics

Spotify HUD is off by default. When enabled, it reads playback information from the local desktop player. Windows uses a [PowerShell media helper](src/main/resources/assets/geeked/spotify/smtc.ps1), macOS uses AppleScript and Linux uses MPRIS through `dbus-send`.

While the HUD is active, each new track can trigger a lookup even if lyric display is off. The mod checks for a local timed lyric file first. If it finds no usable file, it sends the title, artist and available album and duration to [LRCLIB](https://lrclib.net/). It can also fetch the cover image from a URL supplied by the player. Disable the Spotify HUD to stop playback polling.

For custom timing, save a UTF-8 file under `config/geeked/lyrics/Artist - Title.lrc` in the Minecraft instance. Match the names shown by Spotify and replace invalid filename characters with underscores. Change tracks and come back to reload. A word-timed line looks like this.

```text
[00:03.00]<00:03.00>Pink <00:03.45>petals <00:03.95>drift
```

**Up close 3D** follows the playback clock. Word timestamps take priority. For line-only lyrics, the mod estimates when each word starts. On Windows, **Audio sync** also reads Spotify’s output level to adjust estimated timing. It does not use a microphone. If the words appear early, try a negative **Timing** offset.

## Build from source

Install a Java 21 JDK, set `JAVA_HOME` and run the matching command from the folder containing `settings.gradle`. The first build downloads Gradle and the Minecraft and Fabric dependencies.

| Task | Windows PowerShell | macOS or Linux |
| --- | --- | --- |
| Build and test | `.\gradlew.bat clean build` | `sh gradlew clean build` |
| Start a development client | `.\gradlew.bat runClient` | `sh gradlew runClient` |
| Check UI scale and lyric timing | `.\gradlew.bat verifyUiScale verifyLyrics` | `sh gradlew verifyUiScale verifyLyrics` |

Install **`build/libs/GeekedClient-1.20.5.jar`**. The companion `-sources.jar` contains source files for development.

## Code map

- [Menu and scale](src/main/java/org/geek/geeked/client/gui/) handles layout, rendering and pointer input.
- [Spotify integration](src/main/java/org/geek/geeked/client/spotify/) contains playback adapters, lyric timing and 3D text rendering.
- [Sky renderer](src/main/java/org/geek/geeked/client/sky/) and [shaders](src/main/resources/assets/geeked/shaders/) control the skies and visual effects.
- [Mixins](src/main/java/org/geek/geeked/mixin/) connect GeekedClient to Minecraft.
- [Verification](src/verification/java/) contains offline checks. Run them before submitting a change.

## License

GeekedClient’s original code is available under the [MIT License](LICENSE). Keep the copyright and permission notice when redistributing it. See [third-party notices](THIRD_PARTY.md) for fonts, build tools and media.

