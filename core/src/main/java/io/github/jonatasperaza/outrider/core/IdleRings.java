package io.github.jonatasperaza.outrider.core;

/** Walks the square rings around a player, nearest first, and starts over when the player moves away. */
/** blablabla blebleble blublublu */
final class IdleRings {
    private static final int BLOCKS_PER_CHUNK = 16;
    private static final int RESTART_DISTANCE = 4;

    private final int maxRadius;
    private String dimension;
    private int centerX;
    private int centerZ;
    private int radius;
    private int step;

    IdleRings(int maxRadius) {
        this.maxRadius = maxRadius;
    }

    void follow(PlayerView player) {
        int x = (int) Math.floor(player.x() / BLOCKS_PER_CHUNK);
        int z = (int) Math.floor(player.z() / BLOCKS_PER_CHUNK);
        boolean sameArea = player.dimension().equals(dimension)
                && Math.max(Math.abs(x - centerX), Math.abs(z - centerZ)) <= RESTART_DISTANCE;
        if (!sameArea) {
            dimension = player.dimension();
            centerX = x;
            centerZ = z;
            radius = player.viewDistance() + 1;
            step = 0;
        }
    }

    /** Null once every ring has been walked. */
    ChunkKey next() {
        if (radius > maxRadius) {
            return null;
        }
        int side = 2 * radius;
        int along = step % side - radius;
        ChunkKey chunk = switch (step / side) {
            case 0 -> at(along, -radius);
            case 1 -> at(radius, along);
            case 2 -> at(-along, radius);
            default -> at(-radius, -along);
        };
        step++;
        if (step == 4 * side) {
            step = 0;
            radius++;
        }
        return chunk;
    }

    private ChunkKey at(int offsetX, int offsetZ) {
        return new ChunkKey(dimension, centerX + offsetX, centerZ + offsetZ);
    }
}
