package io.github.jonatasperaza.outrider.core;

/** The world, as far as Outrider is concerned. */
@FunctionalInterface
public interface Terrain {
    /** False when the chunk already exists or must not be generated, for example outside the world border. */
    boolean needsGeneration(ChunkKey chunk);
}
