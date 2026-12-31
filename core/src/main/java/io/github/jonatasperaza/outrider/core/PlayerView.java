package io.github.jonatasperaza.outrider.core;

import java.util.UUID;

/**
 * Where a player is, in blocks, and how far they see, in chunks.
 *
 * @param viewLoaded whether every chunk within the view distance is there. The game is still working on it otherwise.
 */
public record PlayerView(UUID id, String dimension, double x, double z, int viewDistance, boolean viewLoaded) {
}
