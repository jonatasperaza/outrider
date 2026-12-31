package io.github.jonatasperaza.outrider.core;

import java.util.UUID;

/** Where a player is, in blocks, and how far they see, in chunks. */
public record PlayerView(UUID id, String dimension, double x, double z, int viewDistance) {
}
