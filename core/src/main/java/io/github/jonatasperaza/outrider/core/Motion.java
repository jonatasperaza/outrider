package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** A player's velocity in blocks per second and how fast they turn, from their route in the last five seconds. */
final class Motion {
    private static final long WINDOW_MILLIS = 5000;
    /** Faster than any vehicle, so a longer jump is a teleport. */
    private static final double TELEPORT_SPEED = 150;

    private final Deque<Sample> samples = new ArrayDeque<>();
    private double velocityX;
    private double velocityZ;
    private double turnRate;

    void moveTo(long time, String dimension, double x, double z) {
        Sample now = new Sample(time, dimension, x, z);
        if (!samples.isEmpty() && samples.getLast().isTeleportTo(now)) {
            samples.clear();
        }
        samples.addLast(now);
        while (samples.size() > 1 && time - second().time >= WINDOW_MILLIS) {
            samples.removeFirst();
        }
        Sample start = samples.getFirst();
        long elapsed = time - start.time;
        boolean known = elapsed >= WINDOW_MILLIS;
        velocityX = known ? (x - start.x) * 1000 / elapsed : 0;
        velocityZ = known ? (z - start.z) * 1000 / elapsed : 0;
        turnRate = known ? turnRate(start, halfway(start.time + elapsed / 2), now) : 0;
    }

    double velocityX() {
        return velocityX;
    }

    double velocityZ() {
        return velocityZ;
    }

    /** Radians per second, positive from east to south. */
    double turnRate() {
        return turnRate;
    }

    double speed() {
        return Math.hypot(velocityX, velocityZ);
    }

    /** The angle between the first and the second half of the route. The middles of both are half the route apart. */
    private static double turnRate(Sample start, Sample middle, Sample end) {
        double beforeX = middle.x - start.x;
        double beforeZ = middle.z - start.z;
        double afterX = end.x - middle.x;
        double afterZ = end.z - middle.z;
        double angle = Math.atan2(beforeX * afterZ - beforeZ * afterX, beforeX * afterX + beforeZ * afterZ);
        return angle * 2000 / (end.time - start.time);
    }

    private Sample halfway(long time) {
        for (Sample sample : samples) {
            if (sample.time >= time) {
                return sample;
            }
        }
        return samples.getLast();
    }

    private Sample second() {
        Iterator<Sample> iterator = samples.iterator();
        iterator.next();
        return iterator.next();
    }

    private record Sample(long time, String dimension, double x, double z) {
        boolean isTeleportTo(Sample other) {
            double seconds = Math.max(1, (other.time - time) / 1000.0);
            return !dimension.equals(other.dimension) || Math.hypot(other.x - x, other.z - z) > TELEPORT_SPEED * seconds;
        }
    }
}
