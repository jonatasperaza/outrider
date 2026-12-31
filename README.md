<img src="page/logo/outrider-logo.png" width="128" alt="Outrider icon">

# Outrider

Server-side Minecraft mod that generates terrain while your server has time to spare, so it is there when players set off. Players don't need to install it.

![Minecraft 26.1.2, 1.21.1 and 1.20.1](https://img.shields.io/badge/Minecraft-26.1.2_%7C_1.21.1_%7C_1.20.1-5aa83c)
![NeoForge, Forge and Fabric](https://img.shields.io/badge/Loader-NeoForge_%7C_Forge_%7C_Fabric-c98f14)
[![MIT license](https://img.shields.io/badge/License-MIT-6a4628)](LICENSE)

![The same elytra flight without and with Outrider](page/demo.webp)

Same world, same route: four minutes at base, then an elytra flight. The server has two cores. [Full video, 44 seconds](https://youtu.be/wFup8nikSys)

| Time into the flight | View loaded without Outrider | With Outrider |
|---|---|---|
| 0 to 5 s | 91% | 98% |
| 10 to 15 s | 31% | 84% |
| 20 to 25 s | 22% | 84% |
| 30 to 35 s | 19% | 58% |

## What it does

- **While players mine or build**, it slowly generates the area around them, further out in the direction they were travelling.
- **While they travel**, it follows the curve of their route and generates the next few seconds of it first, then a narrower strip further ahead.
- **What players can see comes first.** It waits while anybody still has a missing chunk in view.
- **It adapts to the machine.** While everybody stays put it keeps about half a second of work queued: 4 chunks at a time on a slow server, up to 16 on a fast one.
- **It backs off.** It halves its work when ticks get long, pauses for ten seconds after a freeze, stops while memory is short, waits for the disk to save what it generated and waits while Chunky is running.

## What it won't do

It doesn't make generation faster. In our tests, a long flight with no time at base beforehand looked about the same with and without it. The gain comes from the time players spend in one place.

The land it prepares takes disk space: about 85 MB for each area where players settle, at the default radius.

## Installation

Download the jar for your Minecraft version from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/outrider) or [Releases](https://github.com/jonatasperaza/outrider/releases) and put it in the server's `mods` folder. It works without any setup.

| Minecraft | Loader |
|---|---|
| 26.1.2 | NeoForge |
| 1.21.1 | NeoForge, or Fabric with [Fabric API](https://modrinth.com/mod/fabric-api) |
| 1.20.1 | Forge 47.2.0 or newer (tested on 47.4.32), or Fabric with Fabric API |

## Commands

For operators.

| Command | What it does |
|---|---|
| `/outrider status` | What it is doing, and how much of their travel time players had everything in view loaded |
| `/outrider pause`, `/outrider resume` | Stop and start it |
| `/outrider idle <chunks>` | How far to generate around players who stay in one area. Default 32, 0 turns it off |
| `/outrider map` | A map that shows it working: ahead of you in yellow, generating in red, ready in green, missing from your view in blue |

## Configuration

`config/outrider-common.toml`, or `config/outrider.properties` on Fabric. On Fabric, `skipDimensions` is a list separated by commas, without brackets or quotes.

| Setting | Default | What it does |
|---|---|---|
| `idleRadius` | 32 | How many chunks to fill around players who stay in one area. About 85 MB per area at 32, 340 MB at 64, 1.3 GB at 128 |
| `maxChunks` | 16 | Most chunks generating at the same time. With more, chunks the game needs for a player's view can wait behind these |
| `speedUpBelow` | 35 | Generate faster while the average tick is below this many milliseconds |
| `slowDownAbove` | 45 | Generate slower while the average tick is above this many milliseconds |
| `minFreeDiskGb` | 10 | Stop when the disk has less than this much space free |
| `skipDimensions` | `["ae2:spatial_storage"]` | Dimensions to leave alone, for example `["minecraft:the_end"]`. Flat dimensions, such as the inside of a Compact Machine, are always skipped |
| `dryRun` | false | Choose chunks and report them in `/outrider status`, but generate nothing |

## Compatibility

- **Tested together:** [C2ME](https://modrinth.com/mod/c2me-neoforge), [Moonrise](https://modrinth.com/mod/moonrise-opt), [Distant Horizons](https://modrinth.com/mod/distanthorizons), [ServerCore](https://modrinth.com/mod/servercore), [Async](https://modrinth.com/mod/async), [Lithium](https://modrinth.com/mod/lithium), [ScalableLux](https://modrinth.com/mod/scalablelux) and [Noisium](https://modrinth.com/mod/noisium) (1.21.1 only). On NeoForge, with each one, a server on both Minecraft versions started, generated, took a player on a flight, stopped and started again without errors from Outrider.
- **On Forge 1.20.1**, the same test passed with [Chunky](https://modrinth.com/mod/chunky), Distant Horizons, Noisium, [ModernFix](https://modrinth.com/mod/modernfix), ServerCore, [Radium](https://modrinth.com/mod/radium), [Starlight](https://modrinth.com/mod/starlight-forge), [FerriteCore](https://modrinth.com/mod/ferrite-core), and [Terralith](https://modrinth.com/mod/terralith), [Tectonic](https://modrinth.com/mod/tectonic) and [TerraBlender](https://modrinth.com/mod/terrablender) together.
- **On Fabric**, for Minecraft 1.20.1 and 1.21.1, the same test passed with [C2ME](https://modrinth.com/mod/c2me-fabric), [VMP](https://modrinth.com/mod/vmp-fabric), [Krypton](https://modrinth.com/mod/krypton), Chunky, Distant Horizons, Noisium, ModernFix, ServerCore, Lithium and FerriteCore, with [Starlight](https://modrinth.com/mod/starlight) on 1.20.1 and ScalableLux on 1.21.1, all of them at once. It also passed with Terralith, Tectonic and TerraBlender together, and with Async on 1.21.1.
- **Moonrise on Fabric 1.21.1** crashes at startup when Fabric API is installed, [with or without Outrider](https://github.com/Tuinity/Moonrise/issues/166). Outrider needs Fabric API, so they can't be used together there.
- **C2ME** and **[SuperChunk](https://github.com/TheProKnightGamer/SuperChunk)** generate chunks in parallel and Outrider decides which ones and when, so use one of them with it.
- **Terrain mods:** Outrider asks the game for chunks the normal way, so they generate their own terrain. On All the Mods 11 we compared the same land with and without it: ground height differed in 9 of 11,520 columns, the same as between two runs without Outrider. Trees, ores and stone patches vary a little from run to run either way.
- **[Better Chunk Loading](https://www.feed-the-mods.com/better-chunk-loading-mod/)** does a similar job. Use one or the other.
- **Paper:** use [ViewDistanceTweaks](https://hangar.papermc.io/LucasTHCR/ViewDistanceTweaks) instead.

### All the Mods 11 and 10

View loaded during an elytra flight in the overworld. With Outrider, the player spent eight minutes at base first. One run each.

| Time into the flight | ATM11, C2ME alone | ATM11, C2ME and Outrider | ATM10, SuperChunk alone | ATM10, SuperChunk and Outrider |
|---|---|---|---|---|
| 0 to 10 s | 25% | 100% | 40% | 100% |
| 10 to 20 s | 21% | 100% | 34% | 100% |
| 20 to 30 s | 22% | 92% | 26% | 95% |
| 30 to 40 s | 16% | 34% | 29% | 74% |

The drop after 30 seconds is the flight leaving the prepared area.

The table is from version 0.1.0. Version 0.2.0 needs less time at base: after two minutes on All the Mods 11 with C2ME, 94% and 95% of the view was loaded 10 to 20 seconds into the flight, against 49% and 60% with 0.1.0 (two runs each).

## FAQ

**Do players need it?** No. A NeoForge or Forge client without Outrider joins normally.

**Does it keep chunks loaded?** No. It lets go of each chunk five seconds after generating it, and nothing ticks there until a player gets close.

**Should I still use Chunky?** If you can pre-generate the whole map, do that. Outrider is for worlds without a border, new dimensions and disks that can't hold everything. It waits while Chunky is running.

**Can I remove it later?** Yes. The terrain it generated is ordinary terrain and stays. The game logs that the mod is missing.

## Reporting a problem

Open an [issue](https://github.com/jonatasperaza/outrider/issues) with your Minecraft version, your modpack or mod list, what `/outrider status` says and the server's `latest.log`.

## Support

Outrider is free. If it helps your server, you can support its development:

[![Sponsor on GitHub](https://img.shields.io/badge/Sponsor-GitHub-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/jonatasperaza)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy_Me_a_Coffee-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/jonatasperaza)

## Building

`./gradlew build` with Java 17, 21 and 25 available. The jars end up in `versions/<minecraft>/build/libs`. `./gradlew :core:test` runs the simulations in a few seconds.

The code is split into ports and adapters:

| Folder | Contents |
|---|---|
| `core` | The algorithm, in plain Java. It cannot import Minecraft because the module doesn't depend on it. |
| `game-shared` | Reads the server, calls the core once per tick and generates what it asks for. Only talks to Minecraft, not to a mod loader. |
| `neoforge-shared` | Loads the mod and its settings on NeoForge. |
| `fabric-shared` | The same for Fabric, plus a small settings file, because Fabric has none of its own. |
| `versions` | One module per Minecraft version and loader. `src/game` holds the few calls that differ between versions, and Fabric uses the same ones. `1.20.1` also holds the Forge side. |

The core has one way in, `Outrider.next(ServerView)`, and asks the world one question, `Terrain.needsGeneration`. Tests plug in a simulated server at the same two points.

## License

[MIT](LICENSE)
