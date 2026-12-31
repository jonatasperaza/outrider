package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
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
    private static final int GAME_SLOTS = 4;

    final Set<ChunkKey> generated = new HashSet<>();
    final List<ChunkKey> requested = new ArrayList<>();
    final List<Walker> walkers = new ArrayList<>();
    final Outrider outrider;
    double tickMillis = 20;
    double worstTickMillis = 20;
    double heap = 0.5;
    int unsavedChunks;
    /** Chunks per second. Zero leaves every request in flight. */
    double generatorSpeed;
    long time;
    /** Makes the generator also work on what players see, like the game does, nearest chunks first. */
    boolean gameLoadsViews;
    boolean outriderEnabled = true;
    private final Deque<ChunkKey> queue = new ArrayDeque<>();
    private final Set<ChunkKey> queuedByGame = new HashSet<>();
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
            if (outriderEnabled) {
                List<ChunkKey> next = outrider.next(new ServerView(time, tickMillis, worstTickMillis, heap, unsavedChunks,
                        walkers.stream().map(walker -> walker.view(walker.viewLoaded
                                && (!gameLoadsViews || missing(walker).isEmpty())))
                                .toList()));
                requested.addAll(next);
                queue.addAll(next);
            }
            generatorCredit = Math.min(generatorCredit + generatorSpeed * TICK_MILLIS / 1000, Math.max(1, generatorSpeed));
            while (generatorCredit >= 1 && generateOne()) {
                generatorCredit--;
            }
            everyTick.run();
        }
    }

    /** The game feeds the generator a few chunks at a time, so a flood of other requests starves it. */
    private void queueViews() {
        for (Walker walker : walkers) {
            for (ChunkKey chunk : missing(walker)) {
                if (queuedByGame.size() >= GAME_SLOTS) {
                    return;
                }
                if (!queue.contains(chunk)) {
                    queue.add(chunk);
                    queuedByGame.add(chunk);
                }
            }
        }
    }

    private boolean generateOne() {
        if (gameLoadsViews) {
            queueViews();
        }
        ChunkKey done = queue.poll();
        if (done == null) {
            return false;
        }
        generated.add(done);
        if (!queuedByGame.remove(done)) {
            outrider.finished(done);
        }
        return true;
    }

    /** Chunks within the walker's view that do not exist yet, nearest first. */
    List<ChunkKey> missing(Walker walker) {
        List<ChunkKey> missing = new ArrayList<>();
        for (int x = -VIEW; x <= VIEW; x++) {
            for (int z = -VIEW; z <= VIEW; z++) {
                ChunkKey chunk = new ChunkKey(walker.dimension, walker.chunkX() + x, walker.chunkZ() + z);
                if (!generated.contains(chunk)) {
                    missing.add(chunk);
                }
            }
        }
        missing.sort(Comparator.comparingInt(chunk -> distance(chunk, walker)));
        return missing;
    }

    private static int distance(ChunkKey chunk, Walker walker) {
        return Math.max(Math.abs(chunk.x() - walker.chunkX()), Math.abs(chunk.z() - walker.chunkZ()));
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
        boolean viewLoaded = true;
        DoubleUnaryOperator wobble = seconds -> 0;
        /** Radians per second. */
        double turnRate;
        private double seconds;

        Walker(UUID id, double speedX, double speedZ) {
            this.id = id;
            this.speedX = speedX;
            this.speedZ = speedZ;
        }

        void move(double elapsed) {
            seconds += elapsed;
            double angle = Math.atan2(speedZ, speedX) + turnRate * elapsed;
            double speed = Math.hypot(speedX, speedZ);
            speedX = speed * Math.cos(angle);
            speedZ = speed * Math.sin(angle);
            x += speedX * elapsed + wobble.applyAsDouble(seconds) - wobble.applyAsDouble(seconds - elapsed);
            z += speedZ * elapsed;
        }

        int chunkX() {
            return Math.floorDiv((int) Math.floor(x), 16);
        }

        int chunkZ() {
            return Math.floorDiv((int) Math.floor(z), 16);
        }

        PlayerView view(boolean loaded) {
            return new PlayerView(id, dimension, x, z, VIEW, loaded);
        }
    }
}
