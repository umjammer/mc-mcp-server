[![Release](https://jitpack.io/v/umjammer/mc-mcp-server.svg)](https://jitpack.io/#umjammer/mc-mcp-server)
[![Java CI](https://github.com/umjammer/mc-mcp-server/actions/workflows/maven.yml/badge.svg)](https://github.com/umjammer/mc-mcp-server/actions/workflows/maven.yml)
[![CodeQL](https://github.com/umjammer/mc-mcp-server/actions/workflows/codeql.yml/badge.svg)](https://github.com/umjammer/mc-mcp-server/actions/workflows/codeql.yml)
![Java](https://img.shields.io/badge/Java-25-b07219)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3%20|%2026.4-green)](https://www.minecraft.net/)

# mc-mcp-server

<img alt="image" src="server/src/test/resources/duke_mc_mcp.png" width="160" />

⛏️ Model Context Protocol server for Minecraft.

## Install

 * [maven](https://jitpack.io/#umjammer/mc-mcp-server)

## Usage

<img alt="image" src="server/src/test/resources/SS.png" width="480" /> &nbsp;&nbsp;claude opus5.5 build the castle

the bot joins a minecraft java edition **26.3** or **26.4** server as an offline player,
so the server needs `online-mode=false`. op the bot (`/op LLMBot`) if you want it to run commands.

build the fat jar with `mvn package` and run

```
java -jar target/mc-mcp-server-*-all.jar [-mc 26.3] [-host localhost] [-port 25565] [-username LLMBot]
```

`-mc` is the minecraft version of the server, `26.3` (default) or `26.4`.

### tools

| name | description |
|------|-------------|
| get-position | position, game mode and health |
| move-to-position | walks to a position with path finding (walk, step up, drop down) |
| look-at | turns the head to a position |
| jump | jumps |
| move-in-direction | walks forward/back/left/right for a duration |
| list-inventory, find-item | inventory contents |
| equip-item | moves an item to the hand, off-hand or an armor slot |
| place-block | places the held block (walks within reach if needed) |
| dig-block | digs a block, takes the vanilla breaking time in survival |
| get-block-info, find-block | reads the bot's copy of the loaded chunks |
| find-entity | the nearest entity by type or player name |
| send-chat | chat, or a command when it starts with `/`; returns the server's response messages |
| build-blocks | places a list of blocks in one call: equips items, orders placements so each block has support, walks within reach, builds temporary pillars for high positions, resumable |
| fill-region | fills a box (solid, hollow or walls) the same way |
| clear-region | digs a box from the top (optionally only matching blocks, e.g. logs), with the best tool in the inventory |
| scan-area | height map of an area (optionally ignoring trees) for planning |

the bot walks through leaves by digging them, and picks the best tool (axe, pickaxe, shovel, hoe) for digging.

### make a video

bots perform a script on a stage in minecraft, AquesTalk speaks the lines and an mp4 comes out.
[`video/examples/making-of/making-of.json`](video/examples/making-of/making-of.json) is ゆっくり解説 of how it works, made by itself.

| tool | description |
|------|-------------|
| create-video | makes an mp4 from a script (json), returns at once. `from`: `voice` everything (default), `render` keeps the take (after changing cameras), `edit` keeps the picture too |
| video-status | progress or result |

```
script.json ─ voice (AquesTalk10, intel java) ─ take (server + bots + client with ReplayMod) ─ render (ReplayMod) ─ edit (ffmpeg) ─ mp4
```

| module | |
|--------|-|
| `speech` | text to wave files by vavi-speech2, runs on x86_64 java because AquesTalk is intel only |
| `video` | script, timeline, stage, slides, subtitles, music, editing and the mcp tools |
| `director` | client mod (fabric, not a part of the maven build): skins of offline players, joins the stage, drives ReplayMod |

the script has `cast`, `setup` (server commands which build the stage), `cameras`, `slides` and `lines`, see
[`VideoScript.java`](video/src/main/java/vavi/games/minecraft/video/VideoScript.java). one line is

```json
{ "who": "Marisa", "text": "スクリーンに注目だぜ。", "emote": "point", "camera": "screen", "slide": "script" }
```

emotes are `talk_a`, `talk_b`, `listen`, `point`, `think`, `proud`, `surprise`, `wave`, `cheer`
([Emotecraft](https://modrinth.com/plugin/emotecraft) format, in `video/src/main/resources/emotes`).

nothing is played while a video is made: voices are written to files and the client has no sound device.

#### setup

tested on an apple silicon mac only.

1. [Prism Launcher](https://prismlauncher.org/) with a 26.3 fabric instance started once (libraries, assets and java are taken from it)
2. `tmp/video/server`: `fabric-server.jar` ([fabric server launcher](https://fabricmc.net/use/server/) for 26.3), `eula.txt` agreed by you, `mods/` with fabric-api, Emotecraft and PlayerAnimationLibrary
3. `tmp/video/client/mods`: fabric-api, Emotecraft, PlayerAnimationLibrary and [ReplayMod](https://modrinth.com/mod/replaymod)
4. ffmpeg, an x86_64 java 25, and [vavi-speech2](https://github.com/umjammer/vavi-speech2) with the AquesTalk key in its `local.properties` and the sudachi dictionary
5. `mvn package`, and `(cd director && ./gradlew build)` by java 25

paths are overridden by `video.properties` in the working directory, the keys are in
[`Config.java`](video/src/main/java/vavi/games/minecraft/video/Config.java). without mcp

```
java -cp target/mc-mcp-server-*-all.jar vavi.games.minecraft.video.VideoMaker script.json out.mp4 [voice|render|edit] [video.properties]
```

before publishing a video check the licenses of AquesTalk and the characters. `director` links ReplayMod (GPL-3).

### minecraft versions

what depends on the minecraft version is in a plugin, the rest doesn't know mcprotocollib.

| module | |
|--------|-|
| `core` | the bot, the mcp server and the plugin api (`vavi.games.minecraft.mcp.spi`) |
| `plugins/common` | plugin source shared by the versions, compiled against each mcprotocollib |
| `plugins/26.3`, `plugins/26.4` | the plugins: differences of the version and its game data |
| `server` | packaging: puts each plugin and its mcprotocollib in `plugins/${version}/` of the fat jar, loaded by its own class loader |

to add a version

1. copy `plugins/26.4`, change the version in `pom.xml`, the provider class and `META-INF/services`
2. generate the game data `blocks.tsv` and `items.txt` by [`tools/GenerateGameData.java`](tools/GenerateGameData.java) with the vanilla server of the version (usage is in the source)
3. add the module and the mcprotocollib version to `pom.xml`, and the dependency and the unpack execution to `server/pom.xml`

## References

 * https://github.com/GeyserMC/MCProtocolLib
 * https://github.com/modelcontextprotocol/java-sdk
 * https://github.com/yuniko-software/minecraft-mcp-server
 * https://github.com/ReplayMod/ReplayMod
 * https://github.com/KosmX/emotes
 * https://github.com/umjammer/vavi-speech2

## TODO

- rename to `vavi-mcp-minecraft`

---

<sub>image designed by @umjammer, drawn by nano banana</sub>
