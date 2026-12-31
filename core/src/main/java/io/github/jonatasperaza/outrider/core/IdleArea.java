package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The chunks around a player, nearest first, as a rectangle that grows on all four sides. The side the player is
 * heading for grows faster. Starts over when the player moves away or their heading changes.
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
        steps++;
        int newWest = reach(west, -leanX);
        int newEast = reach(east, leanX);
        int newNorth = reach(north, -leanZ);
        int newSouth = reach(south, leanZ);
        for (int x = -newWest; x <= newEast; x++) {
            boolean newColumn = x < -west || x > east;
            for (int z = -newNorth; z < (newColumn ? newSouth + 1 : -north); z++) {
                add(x, z);
            }
            for (int z = south + 1; !newColumn && z <= newSouth; z++) {
                add(x, z);
            }
        }
        west = newWest;
        east = newEast;
        north = newNorth;
        south = newSouth;
    }

    private int reach(int current, double lean) {
        return Math.max(current, Math.min(maxRadius, (int) Math.round(steps * (1 + LEAN * lean))));
    }

    private void add(int offsetX, int offsetZ) {
        strip.add(new ChunkKey(dimension, centerX + offsetX, centerZ + offsetZ));
    }
}
