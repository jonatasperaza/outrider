package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;

/** A server without Minecraft: players that move in straight lines and a generator with a fixed speed. */
final class Simulation {
    static final String OVERWORLD = "minecraft:overworld";
    static final int VIEW = 8;
    private static final int TICK_MILLIS = 50;

    final Set<ChunkKey> generated = new HashSet<>();
    final List<ChunkKey> requested = new ArrayList<>();
    final List<Walker> walkers = new ArrayList<>();
    final Outrider outrider;
    double tickMillis = 20;
    double worstTickMillis = 20;
    double heap = 0.5;
    /** Chunks per second. Zero leaves every request in flight. */
    double generatorSpeed;
    long time;
    private final Deque<ChunkKey> queue = new ArrayDeque<>();
    private double generatorCredit;

    Simulation() {
        this(Settings.defaults());
    }

    Simulation(Settings settings) {
        outrider = new Outrider(settings, chunk -> !generated.contains(chunk));
    }

    Walker player(double speedX, double speedZ) {
        Walker walker = new Walker(new UUID(0, walkers.size()), speedX, speedZ);
        walkers.add(walker);
        return walker;
    }

    void run(double seconds) {
        run(seconds, () -> { });
    }

    void run(double seconds, Runnable everyTick) {
        for (int tick = 0; tick < Math.round(seconds * 1000 / TICK_MILLIS); tick++) {
            time += TICK_MILLIS;
            walkers.forEach(walker -> walker.move(TICK_MILLIS / 1000.0));
            List<ChunkKey> next = outrider.next(new ServerView(time, tickMillis, worstTickMillis, heap,
                    walkers.stream().map(Walker::view).toList()));
            requested.addAll(next);
            queue.addAll(next);
            generatorCredit = Math.min(generatorCredit + generatorSpeed * TICK_MILLIS / 1000, Math.max(1, generatorSpeed));
            while (generatorCredit >= 1 && !queue.isEmpty()) {
                generatorCredit--;
                ChunkKey done = queue.poll();
                generated.add(done);
                outrider.finished(done);
            }
            everyTick.run();
        }
    }

    int inFlight() {
        return queue.size();
    }

    /** Fast generator and a relaxed server, so only the choice of chunks is under test. */
    Simulation unlimited() {
        generatorSpeed = 1000;
        return this;
    }

    static final class Walker {
        final UUID id;
        double x = 8;
        double z = 8;
        double speedX;
        double speedZ;
        String dimension = OVERWORLD;
        DoubleUnaryOperator wobble = seconds -> 0;
        private double seconds;

        Walker(UUID id, double speedX, double speedZ) {
            this.id = id;
            this.speedX = speedX;
            this.speedZ = speedZ;
        }

        void move(double elapsed) {
            seconds += elapsed;
            x += speedX * elapsed + wobble.applyAsDouble(seconds) - wobble.applyAsDouble(seconds - elapsed);
            z += speedZ * elapsed;
        }

        int chunkX() {
            return Math.floorDiv((int) Math.floor(x), 16);
        }

        int chunkZ() {
            return Math.floorDiv((int) Math.floor(z), 16);
        }

        PlayerView view() {
            return new PlayerView(id, dimension, x, z, VIEW);
        }
    }
}
