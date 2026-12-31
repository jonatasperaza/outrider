Summary (CurseForge, one line):
Generates terrain while your server has time to spare, so it is there when players set off. Server-side only.

---

# Outrider

You mine for ten minutes, put on your elytra and fly into empty sky, because the server only starts generating when you get there.

Outrider uses those ten minutes. While you mine or build, it generates the land around you, further out in the direction you were travelling. When you set off, it follows the curve of your route with whatever the server has left over.

[Watch the comparison on YouTube](https://youtu.be/wFup8nikSys)

Same world, same route, four minutes at base and then an elytra flight. The server has two cores.

| Time into the flight | View loaded without Outrider | With Outrider |
|---|---|---|
| 0 to 5 s | 91% | 98% |
| 10 to 15 s | 31% | 84% |
| 20 to 25 s | 22% | 84% |
| 30 to 35 s | 19% | 58% |

## Install

Put it in the server's `mods` folder. Players don't need it.

## What it won't do

- It doesn't make generation faster. Fly past the prepared area on a slow server and you are back to waiting. For speed, add [C2ME](https://modrinth.com/mod/c2me-neoforge).
- On a fast server with few players you may not notice it.
- It uses disk space: about 85 MB for each area where players settle, at the default radius.

## Staying out of the way

- It waits while any player still has a missing chunk in view.
- It halves its work when ticks get long, pauses for ten seconds after a freeze, stops while memory is short and waits while Chunky is running.

## Commands

For operators.

| Command | What it does |
|---|---|
| `/outrider status` | What it is doing, and how much of their travel time players had everything in view loaded |
| `/outrider pause`, `/outrider resume` | Stop and start it |
| `/outrider idle <chunks>` | How far to generate around players who stay in one area. Default 32, 0 turns it off |
| `/outrider map` | A map that shows it working: ahead of you in yellow, generating in red, ready in green, missing from your view in blue |

## Modpacks

Tested on All the Mods 11 (Minecraft 26.1.2) and All the Mods 10 (1.21.1). View loaded during an elytra flight in the overworld. With Outrider, the player spent eight minutes at base first. One run each.

| Time into the flight | ATM11, C2ME alone | ATM11, C2ME and Outrider | ATM10, SuperChunk alone | ATM10, SuperChunk and Outrider |
|---|---|---|---|---|
| 0 to 10 s | 25% | 100% | 40% | 100% |
| 10 to 20 s | 21% | 100% | 34% | 100% |
| 20 to 30 s | 22% | 92% | 26% | 95% |
| 30 to 40 s | 16% | 34% | 29% | 74% |

The drop after 30 seconds is the flight leaving the prepared area.

Outrider asks the game for chunks the normal way, so terrain mods generate their own terrain. Ground height on All the Mods 11 came out the same with and without it. Better Chunk Loading does a similar job; use one or the other.

On Paper, use [ViewDistanceTweaks](https://hangar.papermc.io/LucasTHCR/ViewDistanceTweaks) instead.
