package io.github.jonatasperaza.outrider.core;

import java.util.UUID;

/**
 * Where a player is, in blocks, and how far they see, in chunks.
 *
 * @param lookX how far east they look, from -1 to 1. Looking up or down brings it closer to zero.
 * @param lookZ the same for south
 * @param viewLoaded whether every chunk within the view distance is there. The game is still working on it otherwise.
 */
public record PlayerView(UUID id, String dimension, double x, double z, double lookX, double lookZ,
        int viewDistance, boolean viewLoaded) {
}
