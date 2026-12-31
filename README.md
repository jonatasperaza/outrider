# Outrider

Server-side Minecraft mod that generates terrain while your server has time to spare, so it is there when players set off. Players don't need to install it.

Early development. Minecraft 26.1.2 and 1.21.1, NeoForge.

## What it does

- **While players mine or build**, it slowly generates the area around them.
- **While they travel**, it follows the curve of their route and generates the next few seconds of it first, then a narrower strip further ahead.
- **What players can see comes first.** Outrider waits while anybody still has a missing chunk within their view distance. It also halves its work when ticks get long, pauses for 10 seconds after a freeze, stops while memory is short and waits while Chunky is running.

It does not make generation faster. On a long flight over new land with a server that can't keep up, you get the same as without it once the prepared area ends.

Chunks are requested through the game's own chunk system and nothing ticks inside them.

## Commands

For operators:

- `/outrider status` tells what it is doing and how much of their travel time players had everything in view loaded.
- `/outrider pause`, `/outrider resume`
- `/outrider idle <chunks>` sets how far to generate around players who stay in one area. The default is 32, about 85 MB per area. 0 turns it off.
- `/outrider map` gives you a map that shows what lies ahead of you (yellow), what is generating (red), what is ready (green) and what is missing in your view (blue).

 Settings are in `config/outrider-common.toml`. Set `dryRun = true` to watch its choices without generating anything.

## How the code is organised

Ports and adapters:

| Folder | Contents |
|---|---|
| `core` | The algorithm, in plain Java. It cannot import Minecraft because the module doesn't depend on it. |
| `neoforge-shared` | Reads the server, calls the core once per tick and generates what it asks for. |
| `versions` | One module per Minecraft version, with the few calls that differ between them. |

The core has one way in, `Outrider.next(ServerView)`, and asks the world one question, `Terrain.needsGeneration`. Tests plug in a simulated server at the same two points.

## Building

`./gradlew build` with Java 21 and 25 available. `./gradlew :core:test` runs the simulations in a few seconds.

## Similar projects

- [ViewDistanceTweaks](https://hangar.papermc.io/LucasTHCR/ViewDistanceTweaks) already does this kind of thing on Paper. Use it there.
- [Better Chunk Loading](https://www.feed-the-mods.com/better-chunk-loading-mod/) predicts movement on older versions.
- [C2ME](https://modrinth.com/mod/c2me-neoforge) generates chunks in parallel. Outrider decides which chunks to generate and when, so use both. Tested together on All the Mods 11.
