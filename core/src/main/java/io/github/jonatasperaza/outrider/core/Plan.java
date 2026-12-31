package io.github.jonatasperaza.outrider.core;

import java.util.List;

/**
 * What Outrider has in mind for one player, for debugging.
 *
 * @param speed blocks per second
 * @param ahead the chunks in the player's cone, most urgent first. Empty while they are not travelling.
 */
public record Plan(double speed, List<ChunkKey> ahead) {
    static final Plan NONE = new Plan(0, List.of());
}
