<img src="page/logo/outrider-logo.png" width="128" alt="Outrider icon" align="right">

# Outrider

Server-side Minecraft mod that generates terrain while your server has time to spare, so it is there when players set off. Players don't need to install it.

NeoForge, Minecraft 26.1.2 and 1.21.1. Early development, no release yet.

![The same elytra flight without and with Outrider](page/demo.webp)

Same world, same route: four minutes at base, then an elytra flight. The server has two cores. [Full video, 44 seconds](page/demo.mp4)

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
- **It backs off.** It halves its work when ticks get long, pauses for ten seconds after a freeze, stops while memory is short and waits while Chunky is running.

## What it won't do

It doesn't make generation faster. In our tests, a long flight with no time at base beforehand looked about the same with and without it. The gain comes from the time players spend in one place.

The land it prepares takes disk space: about 85 MB for each area where players settle, at the default radius.

## Commands

For operators.

| Command | |
|---|---|
| `/outrider status` | What it is doing, and how much of their travel time players had everything in view loaded |
| `/outrider pause`, `/outrider resume` | |
| `/outrider idle <chunks>` | How far to generate around players who stay in one area. Default 32, 0 turns it off |
| `/outrider map` | A map that shows it working: ahead of you in yellow, generating in red, ready in green, missing from your view in blue |

Settings are in `config/outrider-common.toml`. Set `dryRun = true` to watch its choices without generating anything.

## Compatibility

- **[C2ME](https://modrinth.com/mod/c2me-neoforge)** generates chunks in parallel and Outrider decides which ones and when, so use both. On All the Mods 11, an elytra flight after eight minutes at base had 79% to 100% of the view loaded for the first 30 seconds, against 21% to 25% with C2ME alone. One run each.
- **Terrain mods:** Outrider asks the game for chunks the normal way and nothing ticks inside them.
- **[Better Chunk Loading](https://www.feed-the-mods.com/better-chunk-loading-mod/)** does a similar job. Use one or the other.
- **Paper:** use [ViewDistanceTweaks](https://hangar.papermc.io/LucasTHCR/ViewDistanceTweaks) instead.

## Building

`./gradlew build` with Java 21 and 25 available. The jars end up in `versions/<minecraft>/build/libs`. `./gradlew :core:test` runs the simulations in a few seconds.

The code is split into ports and adapters:

| Folder | Contents |
|---|---|
| `core` | The algorithm, in plain Java. It cannot import Minecraft because the module doesn't depend on it. |
| `neoforge-shared` | Reads the server, calls the core once per tick and generates what it asks for. |
| `versions` | One module per Minecraft version, with the few calls that differ between them. |

The core has one way in, `Outrider.next(ServerView)`, and asks the world one question, `Terrain.needsGeneration`. Tests plug in a simulated server at the same two points.

## License

[MIT](LICENSE)
