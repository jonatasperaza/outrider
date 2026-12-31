# Changelog

## 0.1.0

First release, for NeoForge on Minecraft 26.1.2 and 1.21.1.

- Generates the land around players who stay in one area, further out in the direction they were travelling. The default radius is 32 chunks; change it with `/outrider idle <chunks>`.
- Follows the curve of a player's route and generates ahead with whatever the server has left over.
- Slows down when ticks get long, pauses after a freeze, stops while memory is short and waits while Chunky is running.
- `/outrider status` shows what it is doing and how often travelling players had everything in view loaded.
- `/outrider map` shows it working in the game.

Tested on All the Mods 11 with C2ME and All the Mods 10 with SuperChunk.
