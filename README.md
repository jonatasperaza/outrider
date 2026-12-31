# Outrider

Server-side Minecraft mod that generates the terrain ahead of your players and backs off when the server gets busy. Players don't need to install it.

Early development: Minecraft 26.1.2, NeoForge 26.1.2.94 or newer, Java 25.

## What it does

- **Travelling players** get the chunks in front of them, starting with a five-chunk corridor and widening while the generator keeps up.
- **Idle servers** slowly fill the area around each player.
- **Busy servers** come first. Outrider halves its work when ticks get long, waits 10 seconds after a freeze and stops while memory is short.

Chunks are requested through the game's own chunk system and nothing ticks inside them.

## Commands

`/outrider status`, `/outrider pause` and `/outrider resume`, for operators. Settings are in `config/outrider-common.toml`. Set `dryRun = true` to watch its choices without generating anything.

## How the code is organised

Ports and adapters, in two Gradle modules:

| Module | Contents |
|---|---|
| `core` | The algorithm, in plain Java. It cannot import Minecraft because the module doesn't depend on it. |
| `neoforge` | Reads the server, calls the core once per tick and generates what it asks for. |

The core has one way in, `Outrider.next(ServerView)`, and asks the world one question, `Terrain.needsGeneration`. Tests plug in a simulated server at the same two points. A Fabric version would be another small module next to `neoforge`.

## Building

`./gradlew build` with Java 25 available. `./gradlew :core:test` runs the simulations in a few seconds.

## Similar projects

- [ViewDistanceTweaks](https://hangar.papermc.io/LucasTHCR/ViewDistanceTweaks) already does this kind of thing on Paper. Use it there.
- [Better Chunk Loading](https://www.feed-the-mods.com/better-chunk-loading-mod/) predicts movement on older versions.
- [C2ME](https://modrinth.com/mod/c2me-neoforge) generates chunks in parallel. Outrider decides which chunks to generate and when, so the two should work together. Not tested yet.
