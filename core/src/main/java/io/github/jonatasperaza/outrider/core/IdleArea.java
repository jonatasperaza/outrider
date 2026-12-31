package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * The chunks around a player, nearest first, as a rectangle that grows on all four sides. The side the player is
 * heading for grows faster. Starts over when the player moves away or their heading changes.
 *
 * <p>Close up it grows one chunk at a time. Further out it grows by a thicker band, block of chunks by block of chunks:
 * the game puts half-done neighbours away after a few seconds and one long, thin lap after another would make it read
 * them back every time.
 */
final class IdleArea {
    private static final int BLOCKS_PER_CHUNK = 16;
    private static final int RESTART_DISTANCE = 4;
    private static final double RESTART_TURN = 0.25;
    /**
     * How much faster the side they are heading for grows. More helps those who go on that way a little and leaves
     * everyone else with too little terrain.
     */
    private static final double LEAN = 0.35;

    /** In chunks, also the side of a block. */
    private static final int BAND = 4;
    /** In chunks. Longer than this and the first neighbours are put away before the next lap gets to them. */
    private static final int LONG_LAP = 150;

    private final int maxRadius;
    private final Deque<ChunkKey> strip = new ArrayDeque<>();
    private String dimension;
    private int centerX;
    private int centerZ;
    private double leanX;
    private double leanZ;
    private int steps;
    private int west;
    private int east;
    private int north;
    private int south;

    IdleArea(int maxRadius) {
        this.maxRadius = maxRadius;
    }

    void follow(PlayerView player, Heading heading) {
        int x = (int) Math.floor(player.x() / BLOCKS_PER_CHUNK);
        int z = (int) Math.floor(player.z() / BLOCKS_PER_CHUNK);
        boolean sameArea = player.dimension().equals(dimension)
                && Math.max(Math.abs(x - centerX), Math.abs(z - centerZ)) <= RESTART_DISTANCE
                && Math.hypot(heading.x() - leanX, heading.z() - leanZ) <= RESTART_TURN;
        if (!sameArea) {
            dimension = player.dimension();
            centerX = x;
            centerZ = z;
            leanX = heading.x();
            leanZ = heading.z();
            steps = player.viewDistance();
            west = east = north = south = player.viewDistance();
            strip.clear();
        }
    }

    /** Null once the whole area has been walked. */
    ChunkKey next() {
        while (strip.isEmpty() && Math.min(Math.min(west, east), Math.min(north, south)) < maxRadius) {
            grow();
        }
        return strip.poll();
    }

    private void grow() {
        boolean longLap = 2 * (west + east + north + south) > LONG_LAP;
        steps += longLap ? BAND : 1;
        int newWest = reach(west, -leanX);
        int newEast = reach(east, leanX);
        int newNorth = reach(north, -leanZ);
        int newSouth = reach(south, leanZ);
        List<ChunkKey> band = new ArrayList<>();
        for (int x = -newWest; x <= newEast; x++) {
            boolean newColumn = x < -west || x > east;
            for (int z = -newNorth; z <= newSouth; z++) {
                if (newColumn || z < -north || z > south) {
                    band.add(new ChunkKey(dimension, centerX + x, centerZ + z));
                }
            }
        }
        band.sort(Comparator.comparingDouble(this::angleOfBlock));
        strip.addAll(band);
        west = newWest;
        east = newEast;
        north = newNorth;
        south = newSouth;
    }

    /** Where on a lap around the player the block with this chunk is. The same for every chunk of the block. */
    private double angleOfBlock(ChunkKey chunk) {
        double x = Math.floorDiv(chunk.x() - centerX, BAND) + 0.5;
        double z = Math.floorDiv(chunk.z() - centerZ, BAND) + 0.5;
        return Math.atan2(z, x);
    }

    private int reach(int current, double lean) {
        return Math.max(current, Math.min(maxRadius, (int) Math.round(steps * (1 + LEAN * lean))));
    }
}
