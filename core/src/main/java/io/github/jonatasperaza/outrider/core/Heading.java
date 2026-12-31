package io.github.jonatasperaza.outrider.core;

/**
 * Where a player is likely to go next, judged by the route they came by. Close to one after a long way in the same
 * direction, close to zero for someone who walks around their home. Standing still changes nothing.
 */
final class Heading {
    private static final double MEMORY_BLOCKS = 300;
    /** Faster than any vehicle within one tick, so a longer jump is a teleport. */
    private static final double TELEPORT_BLOCKS = 64;

    private String dimension;
    private double lastX;
    private double lastZ;
    private double x;
    private double z;

    void follow(PlayerView player) {
        double stepX = player.x() - lastX;
        double stepZ = player.z() - lastZ;
        double distance = Math.hypot(stepX, stepZ);
        if (!player.dimension().equals(dimension) || distance > TELEPORT_BLOCKS) {
            x = 0;
            z = 0;
        } else if (distance > 0) {
            double weight = 1 - Math.exp(-distance / MEMORY_BLOCKS);
            x += (stepX / distance - x) * weight;
            z += (stepZ / distance - z) * weight;
        }
        dimension = player.dimension();
        lastX = player.x();
        lastZ = player.z();
    }

    double x() {
        return x;
    }

    double z() {
        return z;
    }
}
