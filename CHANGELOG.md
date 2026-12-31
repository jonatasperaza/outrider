# Changelog

## 0.4.0

- **Fabric on Minecraft 1.20.1 and 1.21.1.** Needs Fabric API. Settings are in `config/outrider.properties`. Tested with C2ME, VMP, Krypton, Chunky, Distant Horizons, Noisium, ModernFix, ServerCore, Lithium, FerriteCore, Starlight, ScalableLux, Terralith, Tectonic and TerraBlender. Moonrise for Fabric 1.21.1 crashes at startup with Fabric API, with or without Outrider.
- With two cores, 90 seconds at base and a 30 second flight on Fabric, players had 91% of their view loaded on 1.20.1 and 66% on 1.21.1, against 56% and 39% without Outrider (two runs each).
- NeoForge and Forge behave as in 0.3.0. Their code was only reorganised to share it with Fabric.

## 0.3.0

- **Forge on Minecraft 1.20.1.** Tested on Forge 47.4.32 with Chunky, Distant Horizons, Noisium, ModernFix, ServerCore, Radium, Starlight, FerriteCore, Terralith, Tectonic and TerraBlender.
- **What players see no longer waits behind Outrider while they fly.** It asked for up to 32 chunks at once and now asks for 16. On Minecraft 1.20.1 with two cores, the view during a 30 second flight went from 92% to 96% loaded on average (two runs each). If you already have `config/outrider-common.toml`, set `maxChunks = 16` in it: the file keeps the old value.
- **Faster around players who stay for minutes.** Outrider used to fill the area in rings one chunk wide. On a large area the game had already put the neighbouring chunks away by the time the next ring needed them, and spent a sixth of its generation time saving and reading them back. It now fills larger areas in blocks of 4 by 4 chunks. With a radius of 48 on two cores, the pace near the end of a stop of four and a half minutes went from 25 to 34 chunks per second (three runs each).

## 0.2.0

Fixes:

- **Minecraft 1.21.1: long ticks while flying.** Finished chunks were released at once, and the game got stuck in a busy loop when a neighbour needed them again. Average ticks in our test flights went from 13 to 18 ms down to 7 ms. Chunks now stay loaded for five seconds.
- **Freezes on slow disks.** Outrider could generate land faster than the disk saved it. With thousands of chunks waiting to be written, the server froze for up to 43 seconds. It now waits when more than 64 chunks are unsaved.
- Skips flat dimensions, such as the inside of a Compact Machine. The new `skipDimensions` setting excludes others.

Improvements:

- Prepares land faster while players stay in one area, if the server can take it: up to 16 chunks at a time instead of a fixed 4. On All the Mods 11 with C2ME that went from about 14 to 29 chunks per second.
- `/outrider status` now says when Outrider is waiting for a player's missing chunks or for the disk, and names the limit when it stops for lack of disk space.
- Less work per tick with many players travelling at once.
- Tested with Moonrise, Distant Horizons, ServerCore, Async, Lithium, ScalableLux, Noisium and C2ME.

## 0.1.0

First release, for NeoForge on Minecraft 26.1.2 and 1.21.1.

- Generates the land around players who stay in one area, further out in the direction they were travelling. The default radius is 32 chunks; change it with `/outrider idle <chunks>`.
- Follows the curve of a player's route and generates ahead with whatever the server has left over.
- Slows down when ticks get long, pauses after a freeze, stops while memory is short and waits while Chunky is running.
- `/outrider status` shows what it is doing and how often travelling players had everything in view loaded.
- `/outrider map` shows it working in the game.

Tested on All the Mods 11 with C2ME and All the Mods 10 with SuperChunk.
